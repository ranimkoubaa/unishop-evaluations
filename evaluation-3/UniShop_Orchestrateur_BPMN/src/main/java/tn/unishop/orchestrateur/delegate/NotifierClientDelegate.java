package tn.unishop.orchestrateur.delegate;

import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Activité de service "Notifier le client".
 * Simule l'envoi d'une confirmation par e-mail et journalise la notification dans le processus.
 */
@Component("notifierClientDelegate")
public class NotifierClientDelegate implements JavaDelegate {

    private static final Logger log = LoggerFactory.getLogger(NotifierClientDelegate.class);

    @Override
    public void execute(DelegateExecution execution) {
        String nom = (String) execution.getVariable("nom");
        String email = (String) execution.getVariable("email");
        Integer commandeId = (Integer) execution.getVariable("commandeId");
        String montantTotal = (String) execution.getVariable("montantTotal");
        String notification = "Confirmation envoyée à " + nom + " (" + email + ") pour la commande n°"
                + commandeId + " d'un montant de " + montantTotal + " TND.";
        execution.setVariable("notification", notification);
        log.info("[{}] Notification simulée : {}", execution.getProcessInstanceId(), notification);
    }
}
