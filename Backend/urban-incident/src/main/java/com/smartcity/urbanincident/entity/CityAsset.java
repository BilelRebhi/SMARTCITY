package com.smartcity.urbanincident.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Digital Twin asset: a real piece of city infrastructure with a geographic position. */
@Entity
@Table(name = "city_assets")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CityAsset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code; // e.g. RD-025, SL-204, BLD-12

    @Column(nullable = false)
    private String name;

    /** ROAD | BUILDING | SCHOOL | HOSPITAL | STREET_LIGHT | BUS_STOP | PARK */
    @Column(nullable = false)
    private String type;

    private String district;
    private String address;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    private Integer lengthMeters;

    /** OPERATIONAL | DEGRADED | CLOSED | UNDER_REPAIR */
    @Column(nullable = false)
    private String status = "OPERATIONAL";
}
