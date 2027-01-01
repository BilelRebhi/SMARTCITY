package com.smartcity.urbanincident.repository;

import com.smartcity.urbanincident.entity.ServiceRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {

    List<ServiceRequest> findByStatusOrderByCreatedAtDesc(String status);

    List<ServiceRequest> findAllByOrderByCreatedAtDesc();
}
