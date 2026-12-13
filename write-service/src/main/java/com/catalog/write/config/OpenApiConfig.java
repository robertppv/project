package com.catalog.write.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI writeServiceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Catalog Write Service API")
                        .version("1.0.0")
                        .description("Single source of truth for the product catalog: CRUD, Excel import, "
                                + "image upload, internal MCP endpoints and draft approval.")
                        .license(new License().name("MIT")));
    }
}
