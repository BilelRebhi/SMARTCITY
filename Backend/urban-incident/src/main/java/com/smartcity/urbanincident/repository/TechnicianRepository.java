package com.smartcity.urbanincident.repository;

import com.smartcity.urbanincident.entity.Technician;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TechnicianRepository extends JpaRepository<Technician, Long> {

    List<Technician> findByAvailableTrue();

    List<Technician> findByAvailable(boolean available);
}
