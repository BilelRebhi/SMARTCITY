package tn.esprit.ecocityservice.ecocity.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenApiConfigTest {

    private final OpenApiConfig config = new OpenApiConfig();

    @Test
    void firstServerIsTheGatewayPrefix() {
        OpenAPI openApi = config.ecocityOpenApi();

        assertEquals("/api/ecocity", openApi.getServers().get(0).getUrl());
        assertEquals("bearer", openApi.getComponents().getSecuritySchemes().get(OpenApiConfig.SECURITY_SCHEME).getScheme());
    }

    @Test
    void pathsAreRelativeToTheServersAndErrorsUseProblemDetails() {
        ApiResponses responses = new ApiResponses()
                .addApiResponse("404", new ApiResponse().description("Zone not found")
                        .content(jsonContent("#/components/schemas/ZoneResponse")))
                .addApiResponse("200", new ApiResponse().description("The zone")
                        .content(jsonContent("#/components/schemas/ZoneResponse")));
        OpenAPI openApi = new OpenAPI().paths(new Paths()
                .addPathItem("/api/zones/{id}", new PathItem().get(new Operation().responses(responses))));

        config.gatewayPathsAndErrorResponses().customise(openApi);

        assertNotNull(openApi.getComponents().getSchemas().get(OpenApiConfig.PROBLEM_SCHEMA));
        assertTrue(openApi.getPaths().containsKey("/zones/{id}"));
        ApiResponses documented = openApi.getPaths().get("/zones/{id}").getGet().getResponses();
        assertEquals(List.of("200", "401", "403", "404"), List.copyOf(documented.keySet()));
        assertEquals("#/components/schemas/ZoneResponse",
                documented.get("200").getContent().get("application/json").getSchema().get$ref());
        assertEquals("#/components/schemas/ProblemDetail",
                documented.get("404").getContent().get("application/problem+json").getSchema().get$ref());
        assertNull(documented.get("401").getContent());
        assertNull(documented.get("403").getContent());
    }

    private static Content jsonContent(String ref) {
        return new Content().addMediaType("application/json", new MediaType().schema(new Schema<>().$ref(ref)));
    }
}
