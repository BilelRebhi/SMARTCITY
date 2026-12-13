package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.DelayRequest;
import com.smartcity.urbanincident.dto.ScheduleRequest;
import com.smartcity.urbanincident.dto.WorkOrderRequest;
import com.smartcity.urbanincident.dto.WorkOrderResponse;
import com.smartcity.urbanincident.enums.WorkOrderStatus;

import java.util.List;

public interface WorkOrderService {

    WorkOrderResponse createWorkOrder(WorkOrderRequest request);

    WorkOrderResponse getWorkOrderById(Long id);

    List<WorkOrderResponse> getAllWorkOrders();

    List<WorkOrderResponse> getWorkOrdersByIncident(Long incidentId);

    List<WorkOrderResponse> getWorkOrdersByTechnician(Long technicianId);

    List<WorkOrderResponse> getWorkOrdersByStatus(WorkOrderStatus status);

    WorkOrderResponse assignTechnician(Long workOrderId, Long technicianId);

    WorkOrderResponse scheduleWorkOrder(Long workOrderId, ScheduleRequest request);

    /** Honest delay: responsible gives a reason + new date; the citizen is notified with both. */
    WorkOrderResponse delayWorkOrder(Long workOrderId, DelayRequest request);

    WorkOrderResponse updateWorkOrderStatus(Long workOrderId, WorkOrderStatus status);

    void deleteWorkOrder(Long id);
}
