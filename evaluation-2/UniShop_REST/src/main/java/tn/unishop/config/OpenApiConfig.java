package tn.unishop.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI uniShopOpenApi() {
        return new OpenAPI().info(new Info()
                .title("UniShop REST API")
                .version("2.0.0")
                .description("""
                        API REST de l'application UniShop refactorisée.
                        Elle expose le catalogue, la recherche, le détail des produits,
                        la création et la consultation des commandes.
                        """)
                .contact(new Contact().name("Ranim Koubaa")));
    }
}
