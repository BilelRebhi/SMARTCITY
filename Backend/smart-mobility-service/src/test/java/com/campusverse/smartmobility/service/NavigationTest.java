package com.campusverse.smartmobility.service;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.campusverse.smartmobility.service.NavigationController.Point;

class NavigationTest {
    @Test void detectsIncidentBetweenVertices() {
        var line = List.of(List.of(10.0,36.0), List.of(10.02,36.0));
        assertTrue(NavigationController.near(new Point(10.01,36.0001), line));
        assertFalse(NavigationController.near(new Point(10.01,36.001), line));
        assertFalse(NavigationController.near(new Point(10.03,36.0), line));
    }
}