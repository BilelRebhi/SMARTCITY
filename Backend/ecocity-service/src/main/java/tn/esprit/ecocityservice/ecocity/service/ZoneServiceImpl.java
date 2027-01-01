package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.client.CitizenClient;
import tn.esprit.ecocityservice.ecocity.client.dto.CitizenDTO;
import tn.esprit.ecocityservice.ecocity.dto.ZoneComparisonResponse;
import tn.esprit.ecocityservice.ecocity.dto.ZoneConditionsResponse;
import tn.esprit.ecocityservice.ecocity.dto.ZoneRequest;
import tn.esprit.ecocityservice.ecocity.dto.ZoneResponse;
import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.Zone;
import tn.esprit.ecocityservice.ecocity.enums.AlertStatus;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import tn.esprit.ecocityservice.ecocity.enums.MeasurementQuality;
import tn.esprit.ecocityservice.ecocity.exception.BusinessRuleException;
import tn.esprit.ecocityservice.ecocity.exception.ExternalServiceException;
import tn.esprit.ecocityservice.ecocity.exception.InvalidRequestException;
import tn.esprit.ecocityservice.ecocity.exception.ResourceNotFoundException;
import tn.esprit.ecocityservice.ecocity.mapper.ZoneMapper;
import tn.esprit.ecocityservice.ecocity.mapper.ReadingMapper;
import tn.esprit.ecocityservice.ecocity.repository.EnvReportRepository;
import tn.esprit.ecocityservice.ecocity.repository.MeasurementRepository;
import tn.esprit.ecocityservice.ecocity.repository.MonitoringStationRepository;
import tn.esprit.ecocityservice.ecocity.repository.PollutionAlertRepository;
import tn.esprit.ecocityservice.ecocity.repository.ZoneRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class ZoneServiceImpl implements ZoneService {

    /** Period used by the zone comparison when no dates are given: today and the 6 days before. */
    private static final int COMPARISON_DEFAULT_DAYS = 7;

    private final ZoneRepository zoneRepository;
    private final MonitoringStationRepository stationRepository;
    private final EnvReportRepository reportRepository;
    private final MeasurementRepository measurementRepository;
    private final PollutionAlertRepository alertRepository;
    private final CitizenClient citizenClient;
    private final ZoneMapper zoneMapper;
    private final ReadingMapper readingMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ZoneResponse> findAll() {
        return zoneRepository.findAll(Sort.by("name")).stream()
                .map(zoneMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ZoneResponse findById(Long id) {
        return zoneMapper.toResponse(getZone(id));
    }

    @Override
    public ZoneResponse create(ZoneRequest request) {
        if (zoneRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new BusinessRuleException("A zone named '" + request.name() + "' already exists");
        }
        Zone zone = new Zone();
        zoneMapper.updateEntity(request, zone);
        return zoneMapper.toResponse(zoneRepository.save(zone));
    }

    @Override
    public ZoneResponse update(Long id, ZoneRequest request) {
        Zone zone = getZone(id);
        if (zoneRepository.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new BusinessRuleException("A zone named '" + request.name() + "' already exists");
        }
        zoneMapper.updateEntity(request, zone);
        return zoneMapper.toResponse(zone);
    }

    @Override
    public void delete(Long id) {
        Zone zone = getZone(id);
        if (stationRepository.existsByZoneId(id)) {
            throw new BusinessRuleException("Zone " + id + " still has monitoring stations; delete or move them first");
        }
        if (reportRepository.existsByZoneId(id)) {
            throw new BusinessRuleException("Zone " + id + " still has environmental reports; delete them first");
        }
        zoneRepository.delete(zone);
    }

    @Override
    @Transactional(readOnly = true)
    public ZoneConditionsResponse getMyZoneConditions(Long citizenId) {
        CitizenDTO citizen;
        try {
            citizen = citizenClient.getCitizen(citizenId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Citizen " + citizenId + " not found in MS1");
        } catch (FeignException e) {
            throw new ExternalServiceException("Citizen service (MS1) is unavailable, try again later");
        }
        if (citizen == null || citizen.neighborhood() == null) {
            throw new ResourceNotFoundException("Citizen " + citizenId + " has no neighborhood");
        }
        Zone zone = zoneRepository.findByNameIgnoreCase(citizen.neighborhood().trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No zone matches the neighborhood '" + citizen.neighborhood() + "'"));

        // latest reading of each indicator among the zone's stations
        Collection<Measurement> latest = measurementRepository.findByStationZoneId(zone.getId()).stream()
                .collect(Collectors.toMap(Measurement::getIndicator, m -> m,
                        (a, b) -> a.getRecordedAt().isAfter(b.getRecordedAt()) ? a : b))
                .values();
        long openAlerts = alertRepository.countByStatusAndMeasurementStationZoneId(AlertStatus.OPEN, zone.getId());

        return new ZoneConditionsResponse(zone.getId(), zone.getName(),
                latest.stream().map(readingMapper::toResponse).toList(), openAlerts);
    }

    @Override
    @Transactional(readOnly = true)
    public ZoneComparisonResponse compare(List<Long> zoneIds, Indicator indicator, LocalDate from, LocalDate to) {
        List<Long> ids = zoneIds == null ? List.of() : zoneIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.size() < 2) {
            throw new InvalidRequestException("Select at least two different zones to compare");
        }
        if (indicator == null) {
            throw new InvalidRequestException("indicator is required");
        }
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(COMPARISON_DEFAULT_DAYS - 1);
        if (start.isAfter(end)) {
            throw new InvalidRequestException("'from' must be on or before 'to'");
        }

        List<ZoneComparisonResponse.ZoneStatistics> statistics = ids.stream()
                .map(this::getZone)
                .map(zone -> zoneStatistics(zone, indicator, start, end))
                .toList();
        return new ZoneComparisonResponse(indicator, indicator.getUnit(), start, end, statistics);
    }

    private ZoneComparisonResponse.ZoneStatistics zoneStatistics(Zone zone, Indicator indicator,
                                                                 LocalDate start, LocalDate end) {
        List<Measurement> readings = measurementRepository
                .findByStationZoneIdAndIndicatorAndQualityAndRecordedAtBetween(
                        zone.getId(), indicator, MeasurementQuality.VALID,
                        start.atStartOfDay(), end.atTime(LocalTime.MAX));
        long openAlerts = alertRepository.countByStatusAndIndicatorAndMeasurementStationZoneId(
                AlertStatus.OPEN, indicator, zone.getId());
        if (readings.isEmpty()) {
            return new ZoneComparisonResponse.ZoneStatistics(
                    zone.getId(), zone.getName(), null, null, null, 0, openAlerts);
        }
        var summary = readings.stream().mapToDouble(Measurement::getValue).summaryStatistics();
        Double latest = readings.stream()
                .max(Comparator.comparing(Measurement::getRecordedAt))
                .map(Measurement::getValue)
                .orElse(null);
        return new ZoneComparisonResponse.ZoneStatistics(zone.getId(), zone.getName(),
                roundToOneDecimal(summary.getAverage()), summary.getMax(), latest, summary.getCount(), openAlerts);
    }

    private static double roundToOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private Zone getZone(Long id) {
        return zoneRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Zone " + id + " not found"));
    }
}
