package tn.unishop.commande.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tn.unishop.commande.client.ProduitApi;
import tn.unishop.commande.client.ProduitClient;
import tn.unishop.commande.client.StockClient;
import tn.unishop.commande.exception.CommandeIntrouvableException;
import tn.unishop.commande.exception.ProduitIntrouvableException;
import tn.unishop.commande.exception.ServiceIndisponibleException;
import tn.unishop.commande.exception.StockInsuffisantException;
import tn.unishop.commande.repository.CommandeRepository;
import tn.unishop.commande.web.CommandeRequest;
import tn.unishop.commande.web.CommandeResponse;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CommandeService {

    private static final Logger log = LoggerFactory.getLogger(CommandeService.class);

    private final ProduitClient produitClient;
    private final StockClient stockClient;
    private final CommandeRepository commandeRepository;
    private final TransactionTemplate transactionTemplate;
    private final boolean simulerEchecConfirmation;

    public CommandeService(
            ProduitClient produitClient,
            StockClient stockClient,
            CommandeRepository commandeRepository,
            PlatformTransactionManager transactionManager,
            @Value("${unishop.commande.simuler-echec-confirmation:false}") boolean simulerEchecConfirmation) {
        this.produitClient = produitClient;
        this.stockClient = stockClient;
        this.commandeRepository = commandeRepository;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.simulerEchecConfirmation = simulerEchecConfirmation;
    }

    @Transactional(readOnly = true)
    public List<CommandeResponse> lister() {
        return commandeRepository.findAll().stream().map(CommandeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CommandeResponse trouver(int id) {
        return commandeRepository.findById(id)
                .map(CommandeResponse::from)
                .orElseThrow(() -> new CommandeIntrouvableException(id));
    }

    /**
     * Saga de création de commande :
     * 1. lecture du produit auprès du service produit (prix et nom au moment de la commande) ;
     * 2. création locale de la commande EN_ATTENTE dans la base unishop_commande ;
     * 3. réservation du stock auprès du service stock avec la référence CMD-<id> ;
     * 4. confirmation de la commande, ou refus / annulation selon la réponse du stock ;
     * 5. compensation par libération de la réservation si la confirmation locale échoue.
     */
    public CommandeResponse creer(CommandeRequest requete) {
        ProduitApi produit = produitClient.trouver(requete.produitId());
        int quantite = requete.quantite();
        BigDecimal montantTotal = produit.prix().multiply(BigDecimal.valueOf(quantite));
        String nom = requete.nom().trim();
        String email = requete.email().trim();

        Integer commandeId = transactionTemplate.execute(statut -> {
            int clientId = commandeRepository.insererClient(nom, email);
            int id = commandeRepository.insererCommande(clientId, "EN_ATTENTE", montantTotal);
            commandeRepository.insererLigne(id, produit.id(), produit.nom(), quantite, produit.prix());
            return id;
        });
        if (commandeId == null) {
            throw new IllegalStateException("Impossible de créer la commande localement.");
        }

        String reference = "CMD-" + commandeId;
        log.info("Commande {} créée en EN_ATTENTE, réservation du stock avec la référence {}", commandeId, reference);

        try {
            stockClient.reserver(reference, produit.id(), quantite);
        } catch (StockInsuffisantException ex) {
            commandeRepository.changerStatut(commandeId, "REFUSEE", "STOCK_INSUFFISANT", null);
            log.info("Commande {} refusée : stock insuffisant.", commandeId);
            throw new StockInsuffisantException(produit.id(), quantite, ex.getQuantiteDisponible(), commandeId);
        } catch (ProduitIntrouvableException ex) {
            commandeRepository.changerStatut(commandeId, "REFUSEE", "PRODUIT_INTROUVABLE", null);
            log.info("Commande {} refusée : produit absent du service de stock.", commandeId);
            throw new ProduitIntrouvableException("Produit introuvable dans le service de stock : id " + produit.id() + ".");
        } catch (ServiceIndisponibleException ex) {
            commandeRepository.changerStatut(commandeId, "ANNULEE", "SERVICE_INDISPONIBLE", null);
            log.warn("Commande {} annulée : service stock indisponible ({}).", commandeId, ex.getMessage());
            throw new ServiceIndisponibleException(ex.getService(), ex.getMessage(), commandeId);
        }

        try {
            if (simulerEchecConfirmation) {
                throw new IllegalStateException("Échec simulé de la confirmation de la commande.");
            }
            commandeRepository.changerStatut(commandeId, "CONFIRMEE", null, reference);
        } catch (RuntimeException ex) {
            log.error("Échec de confirmation de la commande {} : {}", commandeId, ex.getMessage());
            boolean liberee = stockClient.liberer(reference);
            try {
                commandeRepository.changerStatut(commandeId, "ANNULEE", "ECHEC_CONFIRMATION", null);
            } catch (RuntimeException ex2) {
                log.error("Impossible de passer la commande {} en ANNULEE : {}", commandeId, ex2.getMessage());
            }
            throw new ServiceIndisponibleException("commande-service",
                    "La confirmation de la commande a échoué ; la réservation de stock a été libérée (libération="
                            + liberee + ").", commandeId);
        }

        log.info("Commande {} confirmée avec la réservation {}.", commandeId, reference);
        return trouver(commandeId);
    }
}
