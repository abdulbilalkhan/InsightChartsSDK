package io.github.insightcharts

import android.graphics.Color

public enum class ChartType { LINE, BAR, PIE, DONUT }

public data class ChartEntry(
    val label: String,
    val value: Float,
    val color: Int? = null
)

public data class ChartSeries(
    val name: String,
    val entries: List<ChartEntry>,
    val color: Int = Color.rgb(220, 0, 62)
)

public data class ChartPalette(
    val background: Int = Color.WHITE,
    val text: Int = Color.DKGRAY,
    val mutedText: Int = Color.GRAY,
    val grid: Int = 0xFFECECEC.toInt(),
    val seriesColors: List<Int> = listOf(
        Color.rgb(220, 0, 62), Color.rgb(255, 126, 0),
        Color.rgb(255, 64, 35), Color.rgb(60, 145, 220),
        Color.rgb(90, 170, 120)
    )
)

public data class ChartConfig(
    val type: ChartType,
    val palette: ChartPalette = ChartPalette(),
    val showLegend: Boolean = true,
    val showTooltip: Boolean = true,
    val showGrid: Boolean = true,
    val curvedLines: Boolean = true,
    val filledArea: Boolean = false,
    val showValues: Boolean = false,
    val emptyMessage: String = "No data available",
    val animate: Boolean = true
)