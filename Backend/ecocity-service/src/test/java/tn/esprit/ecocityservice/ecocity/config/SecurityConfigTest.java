package tn.esprit.ecocityservice.ecocity.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        SecurityConfigTest.TestController.class
})
@Import({SecurityConfig.class, SecurityConfigTest.TestController.class, SecurityConfigTest.JwtDecoderTestConfiguration.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void requiresAuthenticationForBusinessApi() throws Exception {
        mockMvc.perform(get("/api/security-test"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void allowsSwaggerDocumentationToLoadWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/swagger-ui/test"))
                .andExpect(status().isOk());
    }

    @Test
    void citizenAndTechnicianCanReadButCannotWrite() throws Exception {
        for (String role : new String[]{"CITIZEN", "TECHNICIAN"}) {
            mockMvc.perform(get("/api/security-test").with(jwtWithRoles(role)))
                    .andExpect(status().isOk());
            mockMvc.perform(post("/api/security-test").with(jwtWithRoles(role)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete("/api/security-test").with(jwtWithRoles(role)))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void municipalAgentCanWriteButOnlyAdminCanDelete() throws Exception {
        mockMvc.perform(post("/api/security-test").with(jwtWithRoles("MUNICIPAL_AGENT")))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/security-test").with(jwtWithRoles("MUNICIPAL_AGENT")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/security-test").with(jwtWithRoles("ADMIN")))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/security-test").with(jwtWithRoles("ADMIN")))
                .andExpect(status().isNoContent());
    }

    @Test
    void citizenCanReadOwnZoneConditionsButTechnicianCannot() throws Exception {
        mockMvc.perform(get("/api/zones/my-zone/conditions").with(jwtWithRoles("CITIZEN")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/zones/my-zone/conditions").with(jwtWithRoles("MUNICIPAL_AGENT")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/zones/my-zone/conditions").with(jwtWithRoles("TECHNICIAN")))
                .andExpect(status().isForbidden());
    }

    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor jwtWithRoles(String... roles) {
        List<GrantedAuthority> authorities = java.util.Arrays.stream(roles)
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(jwt -> jwt.claim("realm_access", Map.of("roles", List.of(roles))))
                .authorities(authorities);
    }

    @RestController
    public static class TestController {
        @GetMapping("/swagger-ui/test")
        String swaggerDocumentation() {
            return "swagger";
        }

        @GetMapping("/api/security-test")
        String read() {
            return "read";
        }

        @GetMapping("/api/zones/my-zone/conditions")
        String myZoneConditions() {
            return "conditions";
        }

        @PostMapping("/api/security-test")
        String write() {
            return "write";
        }

        @DeleteMapping("/api/security-test")
        ResponseEntity<Void> delete() {
            return ResponseEntity.noContent().build();
        }
    }

    @TestConfiguration
    static class JwtDecoderTestConfiguration {
        @Bean
        JwtDecoder jwtDecoder() {
            return token -> {
                throw new UnsupportedOperationException("JWT decoding is bypassed by test post-processors");
            };
        }
    }
}
