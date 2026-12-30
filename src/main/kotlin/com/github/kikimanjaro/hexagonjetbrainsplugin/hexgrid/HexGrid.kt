package com.github.kikimanjaro.hexagonjetbrainsplugin.hexgrid

import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** WGS84 point in decimal degrees. */
data class LatLon(val lat: Double, val lon: Double)

/**
 * Parameters of a pointy-top hexagonal grid centered on [centerLat]/[centerLon].
 * [cellRadiusKm] is the distance from a cell center to its vertices and [levels]
 * is the number of rings around the center cell (0 gives a single cell).
 * Latitude is limited to -85..85 to keep longitude scaling finite near the poles.
 */
data class HexGridSpec(
    val centerLat: Double,
    val centerLon: Double,
    val cellRadiusKm: Double,
    val levels: Int,
) {
    init {
        require(centerLat in -85.0..85.0) { "centerLat must be within -85..85 degrees" }
        require(centerLon in -180.0..180.0) { "centerLon must be within -180..180 degrees" }
        require(cellRadiusKm > 0.0) { "cellRadiusKm must be positive" }
        require(levels in 0..50) { "levels must be within 0..50" }
    }
}

/** Summary of a grid: cell count, cells per ring, resolution, area and bounding box. */
data class HexGridStats(
    val cellCount: Int,
    val cellsByRing: Map<Int, Int>,
    val resolutionKm: Double,
    val areaKm2: Double,
    val minLat: Double,
    val minLon: Double,
    val maxLat: Double,
    val maxLon: Double,
)

/**
 * Pure hexagonal grid geometry over axial coordinates. Cell centers and corners
 * are projected to lon/lat degrees with a local equirectangular approximation
 * around [HexGridSpec.centerLat], which is accurate at city scale and keeps the
 * module free of IntelliJ and Luciad dependencies.
 */
class HexGrid(val spec: HexGridSpec) {
    /** All cells within [HexGridSpec.levels] rings, ordered by ring, then q, then r. */
    val cells: List<HexCoord> = buildCells(spec.levels)

    fun centerOf(cell: HexCoord): LatLon = toLatLon(centerX(cell), centerY(cell))

    /** Six corners of [cell] in clockwise order, starting at the north-east corner. */
    fun cornersOf(cell: HexCoord): List<LatLon> =
        (0 until 6).map { i ->
            val angle = Math.toRadians(60.0 * i + 30.0)
            toLatLon(
                centerX(cell) + spec.cellRadiusKm * cos(angle),
                centerY(cell) + spec.cellRadiusKm * sin(angle),
            )
        }

    fun stats(): HexGridStats {
        val corners = cells.flatMap { cornersOf(it) }
        return HexGridStats(
            cellCount = cells.size,
            cellsByRing = cells.groupingBy { it.ring }.eachCount().toSortedMap(),
            resolutionKm = spec.cellRadiusKm,
            areaKm2 = cells.size * HEX_AREA_FACTOR * spec.cellRadiusKm * spec.cellRadiusKm,
            minLat = corners.minOfOrNull { it.lat } ?: spec.centerLat,
            minLon = corners.minOfOrNull { it.lon } ?: spec.centerLon,
            maxLat = corners.maxOfOrNull { it.lat } ?: spec.centerLat,
            maxLon = corners.maxOfOrNull { it.lon } ?: spec.centerLon,
        )
    }

    private fun centerX(cell: HexCoord) = sqrt(3.0) * spec.cellRadiusKm * (cell.q + cell.r / 2.0)

    private fun centerY(cell: HexCoord) = 1.5 * spec.cellRadiusKm * cell.r

    private fun toLatLon(xKm: Double, yKm: Double): LatLon {
        val lat = spec.centerLat + yKm / KM_PER_DEG_LAT
        val lon = spec.centerLon + xKm / (111.320 * cos(Math.toRadians(spec.centerLat)))
        return LatLon(lat, lon)
    }

    private companion object {
        const val KM_PER_DEG_LAT = 110.574
        const val HEX_AREA_FACTOR = 2.598076211353316
    }
}

/** Lists cells in a hexagon of [levels] rings; |q|, |r| and |q + r| stay within [levels]. */
internal fun buildCells(levels: Int): List<HexCoord> {
    val cells = ArrayList<HexCoord>()
    for (q in -levels..levels) {
        for (r in max(-levels, -q - levels)..minOf(levels, -q + levels)) {
            cells.add(HexCoord(q, r))
        }
    }
    return cells.sortedWith(compareBy({ it.ring }, { it.q }, { it.r }))
}
