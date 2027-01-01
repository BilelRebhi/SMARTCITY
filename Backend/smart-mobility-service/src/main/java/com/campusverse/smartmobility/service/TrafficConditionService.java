package com.campusverse.smartmobility.service;

import com.campusverse.smartmobility.dto.TrafficConditionRequest;
import com.campusverse.smartmobility.dto.TrafficConditionResponse;
import com.campusverse.smartmobility.entity.RoadSegment;
import com.campusverse.smartmobility.entity.TrafficCondition;
import com.campusverse.smartmobility.repository.RoadSegmentRepository;
import com.campusverse.smartmobility.repository.TrafficConditionRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class TrafficConditionService {

    private final TrafficConditionRepository repository;
    private final RoadSegmentRepository roadSegmentRepository;

    public TrafficConditionResponse create(TrafficConditionRequest request) {
        RoadSegment segment = roadSegmentRepository.findById(request.getRoadSegmentId())
                .orElseThrow(() -> new EntityNotFoundException("RoadSegment not found with id: " + request.getRoadSegmentId()));

        TrafficCondition condition = TrafficCondition.builder()
                .congestionLevel(request.getCongestionLevel())
                .roadSegment(segment)
                .build();
        return toResponse(repository.save(condition));
    }

    @Transactional(readOnly = true)
    public List<TrafficConditionResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TrafficConditionResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<TrafficConditionResponse> findByRoadSegment(Long roadSegmentId) {
        return repository.findByRoadSegmentId(roadSegmentId).stream().map(this::toResponse).toList();
    }

    public TrafficConditionResponse update(Long id, TrafficConditionRequest request) {
        TrafficCondition condition = getOrThrow(id);
        RoadSegment segment = roadSegmentRepository.findById(request.getRoadSegmentId())
                .orElseThrow(() -> new EntityNotFoundException("RoadSegment not found with id: " + request.getRoadSegmentId()));
        condition.setCongestionLevel(request.getCongestionLevel());
        condition.setRoadSegment(segment);
        return toResponse(repository.save(condition));
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("TrafficCondition not found with id: " + id);
        }
        repository.deleteById(id);
    }

    private TrafficCondition getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("TrafficCondition not found with id: " + id));
    }

    private TrafficConditionResponse toResponse(TrafficCondition condition) {
        return TrafficConditionResponse.builder()
                .id(condition.getId())
                .congestionLevel(condition.getCongestionLevel())
                .updatedAt(condition.getUpdatedAt())
                .roadSegmentId(condition.getRoadSegment().getId())
                .roadSegmentName(condition.getRoadSegment().getName())
                .build();
    }
}
