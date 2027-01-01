package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.client.CitizenClient;
import tn.esprit.ecocityservice.ecocity.dto.ZoneComparisonResponse;
import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.Zone;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.MeasurementQuality;
import tn.esprit.ecocityservice.ecocity.exception.ExternalServiceException;
import tn.esprit.ecocityservice.ecocity.exception.InvalidRequestException;
import tn.esprit.ecocityservice.ecocity.exception.ResourceNotFoundException;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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

    @Test
    void compareReturnsStatisticsOfEachZoneInTheRequestedOrder() {
        LocalDate from = LocalDate.of(2026, 12, 26);
        LocalDate to = LocalDate.of(2027, 1, 1);
        when(zoneRepository.findById(2L)).thenReturn(Optional.of(zone(2L, "Lac 2")));
        when(zoneRepository.findById(1L)).thenReturn(Optional.of(zone(1L, "Centre")));
        when(measurementRepository.findByStationZoneIdAndIndicatorAndQualityAndRecordedAtBetween(
                2L, Indicator.PM10, MeasurementQuality.VALID, from.atStartOfDay(), to.atTime(LocalTime.MAX)))
                .thenReturn(List.of(
                        reading(30.0, LocalDateTime.of(2026, 12, 30, 10, 0)),
                        reading(57.5, LocalDateTime.of(2026, 12, 31, 10, 0)),
                        reading(41.2, LocalDateTime.of(2027, 1, 1, 9, 0))));
        when(measurementRepository.findByStationZoneIdAndIndicatorAndQualityAndRecordedAtBetween(
                1L, Indicator.PM10, MeasurementQuality.VALID, from.atStartOfDay(), to.atTime(LocalTime.MAX)))
                .thenReturn(List.of());
        when(alertRepository.countByStatusAndIndicatorAndMeasurementStationZoneId(AlertStatus.OPEN, Indicator.PM10, 2L))
                .thenReturn(1L);

        ZoneComparisonResponse comparison = zoneService.compare(List.of(2L, 1L), Indicator.PM10, from, to);

        assertEquals("µg/m³", comparison.unit());
        assertEquals(from, comparison.from());
        assertEquals(to, comparison.to());
        assertEquals(2, comparison.zones().size());

        ZoneComparisonResponse.ZoneStatistics lac = comparison.zones().get(0);
        assertEquals("Lac 2", lac.zoneName());
        assertEquals(42.9, lac.average());
        assertEquals(57.5, lac.max());
        assertEquals(41.2, lac.latest());
        assertEquals(3, lac.readingCount());
        assertEquals(1, lac.openAlerts());

        ZoneComparisonResponse.ZoneStatistics centre = comparison.zones().get(1);
        assertEquals("Centre", centre.zoneName());
        assertNull(centre.average());
        assertNull(centre.latest());
        assertEquals(0, centre.readingCount());
    }

    @Test
    void compareUsesTheLastSevenDaysWhenNoPeriodIsGiven() {
        when(zoneRepository.findById(any())).thenAnswer(call -> Optional.of(zone(call.getArgument(0), "Zone")));

        ZoneComparisonResponse comparison = zoneService.compare(List.of(1L, 2L), Indicator.NOISE_DB, null, null);

        assertEquals(LocalDate.now(), comparison.to());
        assertEquals(LocalDate.now().minusDays(6), comparison.from());
        verify(measurementRepository).findByStationZoneIdAndIndicatorAndQualityAndRecordedAtBetween(
                1L, Indicator.NOISE_DB, MeasurementQuality.VALID,
                LocalDate.now().minusDays(6).atStartOfDay(), LocalDate.now().atTime(LocalTime.MAX));
    }

    @Test
    void compareNeedsAtLeastTwoDifferentZones() {
        assertThrows(InvalidRequestException.class,
                () -> zoneService.compare(List.of(1L, 1L), Indicator.PM10, null, null));
        verifyNoInteractions(zoneRepository, measurementRepository);
    }

    @Test
    void compareRejectsAPeriodThatEndsBeforeItStarts() {
        assertThrows(InvalidRequestException.class, () -> zoneService.compare(List.of(1L, 2L), Indicator.PM10,
                LocalDate.of(2027, 1, 2), LocalDate.of(2027, 1, 1)));
    }

    @Test
    void compareReportsAnUnknownZone() {
        when(zoneRepository.findById(1L)).thenReturn(Optional.of(zone(1L, "Centre")));
        when(zoneRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> zoneService.compare(List.of(1L, 99L), Indicator.PM10, null, null));
    }

    private static Zone zone(Long id, String name) {
        Zone zone = new Zone();
        zone.setId(id);
        zone.setName(name);
        return zone;
    }

    private static Measurement reading(double value, LocalDateTime recordedAt) {
        Measurement measurement = new Measurement();
        measurement.setIndicator(Indicator.PM10);
        measurement.setValue(value);
        measurement.setRecordedAt(recordedAt);
        measurement.setQuality(MeasurementQuality.VALID);
        return measurement;
    }
}
