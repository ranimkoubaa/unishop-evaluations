package tn.unishop.orchestrateur.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.unishop.orchestrateur.service.OrchestrationService;
import tn.unishop.orchestrateur.web.dto.CommandeOrchestreeRequest;
import tn.unishop.orchestrateur.web.dto.InstanceDetailResponse;
import tn.unishop.orchestrateur.web.dto.InstanceResumeResponse;
import tn.unishop.orchestrateur.web.dto.ProcessusResponse;
import tn.unishop.orchestrateur.web.dto.ResultatOrchestrationResponse;
import tn.unishop.orchestrateur.web.dto.SanteResponse;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/orchestration")
@Tag(name = "Orchestration BPMN", description = "Pilotage du processus de commande UniShop orchestré par le moteur Camunda BPMN 2.0")
public class OrchestrationController {

    private final OrchestrationService orchestrationService;

    public OrchestrationController(OrchestrationService orchestrationService) {
        this.orchestrationService = orchestrationService;
    }

    @PostMapping("/commandes")
    @Operation(
            summary = "Lancer le processus de commande UniShop",
            description = "Valide la demande, démarre une instance du processus BPMN processus-commande-unishop "
                    + "et retourne le résultat complet avec la trace des activités exécutées. "
                    + "Le processus consomme les services Web REST GET /api/produits/{id}, POST /api/commandes et GET /api/commandes/{id} d'UniShop."
    )
    @ApiResponse(responseCode = "201", description = "Processus terminé et commande confirmée (finConfirmee)")
    @ApiResponse(responseCode = "200", description = "Processus terminé par un refus métier : stock insuffisant, produit introuvable ou création refusée")
    @ApiResponse(responseCode = "400", description = "Demande invalide ou JSON mal formé")
    @ApiResponse(responseCode = "503", description = "Service Web UniShop indisponible : le processus a suivi le chemin d'erreur")
    public ResponseEntity<ResultatOrchestrationResponse> lancer(@Valid @RequestBody CommandeOrchestreeRequest requete) {
        ResultatOrchestrationResponse resultat = orchestrationService.lancer(requete);
        if ("CONFIRMEE".equals(resultat.statut())) {
            URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                    .path("/api/orchestration/instances/{id}")
                    .buildAndExpand(resultat.processInstanceId())
                    .toUri();
            return ResponseEntity.created(location).body(resultat);
        }
        HttpStatus statutHttp = "SERVICE_INDISPONIBLE".equals(resultat.statut())
                ? HttpStatus.SERVICE_UNAVAILABLE
                : HttpStatus.OK;
        return ResponseEntity.status(statutHttp).body(resultat);
    }

    @GetMapping("/instances")
    @Operation(summary = "Lister les dernières instances orchestrées", description = "Triées de la plus récente à la plus ancienne.")
    @ApiResponse(responseCode = "200", description = "Liste des instances avec leur statut et leur durée")
    public List<InstanceResumeResponse> instances(
            @Parameter(description = "Nombre maximum d'instances retournées (1 à 50)", example = "10")
            @RequestParam(defaultValue = "10") int limite
    ) {
        return orchestrationService.listerInstances(limite);
    }

    @GetMapping("/instances/{id}")
    @Operation(summary = "Détail d'une instance orchestrée", description = "Résultat, trace ordonnée des activités BPMN et variables du processus.")
    @ApiResponse(responseCode = "200", description = "Instance trouvée")
    @ApiResponse(responseCode = "404", description = "Instance introuvable")
    public InstanceDetailResponse instance(
            @Parameter(description = "Identifiant de l'instance de processus", example = "4f1c2b9e-0a4c-11f1-9b7a-0242ac120002")
            @PathVariable String id
    ) {
        return orchestrationService.detail(id);
    }

    @GetMapping("/processus")
    @Operation(summary = "Lister les définitions du processus BPMN déployées")
    @ApiResponse(responseCode = "200", description = "Définitions déployées dans le moteur Camunda")
    public List<ProcessusResponse> processus() {
        return orchestrationService.listerProcessus();
    }

    @GetMapping("/sante")
    @Operation(
            summary = "Vérifier la disponibilité du service Web UniShop",
            description = "Teste GET /api/produits sur l'API UniShop et mesure la latence. Utile pour interpréter le chemin d'erreur du processus."
    )
    @ApiResponse(responseCode = "200", description = "État de disponibilité du fournisseur UniShop")
    public SanteResponse sante() {
        return orchestrationService.sante();
    }
}
