package com.smartcity.urbanincident.controller;

import com.smartcity.urbanincident.entity.Technician;
import com.smartcity.urbanincident.exception.ResourceNotFoundException;
import com.smartcity.urbanincident.repository.TechnicianRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/technicians")
@RequiredArgsConstructor
@Tag(name = "Technicians", description = "Field team members assigned to work orders by the admin")
public class TechnicianController {

    private final TechnicianRepository technicianRepository;

    @GetMapping
    @Operation(summary = "List all technicians (used by the admin when assigning a work order)")
    public ResponseEntity<List<Technician>> list(@RequestParam(required = false) Boolean available) {
        if (available != null) {
            return ResponseEntity.ok(technicianRepository.findByAvailable(available));
        }
        return ResponseEntity.ok(technicianRepository.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Technician> get(@PathVariable Long id) {
        return ResponseEntity.ok(technicianRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Technician not found with id: " + id)));
    }

    @PatchMapping("/{id}/duty-status")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICAL_TEAM')")
    @Operation(summary = "Set duty status: FREE / BUSY (on the way) / ON_SITE / OFF_DUTY")
    public ResponseEntity<Technician> setDutyStatus(@PathVariable Long id,
                                                    @RequestParam com.smartcity.urbanincident.enums.DutyStatus status) {
        Technician technician = technicianRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Technician not found with id: " + id));
        technician.setDutyStatus(status);
        return ResponseEntity.ok(technicianRepository.save(technician));
    }

    @PatchMapping("/{id}/availability")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICAL_TEAM')")
    @Operation(summary = "Toggle technician availability")
    public ResponseEntity<Technician> setAvailability(@PathVariable Long id, @RequestParam boolean available) {
        Technician technician = technicianRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Technician not found with id: " + id));
        technician.setAvailable(available);
        return ResponseEntity.ok(technicianRepository.save(technician));
    }
}
