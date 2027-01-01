package tn.esprit.ecocityservice.ecocity.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import tn.esprit.ecocityservice.ecocity.dto.ReadingResponse;
import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.MonitoringStation;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.exception.InvalidRequestException;
import tn.esprit.ecocityservice.ecocity.mapper.ReadingMapper;
import tn.esprit.ecocityservice.ecocity.repository.MeasurementRepository;
import tn.esprit.ecocityservice.ecocity.repository.MonitoringStationRepository;
import tn.esprit.ecocityservice.ecocity.repository.PollutionAlertRepository;
import tn.esprit.ecocityservice.ecocity.repository.ThresholdRepository;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** The read side of readings: the dashboard's latest values and the filtered history. */
@ExtendWith(MockitoExtension.class)
class ReadingQueriesTest {

    @Mock
    private MeasurementRepository measurementRepository;

    @Mock
    private MonitoringStationRepository stationRepository;

    @Mock
    private PollutionAlertRepository alertRepository;

    @Mock
    private ThresholdRepository thresholdRepository;

    @Mock
    private PollutionAlertService alertService;

    @Mock
    private ReadingMapper readingMapper;

    @InjectMocks
    private ReadingServiceImpl readingService;

    @Test
    void latestKeepsOneReadingPerStationAndIndicatorNewestFirst() {
        MonitoringStation station = new MonitoringStation();
        station.setId(4L);
        LocalDateTime ten = LocalDateTime.of(2027, 1, 1, 10, 0);
        when(measurementRepository.findLatestPerStationAndIndicator()).thenReturn(List.of(
                reading(1L, station, Indicator.PM10, ten),
                reading(2L, station, Indicator.PM10, ten),          // same timestamp: the last recorded wins
                reading(3L, station, Indicator.NO2, ten.plusMinutes(5))));
        when(readingMapper.toResponse(any(Measurement.class))).thenAnswer(call -> {
            Measurement m = call.getArgument(0);
            return new ReadingResponse(m.getId(), 4L, "ST-4", m.getIndicator(), 1.0, "u", m.getRecordedAt(), null);
        });

        List<ReadingResponse> latest = readingService.findLatest();

        assertEquals(List.of(3L, 2L), latest.stream().map(ReadingResponse::id).toList());
    }

    @Test
    @SuppressWarnings("unchecked")
    void historyIsFilteredByTheDatabaseNewestFirst() {
        when(measurementRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());

        readingService.findAll(4L, Indicator.PM10, LocalDateTime.of(2027, 1, 1, 9, 0), null);

        verify(measurementRepository).findAll(any(Specification.class),
                eq(Sort.by(Sort.Direction.DESC, "recordedAt")));
    }

    @Test
    void historyRejectsAnInvertedPeriod() {
        assertThrows(InvalidRequestException.class, () -> readingService.findAll(4L, Indicator.PM10,
                LocalDateTime.of(2027, 1, 2, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0)));
        verifyNoInteractions(measurementRepository);
    }

    private static Measurement reading(Long id, MonitoringStation station, Indicator indicator, LocalDateTime at) {
        Measurement measurement = new Measurement();
        measurement.setId(id);
        measurement.setStation(station);
        measurement.setIndicator(indicator);
        measurement.setValue(1.0);
        measurement.setRecordedAt(at);
        return measurement;
    }
}
