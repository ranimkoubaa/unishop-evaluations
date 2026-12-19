package tn.unishop.passerelle.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayRoutesConfig {

    @Bean
    public RouteLocator routesUniShop(
            RouteLocatorBuilder builder,
            @Value("${unishop.services.produit-url}") String produitUrl,
            @Value("${unishop.services.stock-url}") String stockUrl,
            @Value("${unishop.services.commande-url}") String commandeUrl) {
        return builder.routes()
                .route("produit-service", route -> route
                        .path("/api/produits/**")
                        .uri(produitUrl))
                .route("stock-service", route -> route
                        .path("/api/stocks/**")
                        .uri(stockUrl))
                .route("commande-service", route -> route
                        .path("/api/commandes/**")
                        .uri(commandeUrl))
                .build();
    }
}
