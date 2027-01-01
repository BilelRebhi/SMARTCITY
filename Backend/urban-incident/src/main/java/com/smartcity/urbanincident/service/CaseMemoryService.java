package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.SimilarCaseResponse;
import com.smartcity.urbanincident.entity.Incident;
import com.smartcity.urbanincident.enums.IncidentCategory;
import com.smartcity.urbanincident.exception.ResourceNotFoundException;
import com.smartcity.urbanincident.repository.IncidentRepository;
import com.smartcity.urbanincident.repository.WorkOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * AI Case Memory: find already-resolved incidents similar to the current one
 * (same category, text overlap, proximity, recency) and summarise how they
 * were resolved, so the agent decides with the city's past experience.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CaseMemoryService {

    private final IncidentRepository incidentRepository;
    private final WorkOrderRepository workOrderRepository;

    public List<SimilarCaseResponse> findSimilar(Long incidentId) {
        Incident current = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + incidentId));

        Set<String> currentWords = tokenize(current.getTitle() + " " + current.getDescription());
        List<Incident> resolved = incidentRepository.findAll().stream()
                .filter(i -> !i.getId().equals(current.getId()))
                .filter(i -> List.of("RESOLVED", "VERIFIED", "CLOSED").contains(i.getStatus().name()))
                .toList();

        List<SimilarCaseResponse> results = new ArrayList<>();
        for (Incident past : resolved) {
            double score = 0;
            if (past.getCategory() == current.getCategory()) score += 45;
            Set<String> pastWords = tokenize(past.getTitle() + " " + past.getDescription());
            double jaccard = jaccard(currentWords, pastWords);
            score += jaccard * 35;
            double distance = (past.getLatitude() == null || current.getLatitude() == null)
                    ? 99999
                    : IncidentServiceImpl.distanceMeters(current.getLatitude(), current.getLongitude(), past.getLatitude(), past.getLongitude());
            if (distance <= 50) score += 10;
            else if (distance <= 500) score += 6;
            else if (distance <= 2500) score += 3;
            if (past.getCreatedAt() != null && current.getCreatedAt() != null) {
                long months = Math.abs(Duration.between(past.getCreatedAt(), current.getCreatedAt()).toDays()) / 30;
                if (months <= 6) score += 10;
                else if (months <= 18) score += 5;
            }
            int percent = (int) Math.round(Math.min(98, score));
            if (percent < 35) continue;

            long resolutionDays = estimateResolutionDays(past);
            String method = past.getWorkOrders() == null || past.getWorkOrders().isEmpty()
                    ? "Permanent repair completed"
                    : past.getWorkOrders().get(0).getTitle();
            String lessons = past.getRecurrenceCount() >= 3
                    ? "This place failed repeatedly (>=3 in 6 months): consider a deeper fix, not another patch."
                    : "Resolved without recurrence in the following months.";

            results.add(SimilarCaseResponse.builder()
                    .incidentId(past.getId())
                    .title(past.getTitle())
                    .category(past.getCategory().name())
                    .status(past.getStatus().name())
                    .similarityPercent(percent)
                    .distanceMeters(Math.round(distance))
                    .resolutionDays(resolutionDays)
                    .resolutionMethod(method)
                    .lessonsLearned(lessons)
                    .recurringFailure(past.getRecurrenceCount() >= 3)
                    .build());
        }
        results.sort(Comparator.comparingInt(SimilarCaseResponse::getSimilarityPercent).reversed());
        return results.stream().limit(5).toList();
    }

    private long estimateResolutionDays(Incident past) {
        if (past.getCreatedAt() == null || past.getUpdatedAt() == null) return 0;
        long days = Duration.between(past.getCreatedAt(), past.getUpdatedAt()).toDays();
        return Math.max(0, Math.min(days, 60));
    }

    static Set<String> tokenize(String text) {
        if (text == null) return Set.of();
        Set<String> words = new HashSet<>();
        for (String w : text.toLowerCase(Locale.ROOT).split("[^a-zàâçéèêëïîôùûüÿ0-9]+")) {
            if (w.length() >= 3) words.add(w);
        }
        return words;
    }

    static double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0;
        Set<String> inter = new HashSet<>(a);
        inter.retainAll(b);
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        return union.isEmpty() ? 0 : (double) inter.size() / union.size();
    }
}
