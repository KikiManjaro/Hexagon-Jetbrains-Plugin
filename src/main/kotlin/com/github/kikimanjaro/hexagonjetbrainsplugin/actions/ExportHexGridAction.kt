package com.github.kikimanjaro.hexagonjetbrainsplugin.actions

import com.github.kikimanjaro.hexagonjetbrainsplugin.hexgrid.HexGrid
import com.github.kikimanjaro.hexagonjetbrainsplugin.hexgrid.HexGridExporter
import com.github.kikimanjaro.hexagonjetbrainsplugin.hexgrid.HexGridSpec
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.openapi.ui.Messages
import com.intellij.util.ui.FormBuilder
import java.awt.datatransfer.StringSelection
import java.util.Locale
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JTextField

/**
 * Tools > Export Hexagonal Grid... : asks for a center, a cell radius and a
 * number of rings, then copies the generated grid to the clipboard as GeoJSON
 * or WKT and reports the grid statistics. All geometry stays in [HexGrid].
 */
class ExportHexGridAction : AnAction() {

    override fun actionPerformed(event: AnActionEvent) {
        val dialog = ExportHexGridDialog()
        if (!dialog.showAndGet()) return

        val spec = try {
            dialog.toSpec()
        } catch (ex: NumberFormatException) {
            Messages.showErrorDialog(event.project, "Latitude, longitude, radius and levels must be numbers.", TITLE)
            return
        } catch (ex: IllegalArgumentException) {
            Messages.showErrorDialog(event.project, ex.message, TITLE)
            return
        }

        val grid = HexGrid(spec)
        val format = dialog.format()
        val payload = if (format == WKT) HexGridExporter.toWkt(grid) else HexGridExporter.toGeoJson(grid)
        CopyPasteManager.getInstance().setContents(StringSelection(payload))

        val stats = grid.stats()
        val message = "Copied ${stats.cellCount} cells as $format " +
            "(resolution ${stats.resolutionKm} km, rings 0..${spec.levels}, " +
            "area ${number(stats.areaKm2, 1)} km2, " +
            "lat ${number(stats.minLat, 4)}..${number(stats.maxLat, 4)}, " +
            "lon ${number(stats.minLon, 4)}..${number(stats.maxLon, 4)})."
        Messages.showInfoMessage(event.project, message, TITLE)
    }

    private fun number(value: Double, decimals: Int) =
        String.format(Locale.ROOT, "%.${decimals}f", value)

    private companion object {
        const val TITLE = "Export Hexagonal Grid"
        const val WKT = "WKT"
    }
}

private class ExportHexGridDialog : DialogWrapper(true) {
    private val latField = JTextField("48.8566", 12)
    private val lonField = JTextField("2.3522", 12)
    private val radiusField = JTextField("5.0", 12)
    private val levelsField = JTextField("2", 12)
    private val formatBox = JComboBox(arrayOf("GeoJSON", "WKT"))

    init {
        title = "Export Hexagonal Grid"
        init()
    }

    override fun createCenterPanel(): JComponent = FormBuilder.createFormBuilder()
        .addLabeledComponent("Center latitude (deg):", latField)
        .addLabeledComponent("Center longitude (deg):", lonField)
        .addLabeledComponent("Cell radius (km):", radiusField)
        .addLabeledComponent("Rings (levels):", levelsField)
        .addLabeledComponent("Format:", formatBox)
        .panel

    fun toSpec() = HexGridSpec(
        centerLat = latField.text.trim().toDouble(),
        centerLon = lonField.text.trim().toDouble(),
        cellRadiusKm = radiusField.text.trim().toDouble(),
        levels = levelsField.text.trim().toInt(),
    )

    fun format(): String = formatBox.selectedItem?.toString() ?: "GeoJSON"
}
