package com.github.kikimanjaro.hexagonjetbrainsplugin.hexgrid

import java.util.Locale

/**
 * Serializes a [HexGrid] to standard text formats without external libraries.
 * Coordinates are rounded to 6 decimals (about 0.1 m) and written as lon lat,
 * as required by both GeoJSON (RFC 7946) and WKT (OGC).
 */
object HexGridExporter {

    /** One GeoJSON FeatureCollection with one Polygon feature per cell (properties: q, r, ring). */
    fun toGeoJson(grid: HexGrid): String {
        val features = grid.cells.joinToString(",") { cell ->
            val coordinates = closedRing(grid, cell).joinToString(",") { point ->
                "[${format(point.lon)},${format(point.lat)}]"
            }
            """{"type":"Feature","properties":{"q":${cell.q},"r":${cell.r},"ring":${cell.ring}},""" +
                """"geometry":{"type":"Polygon","coordinates":[[$coordinates]]}}"""
        }
        return """{"type":"FeatureCollection","features":[$features]}"""
    }

    /** One WKT MULTIPOLYGON containing all cells. */
    fun toWkt(grid: HexGrid): String {
        val polygons = grid.cells.joinToString(", ") { cell ->
            val coordinates = closedRing(grid, cell).joinToString(", ") { point ->
                "${format(point.lon)} ${format(point.lat)}"
            }
            "(($coordinates))"
        }
        return "MULTIPOLYGON ($polygons)"
    }

    /** Ring with the first corner repeated at the end so the polygon is closed. */
    private fun closedRing(grid: HexGrid, cell: HexCoord): List<LatLon> {
        val ring = grid.cornersOf(cell)
        return ring + ring.first()
    }

    private fun format(value: Double): String = String.format(Locale.ROOT, "%.6f", value)
}
