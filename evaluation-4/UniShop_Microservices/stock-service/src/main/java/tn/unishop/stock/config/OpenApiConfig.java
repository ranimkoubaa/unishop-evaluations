package tn.unishop.stock.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI unishopStockOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("UniShop Microservices - Service Stock")
                .version("4.0.0")
                .description("Microservice autonome du stock UniShop. Il possède sa propre base unishop_stock, "
                        + "gère les réservations idempotentes et les libérations de compensation."));
    }
}
