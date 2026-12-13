package com.catalog.read.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI readServiceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Catalog Read & Export Service API")
                        .version("1.0.0")
                        .description("CQRS read model fed by broker events, with product listing, filtering and "
                                + "Excel export. Requires a JWT (obtain it from POST /api/auth/login on the write-service)."))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
