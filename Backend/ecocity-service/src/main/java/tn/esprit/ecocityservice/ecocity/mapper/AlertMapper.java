package tn.esprit.ecocityservice.ecocity.mapper;

import tn.esprit.ecocityservice.ecocity.dto.AlertResponse;
import tn.esprit.ecocityservice.ecocity.entity.PollutionAlert;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AlertMapper {

    // The limit and direction breached when the alert was raised, not the current threshold settings.
    @Mapping(target = "thresholdValue", expression = "java(alert.limitWhenRaised())")
    @Mapping(target = "thresholdDirection", expression = "java(alert.directionWhenRaised())")
    @Mapping(target = "measurementId", source = "measurement.id")
    @Mapping(target = "thresholdId", source = "threshold.id")
    @Mapping(target = "stationId", source = "measurement.station.id")
    @Mapping(target = "zoneId", source = "measurement.station.zone.id")
    AlertResponse toResponse(PollutionAlert alert);
}
