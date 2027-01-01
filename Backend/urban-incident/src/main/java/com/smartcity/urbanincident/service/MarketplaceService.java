package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.MarketplaceRequests;
import com.smartcity.urbanincident.entity.CompanyProposal;
import com.smartcity.urbanincident.entity.MaintenanceCompany;
import com.smartcity.urbanincident.entity.ServiceRequest;

import java.util.List;
import java.util.Map;

/** Urban Maintenance Marketplace: publish → proposals → smart comparison → award (existing work-order flow). */
public interface MarketplaceService {

    List<MaintenanceCompany> listCompanies();

    List<MaintenanceCompany> listBySpecialty(String specialty);

    ServiceRequest publish(MarketplaceRequests.CreateServiceRequest request);

    List<ServiceRequest> listRequests(String status);

    ServiceRequest getRequest(Long id);

    CompanyProposal submitProposal(Long serviceRequestId, MarketplaceRequests.CreateProposal request);

    List<CompanyProposal> listProposals(Long serviceRequestId);

    /** Score,
     *  evaluate (fills evaluationScore) and rank proposals for a request. */
    List<CompanyProposal> compareProposals(Long serviceRequestId);

    /** Award creates/reuses the linked work order — never a parallel intervention system. */
    Map<String, Object> award(Long serviceRequestId, Long proposalId);

    List<CompanyProposal> myProposals(String companyCode);
}
