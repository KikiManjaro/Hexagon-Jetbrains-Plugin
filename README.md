# Hexagon-Jetbrains-Plugin

[![Version](https://img.shields.io/jetbrains/plugin/v/20755-hexagon-luciad--website.svg)](https://plugins.jetbrains.com/plugin/20755-hexagon-luciad--website)
[![Downloads](https://img.shields.io/jetbrains/plugin/d/20755-hexagon-luciad--website.svg)](https://plugins.jetbrains.com/plugin/20755-hexagon-luciad--website)

## About

Webview for https://dev.luciad.com/

<!-- Plugin description -->
Webview for https://dev.luciad.com/ plus a hexagonal grid helper: generate a grid around a geographic point and export it as GeoJSON or WKT, with grid statistics.
<!-- Plugin description end -->

## Hexagonal grid export

Use <kbd>Tools</kbd> > <kbd>Export Hexagonal Grid...</kbd> to generate a pointy-top
hexagonal grid centered on a latitude/longitude, with a cell radius in kilometers
and a number of rings. The grid is copied to the clipboard as GeoJSON or WKT, and
the cell count, cells per ring, resolution, area and bounding box are shown.

The geometry lives in a plain Kotlin module (`hexgrid` package) with no dependency
on IntelliJ or Luciad classes, so it is unit tested directly.

```kotlin
val grid = HexGrid(HexGridSpec(centerLat = 48.8566, centerLon = 2.3522, cellRadiusKm = 5.0, levels = 2))
val geojson = HexGridExporter.toGeoJson(grid)
val wkt = HexGridExporter.toWkt(grid)
val stats = grid.stats()
```
