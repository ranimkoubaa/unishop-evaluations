package tn.unishop.orchestrateur.service;

import org.camunda.bpm.engine.HistoryService;
import org.camunda.bpm.engine.RepositoryService;
import org.camunda.bpm.engine.history.HistoricActivityInstance;
import org.camunda.bpm.engine.history.HistoricProcessInstance;
import org.camunda.bpm.engine.history.HistoricVariableInstance;
import org.camunda.bpm.model.bpmn.BpmnModelInstance;
import org.camunda.bpm.model.bpmn.instance.BoundaryEvent;
import org.camunda.bpm.model.bpmn.instance.FlowElement;
import org.camunda.bpm.model.bpmn.instance.FlowNode;
import org.camunda.bpm.model.bpmn.instance.Process;
import org.camunda.bpm.model.bpmn.instance.SequenceFlow;
import org.springframework.stereotype.Service;
import tn.unishop.orchestrateur.exception.ProcessusIntrouvableException;
import tn.unishop.orchestrateur.web.dto.EtapeResponse;
import tn.unishop.orchestrateur.web.dto.ResultatOrchestrationResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reconstruit le résultat métier d'une instance à partir de l'historique Camunda :
 * événement de fin atteint, variables du processus et trace ordonnée des activités.
 * L'ordre de la trace combine l'horodatage de début et le rang topologique de l'activité
 * dans le graphe BPMN, ce qui garantit un ordre stable même lorsque deux activités
 * partagent la même milliseconde.
 */
@Service
public class ResultatService {

    private final HistoryService historyService;
    private final RepositoryService repositoryService;
    private final Map<String, Map<String, Integer>> rangsParDefinition = new ConcurrentHashMap<>();

    public ResultatService(HistoryService historyService, RepositoryService repositoryService) {
        this.historyService = historyService;
        this.repositoryService = repositoryService;
    }

