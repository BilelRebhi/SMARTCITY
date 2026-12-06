package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.entity.Zone;

import java.util.List;

public interface ZoneService {
    List<Zone> getAllZones();
    Zone getZoneById(Long id);
    Zone createZone(Zone zone);
    Zone updateZone(Long id, Zone zone);
    void deleteZone(Long id);
}
