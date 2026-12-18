package tn.unishop.orchestrateur.delegate;

import org.camunda.bpm.engine.delegate.BpmnError;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tn.unishop.orchestrateur.client.UniShopClient;
import tn.unishop.orchestrateur.client.dto.CommandeApi;
import tn.unishop.orchestrateur.client.dto.ProduitApi;
import tn.unishop.orchestrateur.client.exception.CommandeIntrouvableException;
import tn.unishop.orchestrateur.client.exception.ProduitIntrouvableException;
import tn.unishop.orchestrateur.client.exception.ServiceIndisponibleException;

import java.math.BigDecimal;

/**
 * Activité de service "Vérifier la commande".
 * Relit la commande créée (GET /api/commandes/{id}) pour contrôler sa cohérence,
 * puis relit le produit (GET /api/produits/{id}) pour récupérer le stock restant.
 */
@Component("verifierCommandeDelegate")
public class VerifierCommandeDelegate implements JavaDelegate {

    private static final Logger log = LoggerFactory.getLogger(VerifierCommandeDelegate.class);

    private final UniShopClient uniShopClient;

    public VerifierCommandeDelegate(UniShopClient uniShopClient) {
        this.uniShopClient = uniShopClient;
    }

    @Override
    public void execute(DelegateExecution execution) {
        int commandeId = (Integer) execution.getVariable("commandeId");
        int produitId = (Integer) execution.getVariable("produitId");
        String montantAttendu = (String) execution.getVariable("prixTotal");
        try {
            CommandeApi commande = uniShopClient.trouverCommande(commandeId);
            boolean coherente = montantAttendu == null
                    || commande.montantTotal().compareTo(new BigDecimal(montantAttendu)) == 0;
            execution.setVariable("commandeVerifiee", coherente);
            execution.setVariable("statutCommande", commande.statut());
            execution.setVariable("montantTotal", commande.montantTotal().toPlainString());
            execution.setVariable("dateCommande", commande.dateCommande());
            ProduitApi produit = uniShopClient.trouverProduit(produitId);
            execution.setVariable("stockRestant", produit.stock());
            log.info("[{}] Commande n°{} vérifiée (statut {}, montant {} TND, cohérence {}, stock restant du produit {} : {})",
                    execution.getProcessInstanceId(), commandeId, commande.statut(),
                    commande.montantTotal(), coherente, produitId, produit.stock());
        } catch (CommandeIntrouvableException | ProduitIntrouvableException ex) {
            execution.setVariable("serviceDisponible", false);
            execution.setVariable("motifRefus", "SERVICE_INDISPONIBLE");
            execution.setVariable("messageRefus", "Vérification impossible : " + ex.getMessage());
            log.error("[{}] Vérification impossible : {}",
                    execution.getProcessInstanceId(), ex.getMessage());
            throw new BpmnError("ERREUR_SERVICE", ex.getMessage());
        } catch (ServiceIndisponibleException ex) {
            execution.setVariable("serviceDisponible", false);
            execution.setVariable("motifRefus", "SERVICE_INDISPONIBLE");
            execution.setVariable("messageRefus", ex.getMessage());
            log.error("[{}] Service indisponible pendant la vérification de la commande : {}",
                    execution.getProcessInstanceId(), ex.getMessage());
            throw new BpmnError("ERREUR_SERVICE", ex.getMessage());
        }
    }
}