    public ResultatOrchestrationResponse construire(String processInstanceId) {
        HistoricProcessInstance instance = historyService.createHistoricProcessInstanceQuery()
                .processInstanceId(processInstanceId)
                .singleResult();
        if (instance == null) {
            throw new ProcessusIntrouvableException("Processus introuvable : " + processInstanceId + ".");
        }

        Map<String, Object> variables = new LinkedHashMap<>();
        for (HistoricVariableInstance variable : historyService.createHistoricVariableInstanceQuery()
                .processInstanceId(processInstanceId)
                .list()) {
            variables.put(variable.getName(), variable.getValue());
        }

        Map<String, Integer> rangs = rangs(instance.getProcessDefinitionId());
        List<HistoricActivityInstance> activites = new ArrayList<>(historyService.createHistoricActivityInstanceQuery()
                .processInstanceId(processInstanceId)
                .list());
        activites.sort(Comparator
                .comparing(HistoricActivityInstance::getStartTime, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparingInt(activite -> rangs.getOrDefault(activite.getActivityId(), 0)));

        List<EtapeResponse> etapes = new ArrayList<>();
        String evenementFin = null;
        int ordre = 1;
        for (HistoricActivityInstance activite : activites) {
            if ("sequenceFlow".equals(activite.getActivityType())) {
                continue;
            }
            if ("noneEndEvent".equals(activite.getActivityType()) || "endEvent".equals(activite.getActivityType())) {
                evenementFin = activite.getActivityId();
            }
            etapes.add(new EtapeResponse(
                    ordre++,
                    activite.getActivityId(),
                    activite.getActivityName(),
                    activite.getActivityType(),
                    instant(activite.getStartTime()),
                    instant(activite.getEndTime()),
                    duree(activite.getDurationInMillis(), activite.getStartTime(), activite.getEndTime())
            ));
        }

        String statut = statutDepuis(evenementFin);
        String motifRefus = texte(variables, "motifRefus");
        String messageRefus = texte(variables, "messageRefus");
        String notification = texte(variables, "notification");

        if ("PRODUIT_INTROUVABLE".equals(statut) && motifRefus == null) {
            motifRefus = "PRODUIT_INTROUVABLE";
        }
        if ("REFUSEE".equals(statut) && motifRefus == null) {
            motifRefus = "CREATION_REFUSEE";
        }
        if ("SERVICE_INDISPONIBLE".equals(statut) && motifRefus == null) {
            motifRefus = "SERVICE_INDISPONIBLE";
        }

        String message;
        if ("CONFIRMEE".equals(statut)) {
            message = notification != null ? notification : "Commande confirmée.";
        } else if ("EN_COURS".equals(statut)) {
            message = "Processus en cours d'exécution.";
        } else {
            message = messageRefus != null ? messageRefus : "Processus terminé avec le statut " + statut + ".";
        }

        return new ResultatOrchestrationResponse(
                instance.getId(),
                instance.getBusinessKey(),
                texte(variables, "nom"),
                texte(variables, "email"),
                statut,
                motifRefus,
                message,
                entier(variables, "commandeId"),
                texte(variables, "nomProduit"),
                entier(variables, "quantite"),
                decimal(variables, "prixUnitaire"),
                decimal(variables, "montantTotal"),
                entier(variables, "stockDisponible"),
                entier(variables, "stockRestant"),
                texte(variables, "dateCommande"),
                notification,
                Boolean.TRUE.equals(variables.get("serviceDisponible")),
                instant(instance.getStartTime()),
                instant(instance.getEndTime()),
                duree(instance.getDurationInMillis(), instance.getStartTime(), instance.getEndTime()),
                etapes
        );
    }

    /** Variables historiques de l'instance, triées par nom pour un affichage stable. */
    public Map<String, Object> variables(String processInstanceId) {
        Map<String, Object> variables = new TreeMap<>();
        for (HistoricVariableInstance variable : historyService.createHistoricVariableInstanceQuery()
                .processInstanceId(processInstanceId)
                .list()) {
            variables.put(variable.getName(), variable.getValue());
        }
        return variables;
    }

    /**
     * Calcule le rang topologique de chaque nœud du processus (plus long chemin depuis le départ,
     * les événements frontières étant rattachés à leur activité). Le résultat est mis en cache par définition.
     */
    private Map<String, Integer> rangs(String processDefinitionId) {
        return rangsParDefinition.computeIfAbsent(processDefinitionId, this::calculerRangs);
    }

    private Map<String, Integer> calculerRangs(String processDefinitionId) {
        BpmnModelInstance modele = repositoryService.getBpmnModelInstance(processDefinitionId);
        Map<String, Set<String>> successeurs = new LinkedHashMap<>();
        Set<String> noeuds = new LinkedHashSet<>();

        for (Process processus : modele.getModelElementsByType(Process.class)) {
            for (FlowElement element : processus.getFlowElements()) {
                if (element instanceof SequenceFlow flux) {
                    String source = flux.getSource().getId();
                    String cible = flux.getTarget().getId();
                    noeuds.add(source);
                    noeuds.add(cible);
                    successeurs.computeIfAbsent(source, cle -> new LinkedHashSet<>()).add(cible);
                } else if (element instanceof BoundaryEvent frontiere) {
                    String activite = frontiere.getAttributeValue("attachedToRef");
                    if (activite != null) {
                        noeuds.add(frontiere.getId());
                        successeurs.computeIfAbsent(activite, cle -> new LinkedHashSet<>()).add(frontiere.getId());
                        successeurs.computeIfAbsent(frontiere.getId(), cle -> new LinkedHashSet<>());
                    }
                } else if (element instanceof FlowNode noeud) {
                    noeuds.add(noeud.getId());
                    successeurs.computeIfAbsent(noeud.getId(), cle -> new LinkedHashSet<>());
                }
            }
        }

        Map<String, Integer> degreEntrant = new HashMap<>();
        for (String noeud : noeuds) {
            degreEntrant.putIfAbsent(noeud, 0);
        }
        for (Set<String> cibles : successeurs.values()) {
            for (String cible : cibles) {
                degreEntrant.merge(cible, 1, Integer::sum);
            }
        }

        Map<String, Integer> rangs = new HashMap<>();
        Deque<String> file = new ArrayDeque<>();
        for (String noeud : noeuds) {
            if (degreEntrant.getOrDefault(noeud, 0) == 0) {
                rangs.put(noeud, 0);
                file.add(noeud);
            }
        }
        while (!file.isEmpty()) {
            String courant = file.poll();
            int rangCourant = rangs.getOrDefault(courant, 0);
            for (String suivant : successeurs.getOrDefault(courant, Set.of())) {
                rangs.merge(suivant, rangCourant + 1, Math::max);
                int reste = degreEntrant.merge(suivant, -1, Integer::sum);
                if (reste <= 0) {
                    file.add(suivant);
                }
            }
        }
        return rangs;
    }

    private static String statutDepuis(String evenementFin) {
        if (evenementFin == null) {
            return "EN_COURS";
        }
        return switch (evenementFin) {
            case "finConfirmee" -> "CONFIRMEE";
            case "finRefusee" -> "REFUSEE";
            case "finProduitIntrouvable" -> "PRODUIT_INTROUVABLE";
            case "finServiceIndisponible" -> "SERVICE_INDISPONIBLE";
            default -> "EN_COURS";
        };
    }

    private static Instant instant(Date date) {
        return date == null ? null : date.toInstant();
    }

    private static Long duree(Long dureeCamunda, Date debut, Date fin) {
        if (dureeCamunda != null) {
            return dureeCamunda;
        }
        if (debut != null && fin != null) {
            return fin.getTime() - debut.getTime();
        }
        return null;
    }

    private static String texte(Map<String, Object> variables, String cle) {
        Object valeur = variables.get(cle);
        return valeur == null ? null : valeur.toString();
    }

    private static Integer entier(Map<String, Object> variables, String cle) {
        Object valeur = variables.get(cle);
        return valeur instanceof Number nombre ? nombre.intValue() : null;
    }

    private static BigDecimal decimal(Map<String, Object> variables, String cle) {
        String valeur = texte(variables, cle);
        if (valeur == null) {
            return null;
        }
        try {
            return new BigDecimal(valeur);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
