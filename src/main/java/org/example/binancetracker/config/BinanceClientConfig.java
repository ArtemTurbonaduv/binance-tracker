package org.example.binancetracker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class BinanceClientConfig {

    @Bean
    public RestClient binanceRestClient(BinanceProperties properties) {
        BinanceProperties.Api api = properties.getApi();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(api.getConnectTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(api.getReadTimeoutMs()));

        return RestClient.builder()
                .baseUrl(api.getBaseUrl())
                .requestFactory(factory)
                .build();
    }
}