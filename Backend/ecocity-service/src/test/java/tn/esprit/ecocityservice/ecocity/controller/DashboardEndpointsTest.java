package tn.esprit.ecocityservice.ecocity.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.ecocityservice.ecocity.config.SecurityConfig;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;
import tn.esprit.ecocityservice.ecocity.exception.GlobalExceptionHandler;
import tn.esprit.ecocityservice.ecocity.service.PollutionAlertService;
import tn.esprit.ecocityservice.ecocity.service.ReadingService;

import java.util.List;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The two endpoints the dashboard polls every 5 seconds. */
@WebMvcTest(controllers = {ReadingController.class, PollutionAlertController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class, DashboardEndpointsTest.JwtDecoderTestConfiguration.class})
class DashboardEndpointsTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReadingService readingService;

    @MockitoBean
    private PollutionAlertService alertService;

    @Test
    void latestReadingsIsItsOwnRouteNotAReadingId() throws Exception {
        mockMvc.perform(get("/api/readings/latest").with(citizen()))
                .andExpect(status().isOk());

        verify(readingService).findLatest();
        verify(readingService, never()).findById(org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void alertsCanBeFilteredOnSeveralStatuses() throws Exception {
        mockMvc.perform(get("/api/pollution-alerts").param("status", "OPEN,ACKNOWLEDGED").with(citizen()))
                .andExpect(status().isOk());

        verify(alertService).findAll(List.of(AlertStatus.OPEN, AlertStatus.ACKNOWLEDGED), null);
    }

    @Test
    void unknownAlertStatusIsABadRequest() throws Exception {
        mockMvc.perform(get("/api/pollution-alerts").param("status", "CLOSED").with(citizen()))
                .andExpect(status().isBadRequest());
    }

    private static SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor citizen() {
        return SecurityMockMvcRequestPostProcessors.jwt().authorities(new SimpleGrantedAuthority("ROLE_CITIZEN"));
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
