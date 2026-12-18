package tn.unishop.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.domain.Commande;
import tn.unishop.domain.Produit;
import tn.unishop.dto.CommandeRequest;
import tn.unishop.dto.CommandeResponse;
import tn.unishop.exception.CommandeIntrouvableException;
import tn.unishop.exception.ProduitIntrouvableException;
import tn.unishop.exception.StockInsuffisantException;
import tn.unishop.repository.CommandeRepository;
import tn.unishop.repository.ProduitRepository;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CommandeService {

    private final ProduitRepository produitRepository;
    private final CommandeRepository commandeRepository;

    public CommandeService(ProduitRepository produitRepository, CommandeRepository commandeRepository) {
        this.produitRepository = produitRepository;
        this.commandeRepository = commandeRepository;
    }

    @Transactional(readOnly = true)
    public List<CommandeResponse> lister() {
        return commandeRepository.findAll().stream()
                .map(CommandeResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CommandeResponse trouver(int id) {
        return commandeRepository.findById(id)
                .map(CommandeResponse::from)
                .orElseThrow(() -> new CommandeIntrouvableException(id));
    }

    /**
     * Crée le client, la commande et sa ligne puis décrémente le stock dans une seule transaction.
     * La ligne du produit est verrouillée (SELECT ... FOR UPDATE) pour éviter les ventes simultanées
     * au-delà du stock disponible.
     */
    @Transactional
    public CommandeResponse creer(CommandeRequest requete) {
        Produit produit = produitRepository.findByIdForUpdate(requete.produitId())
                .orElseThrow(() -> new ProduitIntrouvableException(requete.produitId()));

        if (produit.getStock() < requete.quantite()) {
            throw new StockInsuffisantException(produit.getId(), requete.quantite(), produit.getStock());
        }

        String nom = requete.nom().trim();
        String email = requete.email().trim();

        int clientId = commandeRepository.insertClient(nom, email);
        BigDecimal montantTotal = produit.getPrix().multiply(BigDecimal.valueOf(requete.quantite()));
        int commandeId = commandeRepository.insertCommande(clientId, montantTotal);
        commandeRepository.insertLigne(commandeId, produit.getId(), requete.quantite(), produit.getPrix());

        boolean stockMisAJour = produitRepository.decrementerStock(produit.getId(), requete.quantite());
        if (!stockMisAJour) {
            // Le verrou empêche normalement ce cas, mais on lève l'exception pour annuler toute la transaction.
            throw new StockInsuffisantException(produit.getId(), requete.quantite(), 0);
        }

        Commande commande = commandeRepository.findById(commandeId)
                .orElseThrow(() -> new CommandeIntrouvableException(commandeId));
        return CommandeResponse.from(commande);
    }
}
