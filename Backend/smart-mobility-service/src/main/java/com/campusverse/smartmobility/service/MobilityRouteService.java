package com.campusverse.smartmobility.service;

import com.campusverse.smartmobility.dto.MobilityRouteRequest;
import com.campusverse.smartmobility.dto.MobilityRouteResponse;
import com.campusverse.smartmobility.dto.RoadSegmentResponse;
import com.campusverse.smartmobility.entity.AccessiblePlace;
import com.campusverse.smartmobility.entity.MobilityRoute;
import com.campusverse.smartmobility.entity.RoadSegment;
import com.campusverse.smartmobility.repository.AccessiblePlaceRepository;
import com.campusverse.smartmobility.repository.MobilityRouteRepository;
import com.campusverse.smartmobility.repository.RoadSegmentRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class MobilityRouteService {

    private final MobilityRouteRepository repository;
    private final RoadSegmentRepository roadSegmentRepository;
    private final AccessiblePlaceRepository accessiblePlaceRepository;

    public MobilityRouteResponse create(MobilityRouteRequest request) {
        MobilityRoute route = buildRoute(new MobilityRoute(), request);
        return toResponse(repository.save(route));
    }

    @Transactional(readOnly = true)
    public List<MobilityRouteResponse> findAll() {
        return repository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public MobilityRouteResponse findById(Long id) {
        return toResponse(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<MobilityRouteResponse> findByOriginAndDestination(String origin, String destination) {
        return repository.findByOriginAndDestination(origin, destination).stream().map(this::toResponse).toList();
    }

    public MobilityRouteResponse update(Long id, MobilityRouteRequest request) {
        MobilityRoute route = getOrThrow(id);
        buildRoute(route, request);
        return toResponse(repository.save(route));
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("MobilityRoute not found with id: " + id);
        }
        repository.deleteById(id);
    }

    private MobilityRoute buildRoute(MobilityRoute route, MobilityRouteRequest request) {
        route.setOrigin(request.getOrigin());
        route.setDestination(request.getDestination());
        route.setDistanceKm(request.getDistanceKm());

        if (request.getRoadSegmentIds() != null && !request.getRoadSegmentIds().isEmpty()) {
            List<RoadSegment> segments = roadSegmentRepository.findAllById(request.getRoadSegmentIds());
            route.setRoadSegments(segments);
        } else {
            route.setRoadSegments(Collections.emptyList());
        }

        if (request.getDestinationPlaceId() != null) {
            AccessiblePlace place = accessiblePlaceRepository.findById(request.getDestinationPlaceId())
                    .orElseThrow(() -> new EntityNotFoundException("AccessiblePlace not found with id: " + request.getDestinationPlaceId()));
            route.setDestinationPlace(place);
        } else {
            route.setDestinationPlace(null);
        }

        return route;
    }

    private MobilityRoute getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("MobilityRoute not found with id: " + id));
    }

    private RoadSegmentResponse toSegmentResponse(RoadSegment segment) {
        return RoadSegmentResponse.builder()
                .id(segment.getId())
                .name(segment.getName())
                .status(segment.getStatus())
                .build();
    }

    private MobilityRouteResponse toResponse(MobilityRoute route) {
        return MobilityRouteResponse.builder()
                .id(route.getId())
                .origin(route.getOrigin())
                .destination(route.getDestination())
                .distanceKm(route.getDistanceKm())
                .roadSegments(route.getRoadSegments().stream().map(this::toSegmentResponse).toList())
                .destinationPlaceId(route.getDestinationPlace() != null ? route.getDestinationPlace().getId() : null)
                .destinationAccessibilityType(route.getDestinationPlace() == null ? null :
                        route.getDestinationPlace().getAccessibilityType())
                .destinationPlaceName(route.getDestinationPlace() != null ? route.getDestinationPlace().getName() : null)
                .build();
    }
}
