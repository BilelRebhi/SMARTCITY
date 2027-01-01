package tn.esprit.ecocityservice.ecocity.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.ecocityservice.ecocity.dto.ThresholdRequest;
import tn.esprit.ecocityservice.ecocity.entity.Threshold;
import tn.esprit.ecocityservice.ecocity.enums.AlertSeverity;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.ThresholdDirection;
import tn.esprit.ecocityservice.ecocity.mapper.ThresholdMapperImpl;
import tn.esprit.ecocityservice.ecocity.repository.PollutionAlertRepository;
import tn.esprit.ecocityservice.ecocity.repository.ThresholdRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ThresholdServiceImplTest {

    @Mock
    private ThresholdRepository thresholdRepository;

    @Mock
    private PollutionAlertRepository alertRepository;

    private ThresholdServiceImpl thresholdService;

    @BeforeEach
    void setUp() {
        thresholdService = new ThresholdServiceImpl(
                thresholdRepository,
                alertRepository,
                new ThresholdMapperImpl());
    }

    @Test
    void updatePersistsAndReturnsBelowDirection() {
        Threshold threshold = new Threshold();
        threshold.setId(7L);
        threshold.setIndicator(Indicator.CO2);
        threshold.setMaxValue(1000.0);
        threshold.setUnit("ppm");
        threshold.setSeverity(AlertSeverity.HIGH);
        threshold.setDirection(ThresholdDirection.ABOVE);
        threshold.setActive(true);

        ThresholdRequest request = new ThresholdRequest(
                Indicator.CO2,
                800.0,
                "ppm",
                AlertSeverity.LOW,
                ThresholdDirection.BELOW,
                true);
        when(thresholdRepository.findById(7L)).thenReturn(Optional.of(threshold));
        when(thresholdRepository.existsByIndicatorAndActiveTrueAndIdNot(Indicator.CO2, 7L)).thenReturn(false);
        when(thresholdRepository.save(threshold)).thenReturn(threshold);

        var response = thresholdService.update(7L, request);

        assertEquals(ThresholdDirection.BELOW, threshold.getDirection());
        assertEquals(ThresholdDirection.BELOW, response.direction());
        verify(thresholdRepository).save(threshold);
    }
}
