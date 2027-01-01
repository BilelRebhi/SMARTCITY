package com.smartcity.urbanincident.repository;

import com.smartcity.urbanincident.entity.MaintenanceCompany;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MaintenanceCompanyRepository extends JpaRepository<MaintenanceCompany, Long> {

    Optional<MaintenanceCompany> findByCode(String code);

    List<MaintenanceCompany> findByStatus(String status);
}
