package tn.unishop.produit.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI unishopProduitOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("UniShop Microservices - Service Produit")
                .version("4.0.0")
                .description("Microservice autonome du catalogue UniShop. Il possède sa propre base unishop_produit "
                        + "et ne connaît ni le stock ni les commandes."));
    }
}
