package tn.esprit.ecocityservice.ecocity.service;

import tn.esprit.ecocityservice.ecocity.entity.Zone;
import tn.esprit.ecocityservice.ecocity.repository.ZoneRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ZoneServiceImpl implements ZoneService {

    private final ZoneRepository zoneRepository;

    @Override
    public List<Zone> getAllZones() {
        return zoneRepository.findAll();
    }

    @Override
    public Zone getZoneById(Long id) {
        return zoneRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Zone not found: " + id));
    }

    @Override
    public Zone createZone(Zone zone) {
        if (zoneRepository.existsByNameIgnoreCase(zone.getName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Zone name already exists");
        }
        zone.setId(null);
        return zoneRepository.save(zone);
    }

    @Override
    public Zone updateZone(Long id, Zone zone) {
        Zone existing = getZoneById(id);
        existing.setName(zone.getName());
        existing.setDistrict(zone.getDistrict());
        return zoneRepository.save(existing);
    }

    @Override
    public void deleteZone(Long id) {
        try {
            zoneRepository.delete(getZoneById(id));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Zone is still used by stations or reports");
        }
    }
}
