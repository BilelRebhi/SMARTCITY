package tn.esprit.ecocityservice.ecocity.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import tn.esprit.ecocityservice.ecocity.dto.ReadingRequest;
import tn.esprit.ecocityservice.ecocity.entity.MonitoringStation;
import tn.esprit.ecocityservice.ecocity.entity.Threshold;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.MeasurementQuality;
import tn.esprit.ecocityservice.ecocity.enums.StationStatus;
import tn.esprit.ecocityservice.ecocity.enums.ThresholdDirection;
import tn.esprit.ecocityservice.ecocity.repository.MonitoringStationRepository;
import tn.esprit.ecocityservice.ecocity.repository.ThresholdRepository;
import tn.esprit.ecocityservice.ecocity.service.ReadingService;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "ecocity.simulator.enabled", havingValue = "true")
@RequiredArgsConstructor
public class VirtualSensorSimulator {

    private static final double[] ABOVE_THRESHOLD_FACTORS = {0.55, 0.9, 1.15};
    private static final double[] BELOW_THRESHOLD_FACTORS = {1.45, 1.1, 0.85};

    private final MonitoringStationRepository stationRepository;
    private final ThresholdRepository thresholdRepository;
    private final ReadingService readingService;
    private final Map<SensorKey, LocalDateTime> lastReadings = new HashMap<>();
    private final Map<SensorKey, Integer> readingSequence = new HashMap<>();

    @Scheduled(fixedDelayString = "${ecocity.simulator.poll-interval-ms:1000}")
    public void generateDueReadings() {
        generateDueReadings(LocalDateTime.now());
    }

    void generateDueReadings(LocalDateTime now) {
        var stations = stationRepository.findAll().stream()
                .filter(station -> station.getStatus() == StationStatus.ACTIVE)
                .toList();
        var thresholds = thresholdRepository.findByActiveOrderById(true);
        Set<SensorKey> activeSensors = new HashSet<>();

        for (MonitoringStation station : stations) {
            for (Threshold threshold : thresholds) {
                SensorKey key = new SensorKey(station.getId(), threshold.getIndicator());
                activeSensors.add(key);

                int intervalSeconds = Math.max(1, station.getSamplingIntervalSec());
                LocalDateTime lastReading = lastReadings.get(key);
                if (lastReading != null && lastReading.plusSeconds(intervalSeconds).isAfter(now)) {
                    continue;
                }

                int sequence = readingSequence.getOrDefault(key, 0);
                ThresholdDirection direction = threshold.getDirection() == null
                        ? ThresholdDirection.ABOVE
                        : threshold.getDirection();
                double[] factors = direction == ThresholdDirection.BELOW
                        ? BELOW_THRESHOLD_FACTORS
                        : ABOVE_THRESHOLD_FACTORS;
                double value = Math.round(threshold.getMaxValue()
                        * factors[sequence] * 10.0) / 10.0;
                readingService.create(new ReadingRequest(
                        station.getId(),
                        threshold.getIndicator(),
                        value,
                        threshold.getUnit(),
                        now,
                        MeasurementQuality.VALID));
                lastReadings.put(key, now);
                readingSequence.put(key, (sequence + 1) % factors.length);
            }
        }

        lastReadings.keySet().retainAll(activeSensors);
        readingSequence.keySet().retainAll(activeSensors);
    }

    private record SensorKey(Long stationId, Indicator indicator) {
    }
}
