package tn.unishop.passerelle.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/passerelle")
public class PasserelleController {

    private record ServiceCible(String nom, String url) {
    }

    private final WebClient webClient;
    private final List<ServiceCible> services;

    public PasserelleController(
            WebClient.Builder webClientBuilder,
            @Value("${unishop.services.produit-url}") String produitUrl,
            @Value("${unishop.services.stock-url}") String stockUrl,
            @Value("${unishop.services.commande-url}") String commandeUrl) {
        this.webClient = webClientBuilder.build();
        this.services = List.of(
                new ServiceCible("produit-service", produitUrl),
                new ServiceCible("stock-service", stockUrl),
                new ServiceCible("commande-service", commandeUrl));
    }

    @GetMapping("/services")
    @SuppressWarnings("unchecked")
    public Mono<Map<String, Object>> etatDesServices() {
        return Flux.fromIterable(services)
                .flatMapSequential(this::etatService)
                .collectList()
                .map(liste -> {
                    Map<String, Object> reponse = new LinkedHashMap<>();
                    Map<String, Object> passerelle = new LinkedHashMap<>();
                    passerelle.put("nom", "passerelle-service");
                    passerelle.put("statut", "UP");
                    reponse.put("passerelle", passerelle);
                    reponse.put("services", liste);
                    reponse.put("horodatage", Instant.now().toString());
                    return reponse;
                });
    }

    @SuppressWarnings("unchecked")
    private Mono<Map<String, Object>> etatService(ServiceCible service) {
        return webClient.get()
                .uri(service.url() + "/actuator/health")
                .exchangeToMono(reponse -> reponse.bodyToMono(Map.class)
                        .defaultIfEmpty(Map.of())
                        .map(corps -> {
                            Map<String, Object> resultat = new LinkedHashMap<>();
                            resultat.put("nom", service.nom());
                            resultat.put("url", service.url());
                            Object statut = corps.get("status");
                            resultat.put("statut", statut == null
                                    ? (reponse.statusCode().is2xxSuccessful() ? "UP" : "DOWN")
                                    : String.valueOf(statut));
                            Object composants = corps.get("components");
                            if (composants instanceof Map<?, ?> composantsMap
                                    && composantsMap.get("db") instanceof Map<?, ?> base) {
                                resultat.put("baseDeDonnees", String.valueOf(base.get("status")));
                            }
                            return resultat;
                        }))
                .timeout(Duration.ofSeconds(3))
                .onErrorResume(erreur -> {
                    Map<String, Object> resultat = new LinkedHashMap<>();
                    resultat.put("nom", service.nom());
                    resultat.put("url", service.url());
                    resultat.put("statut", "DOWN");
                    resultat.put("erreur", "Service injoignable");
                    return Mono.just(resultat);
                });
    }
}
