package com.github.kikimanjaro.hexagonjetbrainsplugin.hexgrid

import junit.framework.TestCase
import kotlin.math.abs

class HexGridTest : TestCase() {

    private fun paris(levels: Int = 2, radiusKm: Double = 5.0) =
        HexGrid(HexGridSpec(centerLat = 48.8566, centerLon = 2.3522, cellRadiusKm = radiusKm, levels = levels))

    fun testCellCountAndRings() {
        val grid = paris(levels = 3)
        assertEquals(37, grid.cells.size)
        assertEquals(listOf(1, 6, 12, 18), grid.cells.groupingBy { it.ring }.eachCount().toSortedMap().values.toList())
        assertEquals(HexCoord(0, 0), grid.cells.first())
    }

    fun testDistanceAndRing() {
        assertEquals(0, HexCoord(0, 0).ring)
        assertEquals(2, HexCoord(2, -1).ring)
        assertEquals(2, HexCoord(2, -1).distanceTo(HexCoord(0, 0)))
        assertEquals(1, HexCoord(1, 0).distanceTo(HexCoord(0, 1)))
        assertEquals(HexCoord(1, 0).distanceTo(HexCoord(0, 1)), HexCoord(0, 1).distanceTo(HexCoord(1, 0)))
    }

    fun testCenterAndCorners() {
        val grid = paris(levels = 0, radiusKm = 5.0)
        val center = grid.centerOf(HexCoord(0, 0))
        assertTrue(abs(center.lat - 48.8566) < 1e-9)
        assertTrue(abs(center.lon - 2.3522) < 1e-9)

        val corners = grid.cornersOf(HexCoord(0, 0))
        assertEquals(6, corners.size)
        val maxLatOffset = 5.0 / 110.574
        assertTrue(abs(corners.maxOf { it.lat } - (48.8566 + maxLatOffset)) < 1e-4)
        assertTrue(abs(corners.minOf { it.lat } - (48.8566 - maxLatOffset)) < 1e-4)
        assertEquals(6, corners.map { "${it.lat},${it.lon}" }.toSet().size)
    }

    fun testGeoJsonStructure() {
        val grid = paris(levels = 2)
        val json = HexGridExporter.toGeoJson(grid)
        assertTrue(json.startsWith("{\"type\":\"FeatureCollection\",\"features\":["))
        assertTrue(json.endsWith("]}"))
        assertEquals(19, Regex("\"type\":\"Feature\"").findAll(json).count())
        assertEquals(19, Regex("\"type\":\"Polygon\"").findAll(json).count())
        // Each polygon has 6 corners plus the closing point, so 7 lon/lat pairs.
        assertEquals(19 * 7, Regex("\\[-?\\d+\\.\\d{6},-?\\d+\\.\\d{6}]").findAll(json).count())
        assertTrue(json.contains("\"properties\":{\"q\":0,\"r\":0,\"ring\":0}"))
    }

    fun testWktStructure() {
        val single = HexGridExporter.toWkt(paris(levels = 0))
        assertTrue(single.startsWith("MULTIPOLYGON ((("))
        assertTrue(single.endsWith(")))"))
        val pairs = Regex("-?\\d+\\.\\d{6} -?\\d+\\.\\d{6}").findAll(single).map { it.value }.toList()
        assertEquals(7, pairs.size)
        assertEquals(pairs.first(), pairs.last())

        val multi = HexGridExporter.toWkt(paris(levels = 2))
        assertEquals("MULTIPOLYGON (((", multi.take("MULTIPOLYGON (((".length))
        assertTrue(multi.startsWith("MULTIPOLYGON ((("))
        assertEquals(18, multi.windowed(")), ((".length).count { it == ")), ((" })
        assertEquals(19 * 7, Regex("-?\\d+\\.\\d{6} -?\\d+\\.\\d{6}").findAll(multi).count())
    }

    fun testStats() {
        val grid = paris(levels = 2, radiusKm = 5.0)
        val stats = grid.stats()
        assertEquals(19, stats.cellCount)
        assertEquals(mapOf(0 to 1, 1 to 6, 2 to 12), stats.cellsByRing)
        assertEquals(5.0, stats.resolutionKm, 0.0)
        assertEquals(19 * 2.598076211353316 * 25.0, stats.areaKm2, 1e-6)
        assertTrue(stats.minLat < 48.8566 && stats.maxLat > 48.8566)
        assertTrue(stats.minLon < 2.3522 && stats.maxLon > 2.3522)
        assertTrue(abs((stats.minLat + stats.maxLat) / 2 - 48.8566) < 1e-6)
        assertTrue(abs((stats.minLon + stats.maxLon) / 2 - 2.3522) < 1e-6)
    }

    fun testInvalidSpecIsRejected() {
        val invalid = listOf(
            { HexGridSpec(90.0, 0.0, 1.0, 1) },
            { HexGridSpec(0.0, 181.0, 1.0, 1) },
            { HexGridSpec(0.0, 0.0, 0.0, 1) },
            { HexGridSpec(0.0, 0.0, 1.0, -1) },
        )
        invalid.forEach { create ->
            try {
                HexGrid(create())
                fail("Expected IllegalArgumentException")
            } catch (expected: IllegalArgumentException) {
                // expected
            }
        }
    }
}
