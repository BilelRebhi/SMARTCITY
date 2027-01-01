package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.dto.ReadingRequest;
import tn.esprit.ecocityservice.ecocity.dto.ReadingResponse;
import tn.esprit.ecocityservice.ecocity.dto.AlertRequest;
import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.MonitoringStation;
import tn.esprit.ecocityservice.ecocity.entity.Threshold;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.MeasurementQuality;
import tn.esprit.ecocityservice.ecocity.exception.BusinessRuleException;
import tn.esprit.ecocityservice.ecocity.exception.InvalidRequestException;
import tn.esprit.ecocityservice.ecocity.exception.ResourceNotFoundException;
import tn.esprit.ecocityservice.ecocity.mapper.ReadingMapper;
import tn.esprit.ecocityservice.ecocity.mapper.MapperHelper;
import tn.esprit.ecocityservice.ecocity.repository.MeasurementRepository;
import tn.esprit.ecocityservice.ecocity.repository.MonitoringStationRepository;
import tn.esprit.ecocityservice.ecocity.repository.PollutionAlertRepository;
import tn.esprit.ecocityservice.ecocity.repository.ThresholdRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional
public class ReadingServiceImpl implements ReadingService {

    private final MeasurementRepository measurementRepository;
    private final MonitoringStationRepository stationRepository;
    private final PollutionAlertRepository alertRepository;
    private final ThresholdRepository thresholdRepository;
    private final PollutionAlertService alertService;
    private final ReadingMapper readingMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ReadingResponse> findAll(Long stationId, Indicator indicator, LocalDateTime from, LocalDateTime to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidRequestException("'from' must be before 'to'");
        }
        // The filters run in the database, not in memory: the table grows with every simulated reading.
        List<Specification<Measurement>> filters = new ArrayList<>();
        if (stationId != null) {
            filters.add((root, query, cb) -> cb.equal(root.get("station").get("id"), stationId));
        }
        if (indicator != null) {
            filters.add((root, query, cb) -> cb.equal(root.get("indicator"), indicator));
        }
        if (from != null) {
            filters.add((root, query, cb) -> cb.greaterThanOrEqualTo(root.<LocalDateTime>get("recordedAt"), from));
        }
        if (to != null) {
            filters.add((root, query, cb) -> cb.lessThanOrEqualTo(root.<LocalDateTime>get("recordedAt"), to));
        }
        return measurementRepository.findAll(Specification.allOf(filters), Sort.by(Sort.Direction.DESC, "recordedAt"))
                .stream()
                .map(readingMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReadingResponse> findLatest() {
        // Two readings of the same station and indicator can share a timestamp: keep the last one recorded.
        Map<String, Measurement> latest = new LinkedHashMap<>();
        for (Measurement measurement : measurementRepository.findLatestPerStationAndIndicator()) {
            latest.merge(measurement.getStation().getId() + "-" + measurement.getIndicator(), measurement,
                    (kept, other) -> other.getId() > kept.getId() ? other : kept);
        }
        return latest.values().stream()
                .sorted(Comparator.comparing(Measurement::getRecordedAt).reversed())
                .map(readingMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ReadingResponse findById(Long id) {
        return readingMapper.toResponse(getMeasurement(id));
    }

    @Override
    public ReadingResponse create(ReadingRequest request) {
        Measurement measurement = new Measurement();
        apply(measurement, request);
        Measurement saved = measurementRepository.save(measurement);

        thresholdRepository.findByIndicatorAndActiveTrue(saved.getIndicator())
                .filter(threshold -> threshold.isBreached(saved.getValue()))
                .filter(threshold -> !alertRepository.existsByMeasurementStationIdAndIndicatorAndStatus(
                        saved.getStation().getId(), saved.getIndicator(), AlertStatus.OPEN))
                .ifPresent(threshold -> alertService.create(new AlertRequest(saved.getId(), threshold.getId())));

        return readingMapper.toResponse(saved);
    }

    @Override
    public ReadingResponse update(Long id, ReadingRequest request) {
        Measurement measurement = getMeasurement(id);
        apply(measurement, request);
        return readingMapper.toResponse(measurement);
    }

    @Override
    public void delete(Long id) {
        Measurement measurement = getMeasurement(id);
        if (alertRepository.existsByMeasurementId(id)) {
            throw new BusinessRuleException("Reading " + id + " triggered a pollution alert; delete the alert first");
        }
        measurementRepository.delete(measurement);
    }

    private void apply(Measurement measurement, ReadingRequest request) {
        MonitoringStation station = stationRepository.findById(request.stationId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Monitoring station " + request.stationId() + " not found"));
        measurement.setStation(station);
        measurement.setIndicator(request.indicator());
        measurement.setValue(request.value());
        measurement.setUnit(MapperHelper.resolveUnit(request.indicator(), request.unit()));
        measurement.setRecordedAt(request.recordedAt() != null ? request.recordedAt() : LocalDateTime.now());
        measurement.setQuality(request.quality() != null ? request.quality() : MeasurementQuality.VALID);
    }

    private Measurement getMeasurement(Long id) {
        return measurementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reading " + id + " not found"));
    }
}
