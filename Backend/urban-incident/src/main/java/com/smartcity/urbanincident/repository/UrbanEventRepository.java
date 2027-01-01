package com.smartcity.urbanincident.repository;

import com.smartcity.urbanincident.entity.UrbanEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UrbanEventRepository extends JpaRepository<UrbanEvent, Long> {

    List<UrbanEvent> findByStatusOrderByStartDateDesc(String status);

    List<UrbanEvent> findAllByOrderByStartDateDesc();
}
