package tn.esprit.ecocityservice.ecocity.controller;

import tn.esprit.ecocityservice.ecocity.entity.Measurement;
import tn.esprit.ecocityservice.ecocity.entity.MonitoringStation;
import tn.esprit.ecocityservice.ecocity.service.MonitoringStationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stations")
@RequiredArgsConstructor
public class MonitoringStationController {

    private final MonitoringStationService stationService;

    @GetMapping
    public List<MonitoringStation> getAllStations() {
        return stationService.getAllStations();
    }

    @GetMapping("/{id}")
    public MonitoringStation getStationById(@PathVariable Long id) {
        return stationService.getStationById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MonitoringStation createStation(@RequestBody MonitoringStation station) {
        return stationService.createStation(station);
    }

    @PutMapping("/{id}")
    public MonitoringStation updateStation(@PathVariable Long id, @RequestBody MonitoringStation station) {
        return stationService.updateStation(id, station);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStation(@PathVariable Long id) {
        stationService.deleteStation(id);
    }

    @GetMapping("/{id}/measurements")
    public List<Measurement> getStationMeasurements(@PathVariable Long id) {
        return stationService.getStationMeasurements(id);
    }
}
