package com.campusverse.smartmobility.service;

import com.campusverse.smartmobility.dto.RoadSegmentRequest;
import com.campusverse.smartmobility.dto.RoadSegmentResponse;
import com.campusverse.smartmobility.entity.RoadSegment;
import com.campusverse.smartmobility.enums.RoadStatus;
import com.campusverse.smartmobility.repository.RoadSegmentRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class RoadSegmentService {

    private final RoadSegmentRepository repository;

    public RoadSegmentResponse create(RoadSegmentRequest request) {
        RoadSegment segment = RoadSegment.builder()
                .name(request.getName())
                .status(request.getStatus())
                .build();
        return toResponse(repository.save(segment));
    }

    @Transactional(readOnly = true)
    public List<RoadSegmentResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RoadSegmentResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<RoadSegmentResponse> findByStatus(RoadStatus status) {
        return repository.findByStatus(status).stream().map(this::toResponse).toList();
    }

    public RoadSegmentResponse update(Long id, RoadSegmentRequest request) {
        RoadSegment segment = getOrThrow(id);
        segment.setName(request.getName());
        segment.setStatus(request.getStatus());
        return toResponse(repository.save(segment));
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("RoadSegment not found with id: " + id);
        }
        repository.deleteById(id);
    }

    private RoadSegment getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("RoadSegment not found with id: " + id));
    }

    private RoadSegmentResponse toResponse(RoadSegment segment) {
        return RoadSegmentResponse.builder()
                .id(segment.getId())
                .name(segment.getName())
                .status(segment.getStatus())
                .build();
    }
}
