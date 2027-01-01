package tn.esprit.citizenpart.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.citizenpart.models.Citizen;

import java.util.Optional;

public interface CitizenRepository extends JpaRepository<Citizen, Long> {

    Optional<Citizen> findByIdAndAuthUserId(Long id, String authUserId);
}
