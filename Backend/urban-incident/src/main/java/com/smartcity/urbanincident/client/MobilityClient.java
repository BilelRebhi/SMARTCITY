package com.smartcity.urbanincident.client;

import com.smartcity.urbanincident.dto.TrafficConditionDTO;
import com.smartcity.urbanincident.dto.TrafficUpdateRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(name = "smart-mobility-service")
public interface MobilityClient {

    @GetMapping("/api/traffic-conditions")
    List<TrafficConditionDTO> getTrafficConditions();

    @PostMapping("/api/traffic-conditions/incident-impact")
    void notifyIncidentImpact(@RequestBody TrafficUpdateRequest request);
}
