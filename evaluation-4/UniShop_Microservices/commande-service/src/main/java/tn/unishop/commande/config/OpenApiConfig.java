package tn.unishop.commande.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI unishopCommandeOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("UniShop Microservices - Service Commande")
                .version("4.0.0")
                .description("Microservice autonome des commandes UniShop. Il possède sa propre base unishop_commande, "
                        + "appelle le service produit pour le catalogue et le service stock pour réserver ou libérer du stock."));
    }
}
