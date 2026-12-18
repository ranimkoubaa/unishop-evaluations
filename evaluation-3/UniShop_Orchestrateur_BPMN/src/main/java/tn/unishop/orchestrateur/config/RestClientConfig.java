package tn.unishop.orchestrateur.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Client HTTP dedie au service Web UniShop.
 * Les delais sont configurables pour illustrer la tolerance aux pannes du fournisseur.
 */
@Configuration
public class RestClientConfig {

    @Bean
    public RestClient uniShopRestClient(
            RestClient.Builder builder,
            @Value("${unishop.api.base-url}") String baseUrl,
            @Value("${unishop.api.connect-timeout-ms:3000}") int connectTimeoutMs,
            @Value("${unishop.api.read-timeout-ms:8000}") int readTimeoutMs
    ) {
        SimpleClientHttpRequestFactory fabrique = new SimpleClientHttpRequestFactory();
        fabrique.setConnectTimeout(connectTimeoutMs);
        fabrique.setReadTimeout(readTimeoutMs);
        return builder
                .baseUrl(baseUrl)
                .requestFactory(fabrique)
                .build();
    }
}
