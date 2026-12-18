package tn.unishop.orchestrateur.service;

import org.camunda.bpm.engine.HistoryService;
import org.camunda.bpm.engine.RepositoryService;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.history.HistoricProcessInstance;
import org.camunda.bpm.engine.repository.ProcessDefinition;
import org.camunda.bpm.engine.runtime.ProcessInstance;
import org.springframework.stereotype.Service;
import tn.unishop.orchestrateur.client.UniShopClient;
import tn.unishop.orchestrateur.client.dto.DisponibiliteApi;
import tn.unishop.orchestrateur.web.dto.CommandeOrchestreeRequest;
import tn.unishop.orchestrateur.web.dto.InstanceDetailResponse;
import tn.unishop.orchestrateur.web.dto.InstanceResumeResponse;
import tn.unishop.orchestrateur.web.dto.ProcessusResponse;
import tn.unishop.orchestrateur.web.dto.ResultatOrchestrationResponse;
import tn.unishop.orchestrateur.web.dto.SanteResponse;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Façade applicative de l'orchestrateur : demarre les instances BPMN,
 * expose leur historique et interroge la sante du fournisseur UniShop.
 */
@Service
public class OrchestrationService {

    public static final String CLE_PROCESSUS = "processus-commande-unishop";

    private final RuntimeService runtimeService;
    private final HistoryService historyService;
    private final RepositoryService repositoryService;
    private final ResultatService resultatService;
    private final UniShopClient uniShopClient;

    public OrchestrationService(
            RuntimeService runtimeService,
            HistoryService historyService,
            RepositoryService repositoryService,
            ResultatService resultatService,
            UniShopClient uniShopClient
    ) {
        this.runtimeService = runtimeService;
        this.historyService = historyService;
        this.repositoryService = repositoryService;
        this.resultatService = resultatService;
        this.uniShopClient = uniShopClient;
    }

    /**
     * Demarre une instance du processus de commande. Toutes les activites etant synchrones,
     * l'instance se termine avant le retour de la methode et son resultat est relu dans l'historique.
     */
    public ResultatOrchestrationResponse lancer(CommandeOrchestreeRequest requete) {
        Map<String, Object> variables = new HashMap<>();
        variables.put("produitId", requete.produitId());
        variables.put("nom", requete.nom().trim());
        variables.put("email", requete.email().trim());
        variables.put("quantite", requete.quantite());

        String businessKey = "CMD-" + UUID.randomUUID();
        ProcessInstance instance = runtimeService.startProcessInstanceByKey(CLE_PROCESSUS, businessKey, variables);
        return resultatService.construire(instance.getProcessInstanceId());
    }

    public List<InstanceResumeResponse> listerInstances(int limite) {
        int taille = Math.max(1, Math.min(limite, 50));
        List<HistoricProcessInstance> instances = historyService.createHistoricProcessInstanceQuery()
                .processDefinitionKey(CLE_PROCESSUS)
                .orderByProcessInstanceStartTime().desc()
                .listPage(0, taille);
        return instances.stream()
                .map(instance -> InstanceResumeResponse.from(resultatService.construire(instance.getId())))
                .toList();
    }

    public InstanceDetailResponse detail(String processInstanceId) {
        ResultatOrchestrationResponse resultat = resultatService.construire(processInstanceId);
        return new InstanceDetailResponse(resultat, resultatService.variables(processInstanceId));
    }

    public List<ProcessusResponse> listerProcessus() {
        return repositoryService.createProcessDefinitionQuery()
                .processDefinitionKey(CLE_PROCESSUS)
                .orderByProcessDefinitionVersion().desc()
                .list()
                .stream()
                .map(OrchestrationService::versReponse)
                .toList();
    }

    public SanteResponse sante() {
        DisponibiliteApi disponibilite = uniShopClient.verifierSante();
        return new SanteResponse(
                disponibilite.disponible(),
                disponibilite.message(),
                disponibilite.latenceMs(),
                Instant.now()
        );
    }

    private static ProcessusResponse versReponse(ProcessDefinition definition) {
        return new ProcessusResponse(
                definition.getId(),
                definition.getKey(),
                definition.getName(),
                definition.getVersion(),
                definition.getDeploymentId(),
                definition.getResourceName(),
                definition.isSuspended()
        );
    }
}
