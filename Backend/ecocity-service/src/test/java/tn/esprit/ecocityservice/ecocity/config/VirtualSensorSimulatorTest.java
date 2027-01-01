package tn.esprit.ecocityservice.ecocity.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.ecocityservice.ecocity.dto.ReadingRequest;
import tn.esprit.ecocityservice.ecocity.entity.MonitoringStation;
import tn.esprit.ecocityservice.ecocity.entity.Threshold;
import tn.esprit.ecocityservice.ecocity.enums.AlertSeverity;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.StationStatus;
import tn.esprit.ecocityservice.ecocity.enums.ThresholdDirection;
import tn.esprit.ecocityservice.ecocity.repository.MonitoringStationRepository;
import tn.esprit.ecocityservice.ecocity.repository.ThresholdRepository;
import tn.esprit.ecocityservice.ecocity.service.ReadingService;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VirtualSensorSimulatorTest {

    @Mock
    private MonitoringStationRepository stationRepository;

    @Mock
    private ThresholdRepository thresholdRepository;

    @Mock
    private ReadingService readingService;

    @InjectMocks
    private VirtualSensorSimulator simulator;

    private MonitoringStation station;
    private Threshold threshold;

    @BeforeEach
    void setUp() {
        station = new MonitoringStation();
        station.setId(7L);
        station.setStatus(StationStatus.ACTIVE);
        station.setSamplingIntervalSec(10);

        threshold = new Threshold();
        threshold.setId(2L);
        threshold.setIndicator(Indicator.PM10);
        threshold.setMaxValue(50.0);
        threshold.setUnit(Indicator.PM10.getUnit());
        threshold.setSeverity(AlertSeverity.HIGH);
        threshold.setActive(true);

        when(stationRepository.findAll()).thenReturn(List.of(station));
        when(thresholdRepository.findByActiveOrderById(true)).thenReturn(List.of(threshold));
    }

    @Test
    void generatesGoodNearLimitAndAlertReadingsAtStationSamplingInterval() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 25, 12, 0);

        simulator.generateDueReadings(start);
        simulator.generateDueReadings(start.plusSeconds(9));
        simulator.generateDueReadings(start.plusSeconds(10));
        simulator.generateDueReadings(start.plusSeconds(20));

        ArgumentCaptor<ReadingRequest> captor = ArgumentCaptor.forClass(ReadingRequest.class);
        verify(readingService, org.mockito.Mockito.times(3)).create(captor.capture());
        assertEquals(List.of(27.5, 45.0, 57.5),
                captor.getAllValues().stream().map(ReadingRequest::value).toList());
        assertEquals(List.of(start, start.plusSeconds(10), start.plusSeconds(20)),
                captor.getAllValues().stream().map(ReadingRequest::recordedAt).toList());
    }

    @Test
    void doesNotGenerateReadingsForInactiveStations() {
        station.setStatus(StationStatus.INACTIVE);

        simulator.generateDueReadings(LocalDateTime.now());

        verify(readingService, never()).create(org.mockito.ArgumentMatchers.any(ReadingRequest.class));
    }

    @Test
    void generatesReadingsAroundLowerBoundAndEventuallyTriggersAlert() {
        threshold.setDirection(ThresholdDirection.BELOW);
        LocalDateTime start = LocalDateTime.of(2026, 12, 25, 12, 0);

        simulator.generateDueReadings(start);
        simulator.generateDueReadings(start.plusSeconds(10));
        simulator.generateDueReadings(start.plusSeconds(20));

        ArgumentCaptor<ReadingRequest> captor = ArgumentCaptor.forClass(ReadingRequest.class);
        verify(readingService, org.mockito.Mockito.times(3)).create(captor.capture());
        assertEquals(List.of(72.5, 55.0, 42.5),
                captor.getAllValues().stream().map(ReadingRequest::value).toList());
    }
}
