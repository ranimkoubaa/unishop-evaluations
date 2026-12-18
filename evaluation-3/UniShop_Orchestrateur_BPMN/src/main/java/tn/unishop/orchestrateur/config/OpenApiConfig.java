package tn.unishop.orchestrateur.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Métadonnées de la documentation OpenAPI de l'orchestrateur.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI unishopOrchestrateurOpenApi() {
        return new OpenAPI().info(new Info()
                .title("UniShop Orchestrateur BPMN")
                .version("3.0.0")
                .description("API de l'orchestrateur SOA : lancement du processus BPMN 2.0 "
                        + "processus-commande-unishop sur le moteur Camunda 7 et consultation de l'historique des instances. "
                        + "Chaque activité de service consomme l'API REST UniShop de l'Évaluation 2."));
    }
}
