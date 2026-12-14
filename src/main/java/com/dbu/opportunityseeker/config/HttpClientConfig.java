package com.dbu.opportunityseeker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class HttpClientConfig {

    @Bean
    public RestClient searchRestClient(AppProperties properties) {
        return build(properties, properties.search().timeoutSeconds());
    }

    @Bean
    public RestClient aiRestClient(AppProperties properties) {
        return build(properties, properties.ai().timeoutSeconds());
    }

    private RestClient build(AppProperties properties, int readTimeoutSeconds) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(Math.max(5, readTimeoutSeconds)));
        return RestClient.builder()
                .requestFactory(factory)
                .defaultHeader("User-Agent", properties.fetch().userAgent())
                .build();
    }
}
