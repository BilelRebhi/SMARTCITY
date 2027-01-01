package com.smartcity.urbanincident.controller;

import com.smartcity.urbanincident.dto.DelayRequest;
import com.smartcity.urbanincident.dto.ScheduleRequest;
import com.smartcity.urbanincident.dto.WorkOrderRequest;
import com.smartcity.urbanincident.dto.WorkOrderResponse;
import com.smartcity.urbanincident.enums.WorkOrderStatus;
import com.smartcity.urbanincident.service.WorkOrderService;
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
@RequestMapping("/api/work-orders")
@RequiredArgsConstructor
@Tag(name = "Work Orders", description = "Municipality responsible (admin): organize the intervention")
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Admin: create the (single) work order of an ACCEPTED incident, optionally assigning a technician")
    public ResponseEntity<WorkOrderResponse> createWorkOrder(@Valid @RequestBody WorkOrderRequest request) {
        return new ResponseEntity<>(workOrderService.createWorkOrder(request), HttpStatus.CREATED);
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Admin: assign a technician to a work order")
    public ResponseEntity<WorkOrderResponse> assignTechnician(
            @PathVariable Long id, @RequestParam Long technicianId) {
        return ResponseEntity.ok(workOrderService.assignTechnician(id, technicianId));
    }

    @PatchMapping("/{id}/schedule")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Admin: schedule the repair (planned date, start time, estimated duration)")
    public ResponseEntity<WorkOrderResponse> scheduleWorkOrder(
            @PathVariable Long id, @Valid @RequestBody ScheduleRequest request) {
        return ResponseEntity.ok(workOrderService.scheduleWorkOrder(id, request));
    }

    @PatchMapping("/{id}/delay")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT')")
    @Operation(summary = "Responsible: honest delay — reason + new date, citizen notified automatically")
    public ResponseEntity<WorkOrderResponse> delayWorkOrder(
            @PathVariable Long id, @Valid @RequestBody DelayRequest request) {
        return ResponseEntity.ok(workOrderService.delayWorkOrder(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'MUNICIPAL_AGENT', 'TECHNICAL_TEAM')")
    @Operation(summary = "Update work order status")
    public ResponseEntity<WorkOrderResponse> updateWorkOrderStatus(
            @PathVariable Long id, @RequestParam WorkOrderStatus status) {
        return ResponseEntity.ok(workOrderService.updateWorkOrderStatus(id, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a work order by id")
    public ResponseEntity<WorkOrderResponse> getWorkOrderById(@PathVariable Long id) {
        return ResponseEntity.ok(workOrderService.getWorkOrderById(id));
    }

    @GetMapping
    @Operation(summary = "List all work orders")
    public ResponseEntity<List<WorkOrderResponse>> getAllWorkOrders() {
        return ResponseEntity.ok(workOrderService.getAllWorkOrders());
    }

    @GetMapping("/incident/{incidentId}")
    @Operation(summary = "Work order(s) of an incident")
    public ResponseEntity<List<WorkOrderResponse>> getWorkOrdersByIncident(@PathVariable Long incidentId) {
        return ResponseEntity.ok(workOrderService.getWorkOrdersByIncident(incidentId));
    }

    @GetMapping("/technician/{technicianId}")
    @Operation(summary = "Technician: my assigned work orders")
    public ResponseEntity<List<WorkOrderResponse>> getWorkOrdersByTechnician(@PathVariable Long technicianId) {
        return ResponseEntity.ok(workOrderService.getWorkOrdersByTechnician(technicianId));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<WorkOrderResponse>> getWorkOrdersByStatus(@PathVariable WorkOrderStatus status) {
        return ResponseEntity.ok(workOrderService.getWorkOrdersByStatus(status));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteWorkOrder(@PathVariable Long id) {
        workOrderService.deleteWorkOrder(id);
        return ResponseEntity.noContent().build();
    }
}
