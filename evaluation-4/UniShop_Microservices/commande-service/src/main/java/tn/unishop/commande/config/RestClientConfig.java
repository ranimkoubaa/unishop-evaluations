package tn.unishop.commande.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean("produitRestClient")
    public RestClient produitRestClient(
            @Value("${unishop.services.produit-url}") String baseUrl,
            @Value("${unishop.http.connect-timeout-ms:3000}") int connectTimeoutMs,
            @Value("${unishop.http.read-timeout-ms:8000}") int readTimeoutMs) {
        return construire(baseUrl, connectTimeoutMs, readTimeoutMs);
    }

    @Bean("stockRestClient")
    public RestClient stockRestClient(
            @Value("${unishop.services.stock-url}") String baseUrl,
            @Value("${unishop.http.connect-timeout-ms:3000}") int connectTimeoutMs,
            @Value("${unishop.http.read-timeout-ms:8000}") int readTimeoutMs) {
        return construire(baseUrl, connectTimeoutMs, readTimeoutMs);
    }

    private RestClient construire(String baseUrl, int connectTimeoutMs, int readTimeoutMs) {
        SimpleClientHttpRequestFactory fabrique = new SimpleClientHttpRequestFactory();
        fabrique.setConnectTimeout(connectTimeoutMs);
        fabrique.setReadTimeout(readTimeoutMs);
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(fabrique)
                .build();
    }
}
