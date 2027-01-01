package com.urbanpulse.smartplacesservice.service.impl;

import com.urbanpulse.smartplacesservice.config.PlacesAccess;
import com.urbanpulse.smartplacesservice.dto.statistics.StatisticsOverview;
import com.urbanpulse.smartplacesservice.dto.statistics.StatisticsOverview.*;
import com.urbanpulse.smartplacesservice.enums.*;
import com.urbanpulse.smartplacesservice.exception.ResourceNotFoundException;
import com.urbanpulse.smartplacesservice.repository.StatisticsRepository;
import com.urbanpulse.smartplacesservice.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;

@Service
@RequiredArgsConstructor
@PreAuthorize(PlacesAccess.STAFF)
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class StatisticsServiceImpl implements StatisticsService {
    private final StatisticsRepository repository;

    private static final class Totals {
        long reservations, accepted, utilized, offered, reviews, points;
    }

    private static <E extends Enum<E>> Map<E, Long> counts(Class<E> type) {
        Map<E, Long> result = new EnumMap<>(type);
        for (E key : type.getEnumConstants()) result.put(key, 0L);
        return result;
    }

    private static long total(Map<?, Long> values) {
        return values.values().stream().mapToLong(Long::longValue).sum();
    }

    // Null denotes a missing denominator, distinct from a measured zero.
    private static Double percent(long n, long d) {
        return d == 0 ? null : 100.0 * n / d;
    }

    @Override
    public StatisticsOverview overview(LocalDate from, LocalDate to, Long facilityId) {
        if ((from != null && to != null && from.isAfter(to))
                || (from != null && (from.getYear() < 1000 || from.getYear() > 9999))
                || (to != null && (to.getYear() < 1000 || to.getYear() > 9999))
                || (facilityId != null && facilityId <= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid date range or facility ID");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime since = from == null ? null : from.atStartOfDay();
        LocalDateTime until = to == null || to.equals(LocalDate.of(9999, 12, 31))
                ? null : to.plusDays(1).atStartOfDay();

        var inventory = repository.inventory();
        var options = new ArrayList<Option>();
        var selected = new LinkedHashMap<Long, Totals>();
        var states = counts(FacilityStatus.class);
        var types = counts(FacilityType.class);
        for (var f : inventory) {
            options.add(new Option(f.getFacilityId(), f.getFacilityName()));
            if (facilityId != null && !facilityId.equals(f.getFacilityId())) continue;
            selected.put(f.getFacilityId(), new Totals());
            states.merge(f.getState(), 1L, Long::sum);
            types.merge(f.getKind(), 1L, Long::sum);
        }
        if (facilityId != null && selected.isEmpty()) {
            throw new ResourceNotFoundException("Facility not found: " + facilityId);
        }

        // Count capacity once per non-blocked slot, independent of maxReservations.
        long offered = 0;
        for (var group : repository.supply(facilityId, since, until, SlotStatus.BLOCKED)) {
            selected.get(group.getFacilityId()).offered = group.getPlaces();
            offered += group.getPlaces();
        }
        var reservations = counts(ReservationStatus.class);
        var months = new TreeMap<String, Long>();
        long requested = 0, booked = 0, utilized = 0;
        for (var group : repository.bookings(facilityId, since, until)) {
            Totals f = selected.get(group.getFacilityId());
            String month = YearMonth.of(group.getPeriodYear(), group.getPeriodMonth()).toString();
            months.merge(month, group.getQuantity(), Long::sum);
            reservations.merge(group.getState(), group.getQuantity(), Long::sum);
            f.reservations += group.getQuantity();
            requested += group.getParticipants();
            if (group.getState() == ReservationStatus.APPROVED || group.getState() == ReservationStatus.COMPLETED) {
                f.accepted += group.getQuantity();
                booked += group.getParticipants();
                if (group.getSlotState() != SlotStatus.BLOCKED) {
                    f.utilized += group.getParticipants();
                    utilized += group.getParticipants();
                }
            }
        }
        long accepted = reservations.get(ReservationStatus.APPROVED) + reservations.get(ReservationStatus.COMPLETED);
        long reservationCount = total(reservations);
        var activities = counts(ActivityStatus.class);
        long upcoming = 0;
        for (var group : repository.activities(facilityId, since, until, now,
                ActivityStatus.PUBLISHED, FacilityStatus.ACTIVE)) {
            activities.put(group.getState(), group.getQuantity());
            upcoming += group.getUpcoming();
        }

        var registrations = counts(RegistrationStatus.class);
        var participation = new TreeMap<String, Long>();
        var popularity = new HashMap<Long, PopularActivity>();
        for (var group : repository.participation(facilityId, since, until)) {
            registrations.merge(group.getState(), group.getQuantity(), Long::sum);
            String month = YearMonth.of(group.getPeriodYear(), group.getPeriodMonth()).toString();
            boolean included = group.getState() == RegistrationStatus.CONFIRMED
                    || group.getState() == RegistrationStatus.ATTENDED;
            participation.merge(month, included ? group.getQuantity() : 0L, Long::sum);
            if (included) {
                popularity.merge(group.getActivityId(),
                        new PopularActivity(group.getActivityId(), group.getTitle(), group.getQuantity()),
                        (a, b) -> new PopularActivity(a.id(), a.title(), a.participants() + b.participants()));
            }
        }
        var popular = popularity.values().stream()
                .sorted(Comparator.comparingLong(PopularActivity::participants).reversed()
                        .thenComparing(PopularActivity::id)).limit(5).toList();
        long attended = registrations.get(RegistrationStatus.ATTENDED);

        var ratings = new TreeMap<Integer, Long>();
        for (int star = 1; star <= 5; star++) ratings.put(star, 0L);
        long points = 0;
        for (var group : repository.ratings(facilityId, since, until)) {
            Totals f = selected.get(group.getFacilityId());
            ratings.merge(group.getStars(), group.getQuantity(), Long::sum);
            f.reviews += group.getQuantity();
            long sum = group.getStars() * group.getQuantity();
            f.points += sum;
            points += sum;
        }
        long reviews = total(ratings);
        var facilities = options.stream().filter(o -> selected.containsKey(o.id())).map(o -> {
            Totals f = selected.get(o.id());
            return new Facility(o.id(), o.name(), f.reservations, f.accepted, f.utilized, f.offered,
                    percent(f.utilized, f.offered), f.reviews, f.reviews == 0 ? null : (double) f.points / f.reviews);
        }).toList();

        var popularFacilities = facilities.stream().filter(f -> f.acceptedReservations() > 0)
                .sorted(Comparator.comparingLong(Facility::acceptedReservations).reversed()
                        .thenComparing(Facility::id)).limit(5).toList();
        var topRated = facilities.stream().filter(f -> f.reviews() > 0)
                .sorted(Comparator.comparingDouble(Facility::averageRating).reversed()
                        .thenComparing(Comparator.comparingLong(Facility::reviews).reversed())
                        .thenComparing(Facility::id)).limit(5).toList();

        return new StatisticsOverview(from, to, facilityId, now, options, selected.size(), states, types, facilities,
                popularFacilities, topRated,
                reservationCount, reservations, months, requested, booked, offered, utilized,
                percent(utilized, offered), percent(accepted, accepted + reservations.get(ReservationStatus.REJECTED)),
                percent(reservations.get(ReservationStatus.CANCELLED), reservationCount),
                total(activities), activities, upcoming, total(registrations), registrations,
                percent(attended, attended + registrations.get(RegistrationStatus.ABSENT)), participation, popular,
                reviews, reviews == 0 ? null : (double) points / reviews, ratings);
    }
}
