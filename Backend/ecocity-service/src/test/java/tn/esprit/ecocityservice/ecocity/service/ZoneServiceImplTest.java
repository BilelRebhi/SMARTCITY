package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.client.CitizenClient;
import tn.esprit.ecocityservice.ecocity.exception.ExternalServiceException;
import tn.esprit.ecocityservice.ecocity.repository.EnvReportRepository;
import tn.esprit.ecocityservice.ecocity.repository.MeasurementRepository;
import tn.esprit.ecocityservice.ecocity.repository.MonitoringStationRepository;
import tn.esprit.ecocityservice.ecocity.repository.PollutionAlertRepository;
import tn.esprit.ecocityservice.ecocity.repository.ZoneRepository;
import tn.esprit.ecocityservice.ecocity.mapper.ReadingMapper;
import tn.esprit.ecocityservice.ecocity.mapper.ZoneMapper;
import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ZoneServiceImplTest {

    @Mock
    private ZoneRepository zoneRepository;

    @Mock
    private MonitoringStationRepository stationRepository;

    @Mock
    private EnvReportRepository reportRepository;

    @Mock
    private MeasurementRepository measurementRepository;

    @Mock
    private PollutionAlertRepository alertRepository;

    @Mock
    private CitizenClient citizenClient;

    @Mock
    private ZoneMapper zoneMapper;

    @Mock
    private ReadingMapper readingMapper;

    @InjectMocks
    private ZoneServiceImpl zoneService;

    @Test
    void zoneConditionsReturnServiceUnavailableWhenCitizenServiceFails() {
        when(citizenClient.getCitizen(17L)).thenThrow(mock(FeignException.class));

        assertThrows(ExternalServiceException.class, () -> zoneService.getMyZoneConditions(17L));
    }
}
