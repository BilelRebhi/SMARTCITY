package tn.esprit.ecocityservice.ecocity.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MapSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;

/**
 * OpenAPI documentation of MS4, read through the API Gateway at /ecocity/v3/api-docs.
 * The Gateway publishes this service under /api/ecocity/** (for example /api/ecocity/zones -> /api/zones),
 * so the paths are written without /api and the first server is the Gateway prefix.
 */
@Configuration
public class OpenApiConfig {

    static final String SECURITY_SCHEME = "bearerAuth";
    static final String PROBLEM_SCHEMA = "ProblemDetail";
    private static final String PROBLEM_JSON = "application/problem+json";

    @Bean
    public OpenAPI ecocityOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("MS4 EcoCity & Environmental Monitoring API")
                        .version("v2.0")
                        .description("Zones, virtual monitoring stations, air-quality and noise readings, thresholds, "
                                + "pollution alerts and environmental reports. Every endpoint needs a Keycloak "
                                + "access token of the smart-city realm: click Authorize and paste it without the "
                                + "'Bearer ' prefix. Reads: CITIZEN, MUNICIPAL_AGENT, TECHNICIAN, ADMIN. "
                                + "Writes: MUNICIPAL_AGENT, ADMIN. Deletes: ADMIN. Errors use RFC 9457 Problem Details."))
                .servers(List.of(
                        new Server().url("/api/ecocity").description("Through the API Gateway (port 8087)"),
                        new Server().url("/api").description("Direct call to ecocity-service (port 8083)")))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Keycloak access token (realm smart-city)")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME));
    }

    /** Writes the paths relative to the servers and documents the error responses of every operation. */
    @Bean
    public OpenApiCustomizer gatewayPathsAndErrorResponses() {
        return openApi -> {
            // Added here and not in the OpenAPI bean: springdoc rebuilds the schema list from the DTOs.
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            openApi.getComponents().addSchemas(PROBLEM_SCHEMA, problemDetailSchema());
            if (openApi.getPaths() == null) {
                return;
            }
            Paths paths = new Paths();
            openApi.getPaths().forEach((path, item) -> {
                item.readOperations().forEach(OpenApiConfig::documentErrors);
                paths.addPathItem(path.startsWith("/api/") ? path.substring("/api".length()) : path, item);
            });
            openApi.setPaths(paths);
        };
    }

    private static void documentErrors(Operation operation) {
        ApiResponses responses = operation.getResponses() == null ? new ApiResponses() : operation.getResponses();
        // 401 and 403 come from Spring Security (the Gateway or this service) with an empty body.
        responses.putIfAbsent("401", new ApiResponse().description("Missing, expired or invalid bearer token"));
        responses.putIfAbsent("403", new ApiResponse().description("The token's role cannot call this endpoint"));
        responses.forEach((code, response) -> {
            boolean handledByExceptionHandler = (code.startsWith("4") || code.startsWith("5"))
                    && !code.equals("401") && !code.equals("403");
            if (handledByExceptionHandler) {
                response.setContent(new Content().addMediaType(PROBLEM_JSON,
                        new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + PROBLEM_SCHEMA))));
            }
        });
        ApiResponses sorted = new ApiResponses();
        responses.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> sorted.addApiResponse(entry.getKey(), entry.getValue()));
        operation.setResponses(sorted);
    }

    @SuppressWarnings("rawtypes")
    private static Schema problemDetailSchema() {
        return new ObjectSchema()
                .description("RFC 9457 Problem Details returned by every EcoCity error")
                .addProperty("type", new StringSchema().example("about:blank"))
                .addProperty("title", new StringSchema().example("Not Found"))
                .addProperty("status", new IntegerSchema().example(404))
                .addProperty("detail", new StringSchema().example("Zone 5 not found"))
                .addProperty("instance", new StringSchema().example("/api/zones/5"))
                .addProperty("timestamp", new StringSchema().format("date-time").example("2027-01-01T10:15:30"))
                .addProperty("fieldErrors", new MapSchema()
                        .additionalProperties(new StringSchema())
                        .description("Validation errors only: one message per invalid field")
                        .example(Map.of("name", "name is required")));
    }
}
