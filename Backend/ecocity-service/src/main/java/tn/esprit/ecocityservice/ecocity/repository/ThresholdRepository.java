package tn.esprit.ecocityservice.ecocity.repository;

import tn.esprit.ecocityservice.ecocity.entity.Threshold;
import tn.esprit.ecocityservice.ecocity.enums.Indicator;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ThresholdRepository extends JpaRepository<Threshold, Long> {

    List<Threshold> findByIndicator(Indicator indicator);

    /** The active limit a new reading is compared with. */
    Optional<Threshold> findByIndicatorAndActiveTrue(Indicator indicator);
}
