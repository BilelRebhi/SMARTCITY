package com.smartcity.urbanincident.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI urbanIncidentOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Smart City - Urban Incident API")
                        .description("Citizen reports an incident, the municipality agent validates it, "
                                + "the responsible admin organizes the intervention (work order + technician), "
                                + "the technician executes and updates progress, and the citizen verifies the resolution.")
                        .version("1.0.0"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Keycloak JWT (only required when app.security.enabled=true)")));
    }
}
