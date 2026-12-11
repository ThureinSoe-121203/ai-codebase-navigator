package com.thurein.codebase.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    /**
     * Prototype scope matters: GitHubClient and LlmClient each mutate their
     * builder (different base URLs and Authorization headers). A shared
     * singleton builder would leak one client's settings into the other.
     */
    @Bean
    @Scope("prototype")
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }
}
