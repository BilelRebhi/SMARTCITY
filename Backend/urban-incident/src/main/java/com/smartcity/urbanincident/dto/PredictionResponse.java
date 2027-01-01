package com.smartcity.urbanincident.dto;

import com.smartcity.urbanincident.entity.CityAsset;
import com.smartcity.urbanincident.entity.MaintenancePrediction;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredictionResponse {

    private Long predictionId;
    private Long assetId;
    private String assetCode;
    private String assetName;
    private String assetType;
    private String district;
    private Double latitude;
    private Double longitude;
    private int riskPercent;
    private String riskLevel;
    private java.util.List<String> factors;
    private int pastFailures;
    private boolean recommendedInspection;

    public static PredictionResponse from(MaintenancePrediction prediction, CityAsset asset, int pastFailures) {
        return PredictionResponse.builder()
                .predictionId(prediction.getId())
                .assetId(asset.getId())
                .assetCode(asset.getCode())
                .assetName(asset.getName())
                .assetType(asset.getType())
                .district(asset.getDistrict())
                .latitude(asset.getLatitude())
                .longitude(asset.getLongitude())
                .riskPercent(prediction.getRiskPercent())
                .riskLevel(prediction.getRiskLevel())
                .factors(prediction.getContributingFactors())
                .pastFailures(pastFailures)
                .recommendedInspection(prediction.getRiskPercent() >= 60)
                .build();
    }
}
