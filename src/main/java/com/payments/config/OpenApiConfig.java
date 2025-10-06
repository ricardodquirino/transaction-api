package com.payments.config;

import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public GroupedOpenApi groupedOpenApi() {
        return GroupedOpenApi.builder().group("payments").pathsToMatch(
                "/accounts/**",
                "/operation-types/**",
                "/transactions/**").build();
    }

    @Bean
    public io.swagger.v3.oas.models.OpenAPI api() {
        return new io.swagger.v3.oas.models.OpenAPI().info(new Info().title("Payments API").version("v1"));
    }
}
