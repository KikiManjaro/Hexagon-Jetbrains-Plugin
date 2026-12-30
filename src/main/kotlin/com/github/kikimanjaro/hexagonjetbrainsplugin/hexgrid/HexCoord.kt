package com.github.kikimanjaro.hexagonjetbrainsplugin.hexgrid

import kotlin.math.abs
import kotlin.math.max

/** Axial coordinate (q, r) of a pointy-top hexagonal cell. */
data class HexCoord(val q: Int, val r: Int) {
    /** Distance in hex steps from the grid origin: 0 for the center cell. */
    val ring: Int
        get() = max(abs(q), max(abs(r), abs(q + r)))

    fun distanceTo(other: HexCoord): Int {
        val dq = q - other.q
        val dr = r - other.r
        return max(abs(dq), max(abs(dr), abs(dq + dr)))
    }
}
