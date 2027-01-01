package com.smartcity.urbanincident.repository;

import com.smartcity.urbanincident.entity.IncidentEvidence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IncidentEvidenceRepository extends JpaRepository<IncidentEvidence, Long> {

    List<IncidentEvidence> findByIncidentIdOrderByUploadedAtAsc(Long incidentId);

    Optional<IncidentEvidence> findByFileHash(String fileHash);

    List<IncidentEvidence> findByPerceptualHashNotNull();
}
