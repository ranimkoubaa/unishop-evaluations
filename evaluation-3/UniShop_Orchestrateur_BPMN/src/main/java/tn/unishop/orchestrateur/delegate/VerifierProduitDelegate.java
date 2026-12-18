package tn.unishop.orchestrateur.delegate;

import org.camunda.bpm.engine.delegate.BpmnError;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tn.unishop.orchestrateur.client.UniShopClient;
import tn.unishop.orchestrateur.client.dto.ProduitApi;
import tn.unishop.orchestrateur.client.exception.ProduitIntrouvableException;
import tn.unishop.orchestrateur.client.exception.ServiceIndisponibleException;

import java.math.BigDecimal;

/**
 * Activité de service "Vérifier le produit".
 * Consomme GET /api/produits/{id} et alimente les variables du processus.
 */
@Component("verifierProduitDelegate")
public class VerifierProduitDelegate implements JavaDelegate {

    private static final Logger log = LoggerFactory.getLogger(VerifierProduitDelegate.class);

    private final UniShopClient uniShopClient;

    public VerifierProduitDelegate(UniShopClient uniShopClient) {
        this.uniShopClient = uniShopClient;
    }

    @Override
    public void execute(DelegateExecution execution) {
        int produitId = (Integer) execution.getVariable("produitId");
        int quantite = (Integer) execution.getVariable("quantite");
        try {
            ProduitApi produit = uniShopClient.trouverProduit(produitId);
            execution.setVariable("produitExiste", true);
            execution.setVariable("serviceDisponible", true);
            execution.setVariable("nomProduit", produit.nom());
            execution.setVariable("prixUnitaire", produit.prix().toPlainString());
            execution.setVariable("stockDisponible", produit.stock());
            BigDecimal total = produit.prix().multiply(BigDecimal.valueOf(quantite));
            execution.setVariable("prixTotal", total.toPlainString());
            log.info("[{}] Produit {} trouvé : {} (stock {}, total attendu {} TND)",
                    execution.getProcessInstanceId(), produitId, produit.nom(), produit.stock(), total);
        } catch (ProduitIntrouvableException ex) {
            execution.setVariable("produitExiste", false);
            execution.setVariable("motifRefus", "PRODUIT_INTROUVABLE");
            execution.setVariable("messageRefus", ex.getMessage());
            log.warn("[{}] Produit {} introuvable : {}",
                    execution.getProcessInstanceId(), produitId, ex.getMessage());
        } catch (ServiceIndisponibleException ex) {
            execution.setVariable("serviceDisponible", false);
            execution.setVariable("motifRefus", "SERVICE_INDISPONIBLE");
            execution.setVariable("messageRefus", ex.getMessage());
            log.error("[{}] Service indisponible pendant la vérification du produit : {}",
                    execution.getProcessInstanceId(), ex.getMessage());
            throw new BpmnError("ERREUR_SERVICE", ex.getMessage());
        }
    }
}
