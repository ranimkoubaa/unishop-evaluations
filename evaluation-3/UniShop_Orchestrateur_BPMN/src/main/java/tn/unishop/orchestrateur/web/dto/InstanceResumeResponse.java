package tn.unishop.orchestrateur.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(description = "Résumé d'une instance de processus orchestrée")
public record InstanceResumeResponse(
        String processInstanceId,
        String businessKey,
        String statut,
        String motifRefus,
        String message,
        Integer commandeId,
        String nom,
        String nomProduit,
        Integer quantite,
        BigDecimal montantTotal,
        Instant debut,
        Instant fin,
        Long dureeMs
) {
    public static InstanceResumeResponse from(ResultatOrchestrationResponse resultat) {
        return new InstanceResumeResponse(
                resultat.processInstanceId(),
                resultat.businessKey(),
                resultat.statut(),
                resultat.motifRefus(),
                resultat.message(),
                resultat.commandeId(),
                resultat.nom(),
                resultat.nomProduit(),
                resultat.quantite(),
                resultat.montantTotal(),
                resultat.debut(),
                resultat.fin(),
                resultat.dureeMs()
        );
    }
}
