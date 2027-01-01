package com.smartcity.urbanincident.controller;

import com.smartcity.urbanincident.dto.MarketplaceRequests;
import com.smartcity.urbanincident.entity.CompanyProposal;
import com.smartcity.urbanincident.entity.MaintenanceCompany;
import com.smartcity.urbanincident.entity.ServiceRequest;
import com.smartcity.urbanincident.service.MarketplaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Tag(name = "Maintenance Marketplace", description = "External companies bid; municipality compares and awards into the existing work-order flow")
public class MarketplaceController {

    private final MarketplaceService marketplaceService;

    @GetMapping("/api/companies")
    @Operation(summary = "Pre-qualified companies (optional ?specialty=)")
    public ResponseEntity<List<MaintenanceCompany>> companies(@RequestParam(required = false) String specialty) {
        return ResponseEntity.ok(marketplaceService.listBySpecialty(specialty));
    }

    @PostMapping("/api/service-requests")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin publishes a maintenance request")
    public ResponseEntity<ServiceRequest> publish(@Valid @RequestBody MarketplaceRequests.CreateServiceRequest request) {
        return new ResponseEntity<>(marketplaceService.publish(request), HttpStatus.CREATED);
    }

    @GetMapping("/api/service-requests")
    @Operation(summary = "List service requests (optional ?status=)")
    public ResponseEntity<List<ServiceRequest>> listRequests(@RequestParam(required = false) String status) {
        return ResponseEntity.ok(marketplaceService.listRequests(status));
    }

    @GetMapping("/api/service-requests/{id}")
    public ResponseEntity<ServiceRequest> getRequest(@PathVariable Long id) {
        return ResponseEntity.ok(marketplaceService.getRequest(id));
    }

    @PostMapping("/api/service-requests/{id}/proposals")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Company submits a proposal (demo role COMPANY via companyCode)")
    public ResponseEntity<CompanyProposal> submit(@PathVariable Long id,
                                                    @Valid @RequestBody MarketplaceRequests.CreateProposal request) {
        return new ResponseEntity<>(marketplaceService.submitProposal(id, request), HttpStatus.CREATED);
    }

    @GetMapping("/api/service-requests/{id}/proposals")
    @Operation(summary = "Proposals of a request")
    public ResponseEntity<List<CompanyProposal>> proposals(@PathVariable Long id) {
        return ResponseEntity.ok(marketplaceService.listProposals(id));
    }

    @PostMapping("/api/service-requests/{id}/compare")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Score & rank proposals (price 35% · speed 30% · rating 20% · certification 15%)")
    public ResponseEntity<List<CompanyProposal>> compare(@PathVariable Long id) {
        return ResponseEntity.ok(marketplaceService.compareProposals(id));
    }

    @PostMapping("/api/service-requests/{id}/award")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Award the winning proposal (creates/reuses the linked work order)")
    public ResponseEntity<Map<String, Object>> award(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        return ResponseEntity.ok(marketplaceService.award(id, body.get("proposalId")));
    }

    @GetMapping("/api/companies/{companyCode}/proposals")
    @Operation(summary = "My proposals (company portal)")
    public ResponseEntity<List<CompanyProposal>> myProposals(@PathVariable String companyCode) {
        return ResponseEntity.ok(marketplaceService.myProposals(companyCode));
    }
}
