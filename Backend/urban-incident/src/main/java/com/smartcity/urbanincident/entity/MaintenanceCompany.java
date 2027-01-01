package com.smartcity.urbanincident.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** External maintenance company pre-qualified in the Marketplace. */
@Entity
@Table(name = "maintenance_companies")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaintenanceCompany {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code; // e.g. CMP-ELECTROTECH

    @Column(nullable = false)
    private String name;

    private String email;
    private String phone;

    /** ELECTRICAL | PLUMBING | ROADWORKS | LIGHTING | GENERAL */
    @Column(nullable = false)
    private String specialty;

    private boolean certified = true;

    private double rating = 4.5;

    private int teamSize = 2;

    /** APPROVED | PENDING | SUSPENDED */
    @Column(nullable = false)
    private String status = "APPROVED";
}
