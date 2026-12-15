package com.smartcity.urbanincident.controller;

import com.smartcity.urbanincident.dto.ConfirmationRequest;
import com.smartcity.urbanincident.entity.ResolutionConfirmation;
import com.smartcity.urbanincident.service.ResolutionConfirmationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/confirmations")
@RequiredArgsConstructor
@Tag(name = "Resolution Verification", description = "Business rule: the citizen verifies the recorded resolution")
public class ResolutionConfirmationController {

    private final ResolutionConfirmationService confirmationService;

    @PostMapping
    @PreAuthorize("hasAnyRole('CITIZEN', 'ADMIN')")
    @Operation(summary = "Citizen: verify (isResolved=true) or dispute (false) a RESOLVED incident")
    public ResponseEntity<ResolutionConfirmation> verifyResolution(@Valid @RequestBody ConfirmationRequest request) {
        return new ResponseEntity<>(confirmationService.verify(request), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResolutionConfirmation> getConfirmationById(@PathVariable Long id) {
        return confirmationService.getConfirmationById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<ResolutionConfirmation>> getAllConfirmations() {
        return ResponseEntity.ok(confirmationService.getAllConfirmations());
    }

    @GetMapping("/incident/{incidentId}")
    @Operation(summary = "Verification of an incident (404 until the citizen verifies)")
    public ResponseEntity<ResolutionConfirmation> getConfirmationByIncident(@PathVariable Long incidentId) {
        return confirmationService.getConfirmationByIncident(incidentId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteConfirmation(@PathVariable Long id) {
        confirmationService.deleteConfirmation(id);
        return ResponseEntity.noContent().build();
    }
}
