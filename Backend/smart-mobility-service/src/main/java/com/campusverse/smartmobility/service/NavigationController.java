package com.campusverse.smartmobility.service;

import com.campusverse.smartmobility.enums.RoadStatus;
import com.campusverse.smartmobility.dto.TrafficConditionResponse;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/navigation")
public class NavigationController {
    private final RoadSegmentService roads;
    private final TrafficConditionService traffic;
    private final IncidentStore incidents;
    private final IssueStore issues;
    private final RestClient client;

    public NavigationController(RoadSegmentService roads, TrafficConditionService traffic, IncidentStore incidents, IssueStore issues) {
        this.issues = issues;
        this.roads = roads;
        this.traffic = traffic;
        this.incidents = incidents;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(15000);
        client = RestClient.builder().requestFactory(factory).defaultHeader("User-Agent", "SmartCityMobility/1.0").build();
    }

    record Point(double lon, double lat) {
        boolean valid() { return Math.abs(lon) <= 180 && Math.abs(lat) <= 90; }
        List<Double> pair() { return List.of(lon, lat); }
    }
    record Trip(Point from, Point to, boolean inclusive) {}
    record Geometry(List<List<Double>> coordinates) {}
    record Step(String name) {}
    record Leg(List<Step> steps) {}
    record Path(double distance, double duration, Geometry geometry, List<Leg> legs) {}
    record Driving(List<Path> routes) {}
    record Summary(double distance, double duration) {}
    record Properties(Summary summary, List<Leg> segments) {}
    record Feature(Geometry geometry, Properties properties) {}
    record Wheelchair(List<Feature> features) {}
    record Result(List<Path> routes, List<Point> incidents, int excluded) {}

    @PostMapping
    Result plan(@RequestBody Trip trip) {
        if (trip.from == null || trip.to == null || !trip.from.valid() || !trip.to.valid() || trip.from.equals(trip.to))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        List<Path> candidates;
        try {
            candidates = trip.inclusive ? accessible(trip) : driving(trip);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        }
        Set<String> avoid = new HashSet<>();
        roads.findAll().stream().filter(r -> r.getStatus() != RoadStatus.OPEN)
            .forEach(r -> avoid.add(normalize(r.getName())));
        var latest = traffic.findAll().stream().collect(Collectors.toMap(TrafficConditionResponse::getRoadSegmentId,
            t -> t, (a,b) -> a.getUpdatedAt().isAfter(b.getUpdatedAt()) ? a : b));
        latest.values().stream().filter(t -> Set.of("HIGH","SEVERE").contains(t.getCongestionLevel()))
            .forEach(t -> avoid.add(normalize(t.getRoadSegmentName())));
        var active = issues.findByStateIn(List.of("ASSIGNED","IN_PROGRESS")).stream()
            .filter(i -> !i.kind.equals("BUS_DELAY")).toList();
        active.stream().filter(i -> i.road != null).forEach(i -> avoid.add(normalize(i.road)));
        avoid.remove("");
        var points = incidents.findAll().stream().map(i -> new Point(i.longitude, i.latitude)).toList();
        var safe = candidates.stream().filter(p -> p.legs.stream().flatMap(l -> l.steps.stream())
                .noneMatch(s -> avoid.contains(normalize(s.name))))
            .filter(p -> active.stream().noneMatch(i -> i.lat != null && near(new Point(i.lon,i.lat), p.geometry.coordinates)))
            .filter(p -> points.stream().noneMatch(i -> near(i, p.geometry.coordinates)))
            .sorted(Comparator.comparingDouble(Path::duration)).toList();
        return new Result(safe, points, candidates.size() - safe.size());
    }

    private List<Path> driving(Trip t) {
        String pair = t.from.lon + "," + t.from.lat + ";" + t.to.lon + "," + t.to.lat;
        var response = client.get().uri("https://router.project-osrm.org/route/v1/driving/" + pair
            + "?alternatives=true&steps=true&overview=full&geometries=geojson").retrieve().body(Driving.class);
        return response == null || response.routes == null ? List.of() : response.routes;
    }

    private List<Path> accessible(Trip trip) {
        String key = System.getenv("ORS_API_KEY");
        if (key == null || key.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        var response = client.post().uri("https://api.heigit.org/openrouteservice/v2/directions/wheelchair/geojson")
            .header("Authorization", key).contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("coordinates", List.of(trip.from.pair(), trip.to.pair())))
            .retrieve().body(Wheelchair.class);
        if (response == null || response.features == null) return List.of();
        return response.features.stream().map(f -> new Path(f.properties.summary.distance,
            f.properties.summary.duration, f.geometry, f.properties.segments)).toList();
    }

    static String normalize(String name) {
        return name == null ? "" : name.strip().toLowerCase(Locale.ROOT);
    }

    // Project each segment onto a local plane in metres around the incident.
    static boolean near(Point p, List<List<Double>> line) {
        double scale = 111320 * Math.cos(Math.toRadians(p.lat));
        for (int i = 1; i < line.size(); i++) {
            var a = line.get(i - 1);
            var b = line.get(i);
            double x = (a.get(0) - p.lon) * scale, y = (a.get(1) - p.lat) * 111320;
            double dx = (b.get(0) - a.get(0)) * scale, dy = (b.get(1) - a.get(1)) * 111320;
            double length2 = dx*dx + dy*dy;
            double t = length2 == 0 ? 0 : Math.max(0, Math.min(1, -(x*dx + y*dy) / length2));
            if (Math.hypot(x + dx*t, y + dy*t) <= 35) return true;
        }
        return false;
    }
}
