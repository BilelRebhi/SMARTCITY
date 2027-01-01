package com.smartcity.urbanincident.repository;

import com.smartcity.urbanincident.entity.CompanyProposal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CompanyProposalRepository extends JpaRepository<CompanyProposal, Long> {

    List<CompanyProposal> findByServiceRequestId(Long serviceRequestId);

    List<CompanyProposal> findByCompanyId(Long companyId);
}
