package tn.unishop.orchestrateur.delegate;

import org.camunda.bpm.engine.delegate.BpmnError;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tn.unishop.orchestrateur.client.UniShopClient;
import tn.unishop.orchestrateur.client.dto.CommandeApi;
import tn.unishop.orchestrateur.client.dto.CommandeRequeteApi;
import tn.unishop.orchestrateur.client.dto.LigneCommandeApi;
import tn.unishop.orchestrateur.client.exception.ProduitIntrouvableException;
import tn.unishop.orchestrateur.client.exception.RequeteRefuseeException;
import tn.unishop.orchestrateur.client.exception.ServiceIndisponibleException;
import tn.unishop.orchestrateur.client.exception.StockInsuffisantException;

/**
 * Activité de service "Créer la commande".
 * Consomme POST /api/commandes et distingue les refus métier (409, 404, 400)
 * des pannes techniques (5xx, timeout, connexion refusée) qui lèvent une erreur BPMN.
 */
@Component("creerCommandeDelegate")
public class CreerCommandeDelegate implements JavaDelegate {

    private static final Logger log = LoggerFactory.getLogger(CreerCommandeDelegate.class);

    private final UniShopClient uniShopClient;

    public CreerCommandeDelegate(UniShopClient uniShopClient) {
        this.uniShopClient = uniShopClient;
    }

    @Override
    public void execute(DelegateExecution execution) {
        int produitId = (Integer) execution.getVariable("produitId");
        int quantite = (Integer) execution.getVariable("quantite");
        String nom = (String) execution.getVariable("nom");
        String email = (String) execution.getVariable("email");
        try {
            CommandeApi commande = uniShopClient.creerCommande(
                    new CommandeRequeteApi(produitId, nom, email, quantite));
            execution.setVariable("commandeCreee", true);
            execution.setVariable("commandeId", commande.id());
            execution.setVariable("statutCommande", commande.statut());
            execution.setVariable("dateCommande", commande.dateCommande());
            execution.setVariable("montantTotal", commande.montantTotal().toPlainString());
            if (commande.lignes() != null && !commande.lignes().isEmpty()) {
                LigneCommandeApi ligne = commande.lignes().get(0);
                execution.setVariable("ligneResume",
                        ligne.nomProduit() + " x " + ligne.quantite() + " = " + ligne.sousTotal().toPlainString() + " TND");
            }
            log.info("[{}] Commande n°{} créée par le service UniShop pour {} TND",
                    execution.getProcessInstanceId(), commande.id(), commande.montantTotal());
        } catch (StockInsuffisantException ex) {
            execution.setVariable("commandeCreee", false);
            execution.setVariable("motifRefus", "STOCK_INSUFFISANT");
            execution.setVariable("messageRefus", ex.getMessage());
            log.warn("[{}] Création refusée par UniShop (stock insuffisant) : {}",
                    execution.getProcessInstanceId(), ex.getMessage());
        } catch (ProduitIntrouvableException ex) {
            execution.setVariable("commandeCreee", false);
            execution.setVariable("motifRefus", "PRODUIT_INTROUVABLE");
            execution.setVariable("messageRefus", ex.getMessage());
            log.warn("[{}] Création refusée par UniShop (produit introuvable) : {}",
                    execution.getProcessInstanceId(), ex.getMessage());
        } catch (RequeteRefuseeException ex) {
            execution.setVariable("commandeCreee", false);
            execution.setVariable("motifRefus", "CREATION_REFUSEE");
            execution.setVariable("messageRefus", ex.getMessage());
            log.warn("[{}] Création refusée par UniShop (requête invalide) : {}",
                    execution.getProcessInstanceId(), ex.getMessage());
        } catch (ServiceIndisponibleException ex) {
            execution.setVariable("commandeCreee", false);
            execution.setVariable("serviceDisponible", false);
            execution.setVariable("motifRefus", "SERVICE_INDISPONIBLE");
            execution.setVariable("messageRefus", ex.getMessage());
            log.error("[{}] Service indisponible pendant la création de la commande : {}",
                    execution.getProcessInstanceId(), ex.getMessage());
            throw new BpmnError("ERREUR_SERVICE", ex.getMessage());
        }
    }
}
