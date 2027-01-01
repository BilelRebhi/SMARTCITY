package com.smartcity.urbanincident.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** One adaptive question of the AI Guided Reporting assistant. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GuidedQuestion {

    private String key;
    private String label;
    private String type; // CHOICE | TEXT | BOOLEAN
    private List<String> options;
    private boolean required;
}
