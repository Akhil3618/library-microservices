package com.akhil.library.loan.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Clock;
import java.time.Duration;

@Configuration
public class AppConfig {

    /**
     * HTTP client for book-service. The base URL comes from configuration
     * (localhost when run by hand, the container name under Docker Compose).
     * Timeouts stop a slow book-service from tying up loan-service threads.
     */
    @Bean
    public RestClient bookServiceRestClient(RestClient.Builder builder,
                                            @Value("${book-service.url}") String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        return builder.baseUrl(baseUrl).requestFactory(requestFactory).build();
    }

    /**
     * Injected wherever "today" is needed, so tests can fix the date.
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
