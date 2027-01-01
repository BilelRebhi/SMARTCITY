package com.urbanpulse.smartplacesservice.service;

import com.urbanpulse.smartplacesservice.dto.statistics.StatisticsOverview;
import java.time.LocalDate;

public interface StatisticsService {
    StatisticsOverview overview(LocalDate from, LocalDate to, Long facilityId);
}
