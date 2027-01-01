package tn.esprit.ecocityservice.ecocity.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.ecocityservice.ecocity.config.SecurityConfig;
import tn.esprit.ecocityservice.ecocity.dto.ZoneComparisonResponse;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.exception.ExternalServiceException;
import tn.esprit.ecocityservice.ecocity.exception.GlobalExceptionHandler;
import tn.esprit.ecocityservice.ecocity.exception.ResourceNotFoundException;
import tn.esprit.ecocityservice.ecocity.service.ZoneService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ZoneController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, ZoneControllerTest.JwtDecoderTestConfiguration.class})
class ZoneControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ZoneService zoneService;

    @Test
    void unknownZoneReturnsProblemDetails() throws Exception {
        when(zoneService.findById(5L)).thenThrow(new ResourceNotFoundException("Zone 5 not found"));

        mockMvc.perform(get("/api/zones/5").with(jwtWithRoles("CITIZEN")))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Zone 5 not found"))
                .andExpect(jsonPath("$.instance").value("/api/zones/5"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void invalidBodyListsEachInvalidField() throws Exception {
        mockMvc.perform(post("/api/zones").with(jwtWithRoles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.name").value("name is required"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void missingCitizenHeaderIsABadRequestNotAServerError() throws Exception {
        mockMvc.perform(get("/api/zones/my-zone/conditions").with(jwtWithRoles("CITIZEN")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void citizenServiceOutageReturnsServiceUnavailable() throws Exception {
        when(zoneService.getMyZoneConditions(7L))
                .thenThrow(new ExternalServiceException("Citizen service (MS1) is unavailable, try again later"));

        mockMvc.perform(get("/api/zones/my-zone/conditions").header("X-Citizen-Id", "7")
                        .with(jwtWithRoles("CITIZEN")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("Citizen service (MS1) is unavailable, try again later"));
    }

    @Test
    void wrongMethodAndUnknownPathKeepTheirHttpStatus() throws Exception {
        mockMvc.perform(patch("/api/zones").with(jwtWithRoles("ADMIN")))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get("/api/zones/1/unknown").with(jwtWithRoles("ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void compareIsRoutedToTheComparisonAndNotToFindById() throws Exception {
        LocalDate from = LocalDate.of(2026, 12, 26);
        LocalDate to = LocalDate.of(2027, 1, 1);
        when(zoneService.compare(List.of(1L, 2L), Indicator.PM10, from, to)).thenReturn(
                new ZoneComparisonResponse(Indicator.PM10, "µg/m³", from, to, List.of(
                        new ZoneComparisonResponse.ZoneStatistics(1L, "Centre", 38.4, 57.5, 41.2, 120, 1),
                        new ZoneComparisonResponse.ZoneStatistics(2L, "Lac 2", null, null, null, 0, 0))));

        mockMvc.perform(get("/api/zones/compare")
                        .param("zoneIds", "1,2").param("indicator", "PM10")
                        .param("from", "2026-12-26").param("to", "2027-01-01")
                        .with(jwtWithRoles("CITIZEN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zones[0].zoneName").value("Centre"))
                .andExpect(jsonPath("$.zones[0].average").value(38.4))
                .andExpect(jsonPath("$.zones[1].readingCount").value(0));

        verify(zoneService).compare(List.of(1L, 2L), Indicator.PM10, from, to);
    }

    @Test
    void compareWithoutZonesIsABadRequest() throws Exception {
        mockMvc.perform(get("/api/zones/compare").param("indicator", "PM10").with(jwtWithRoles("CITIZEN")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    private SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor jwtWithRoles(String... roles) {
        List<GrantedAuthority> authorities = java.util.Arrays.stream(roles)
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(jwt -> jwt.claim("realm_access", Map.of("roles", List.of(roles))))
                .authorities(authorities);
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
