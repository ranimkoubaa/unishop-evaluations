package tn.unishop.orchestrateur.delegate;

import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Activité de service "Notifier le refus".
 * Un seul nœud mutualise les deux chemins de refus : stock insuffisant détecté par la passerelle
 * ou création refusée par l'API UniShop.
 */
@Component("notifierRefusDelegate")
public class NotifierRefusDelegate implements JavaDelegate {

    private static final Logger log = LoggerFactory.getLogger(NotifierRefusDelegate.class);

    @Override
    public void execute(DelegateExecution execution) {
        String nom = (String) execution.getVariable("nom");
        String email = (String) execution.getVariable("email");
        String motif = (String) execution.getVariable("motifRefus");
        String message = (String) execution.getVariable("messageRefus");
        if (motif == null || motif.isBlank()) {
            motif = "STOCK_INSUFFISANT";
            if (message == null || message.isBlank()) {
                String nomProduit = (String) execution.getVariable("nomProduit");
                Integer quantite = (Integer) execution.getVariable("quantite");
                Integer stock = (Integer) execution.getVariable("stockDisponible");
                message = "Stock insuffisant pour '" + nomProduit + "' : quantité demandée "
                        + quantite + ", stock disponible " + stock + ".";
            }
            execution.setVariable("motifRefus", motif);
            execution.setVariable("messageRefus", message);
        }
        String notification = "Refus notifié à " + nom + " (" + email + ") : " + message;
        execution.setVariable("notification", notification);
        log.warn("[{}] Notification simulée : {}", execution.getProcessInstanceId(), notification);
    }
}
