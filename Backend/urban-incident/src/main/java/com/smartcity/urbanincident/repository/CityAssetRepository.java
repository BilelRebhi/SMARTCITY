package com.smartcity.urbanincident.repository;

import com.smartcity.urbanincident.entity.CityAsset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CityAssetRepository extends JpaRepository<CityAsset, Long> {

    Optional<CityAsset> findByCode(String code);

    List<CityAsset> findByType(String type);
}
