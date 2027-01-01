package tn.esprit.ecocityservice.ecocity.mapper;

import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Polygon;
import tn.esprit.ecocityservice.ecocity.exception.InvalidRequestException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MapperHelperTest {

    @Test
    void readsAClosedPolygonInWgs84() {
        Polygon polygon = MapperHelper.toPolygon(
                "POLYGON((10.23 36.83, 10.25 36.83, 10.25 36.85, 10.23 36.85, 10.23 36.83))");

        assertEquals(4326, polygon.getSRID());
    }

    @Test
    void emptyBoundaryIsAllowed() {
        assertNull(MapperHelper.toPolygon(" "));
    }

    @Test
    void invalidBoundariesAreBadRequestsNotServerErrors() {
        assertThrows(InvalidRequestException.class, () -> MapperHelper.toPolygon("POLYGON((1 1, 2 2))"));
        assertThrows(InvalidRequestException.class, () -> MapperHelper.toPolygon("not wkt"));
        assertThrows(InvalidRequestException.class, () -> MapperHelper.toPolygon("POINT(10 36)"));
    }
}
