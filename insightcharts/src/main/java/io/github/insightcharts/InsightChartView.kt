package io.github.insightcharts

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.*

/**
 * Lightweight Canvas chart view. Data is supplied by the host application;
 * this SDK intentionally performs no network or credential handling.
 */
public class InsightChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {
    private var config: ChartConfig = ChartConfig(ChartType.LINE)
    private var series: List<ChartSeries> = emptyList()
    private var progress = 1f
    private var selected: Pair<Int, Int>? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val bounds = RectF()

    init { setLayerType(View.LAYER_TYPE_SOFTWARE, null); contentDescription = "Chart" }

    public fun setChart(config: ChartConfig, series: List<ChartSeries>) {
        this.config = config
        this.series = series.map { it.copy(entries = it.entries.filter { e -> e.value.isFinite() }) }
        selected = null
        progress = if (config.animate) 0f else 1f
        invalidate()
        if (config.animate && isAttachedToWindow) {
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 420
                interpolator = DecelerateInterpolator()
                addUpdateListener { progress = it.animatedValue as Float; invalidate() }
                start()
            }
        }
    }

    public fun clear() { series = emptyList(); selected = null; invalidate() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(config.palette.background)
        val data = series.flatMap { it.entries }
        if (data.isEmpty() || data.none { it.value > 0f }) {
            drawEmpty(canvas); return
        }
        when (config.type) {
            ChartType.LINE -> drawLineChart(canvas)
            ChartType.BAR -> drawBarChart(canvas)
            ChartType.PIE, ChartType.DONUT -> drawPieChart(canvas, config.type == ChartType.DONUT)
        }
        if (config.showLegend) drawLegend(canvas)
        if (config.showTooltip) selected?.let { drawTooltip(canvas, it) }
    }

    private fun chartRect(): RectF {
        val legendSpace = if (config.showLegend) dp(38f) else dp(12f)
        return RectF(paddingLeft + dp(24f), paddingTop + dp(18f),
            width - paddingRight - dp(12f), height - paddingBottom - legendSpace - dp(18f))
    }

    private fun drawLineChart(c: Canvas) {
        val r = chartRect()
        val all = series.flatMap { it.entries }
        val max = (all.maxOfOrNull { it.value } ?: 1f).coerceAtLeast(1f)
        if (config.showGrid) for (i in 0..4) {
            val y = r.top + r.height() * i / 4f
            paint.color = config.palette.grid; paint.strokeWidth = dp(1f)
            c.drawLine(r.left, y, r.right, y, paint)
        }
        series.forEachIndexed { si, s ->
            val n = s.entries.size
            if (n == 0) return@forEachIndexed
            val color = s.color.takeIf { it != Color.TRANSPARENT }
                ?: config.palette.seriesColors[si % config.palette.seriesColors.size]
            val pts = s.entries.mapIndexed { i, e ->
                PointF(if (n == 1) r.centerX() else r.left + r.width() * i / (n - 1),
                    r.bottom - (e.value / max) * r.height() * progress)
            }
            if (config.filledArea && pts.size > 1) {
                path.reset(); path.moveTo(pts.first().x, r.bottom)
                pts.forEach { path.lineTo(it.x, it.y) }
                path.lineTo(pts.last().x, r.bottom); path.close()
                paint.color = (color and 0x00FFFFFF) or (0x26000000)
                c.drawPath(path, paint)
            }
            path.reset()
            pts.forEachIndexed { i, p ->
                if (i == 0) path.moveTo(p.x, p.y)
                else if (config.curvedLines) {
                    val prev = pts[i - 1]
                    val mid = (prev.x + p.x) / 2f
                    path.cubicTo(mid, prev.y, mid, p.y, p.x, p.y)
                } else path.lineTo(p.x, p.y)
            }
            paint.color = color; paint.style = Paint.Style.STROKE; paint.strokeWidth = dp(2.5f)
            paint.strokeCap = Paint.Cap.ROUND; paint.strokeJoin = Paint.Join.ROUND
            c.drawPath(path, paint); paint.style = Paint.Style.FILL
            pts.forEachIndexed { i, p ->
                paint.color = config.palette.background; c.drawCircle(p.x, p.y, dp(6f), paint)
                paint.color = color; c.drawCircle(p.x, p.y, dp(4f), paint)
                if (selected == si to i) c.drawCircle(p.x, p.y, dp(8f), paint)
            }
        }
    }

    private fun drawBarChart(c: Canvas) {
        val r = chartRect()
        val entries = series.firstOrNull()?.entries.orEmpty()
        if (entries.isEmpty()) return
        val max = entries.maxOf { it.value }.coerceAtLeast(1f)
        val slot = r.width() / entries.size
        entries.forEachIndexed { i, e ->
            val h = r.height() * (e.value / max) * progress
            val left = r.left + i * slot + slot * .2f
            bounds.set(left, r.bottom - h, left + slot * .6f, r.bottom)
            paint.color = e.color ?: config.palette.seriesColors[i % config.palette.seriesColors.size]
            c.drawRoundRect(bounds, dp(7f), dp(7f), paint)
        }
    }

    private fun drawPieChart(c: Canvas, donut: Boolean) {
        val entries = series.flatMap { it.entries }.filter { it.value > 0f }
        val total = entries.sumOf { it.value.toDouble() }.toFloat()
        if (total <= 0f) return
        val size = min(width - paddingLeft - paddingRight, height - paddingTop - paddingBottom -
            if (config.showLegend) dp(45f) else 0f)
        val d = min(size * .82f, dp(280f))
        bounds.set(width / 2f - d / 2f, height / 2f - d / 2f - if (config.showLegend) dp(18f) else 0f,
            width / 2f + d / 2f, height / 2f + d / 2f - if (config.showLegend) dp(18f) else 0f)
        var start = -90f
        entries.forEachIndexed { i, e ->
            val sweep = 360f * e.value / total * progress
            paint.color = e.color ?: config.palette.seriesColors[i % config.palette.seriesColors.size]
            c.drawArc(bounds, start, sweep, true, paint)
            start += sweep
        }
        if (donut) {
            paint.color = config.palette.background
            c.drawCircle(bounds.centerX(), bounds.centerY(), bounds.width() * .27f, paint)
            paint.color = config.palette.text; paint.textAlign = Paint.Align.CENTER; paint.textSize = dp(15f)
            c.drawText(total.toInt().toString(), bounds.centerX(), bounds.centerY() + dp(5f), paint)
        }
    }

    private fun drawLegend(c: Canvas) {
        val items = series.flatMap { s -> s.entries.map { it.label to (it.color ?: s.color) } }
        if (items.isEmpty()) return
        val y = height - paddingBottom - dp(14f)
        paint.textSize = dp(12f); paint.textAlign = Paint.Align.LEFT
        var x = paddingLeft + dp(12f)
        items.take(5).forEach { (label, color) ->
            paint.color = color; c.drawCircle(x, y - dp(4f), dp(4f), paint)
            paint.color = config.palette.mutedText
            val text = label.take(16)
            c.drawText(text, x + dp(9f), y, paint)
            x += dp(22f) + paint.measureText(text) + dp(16f)
            if (x > width - dp(60f)) return
        }
    }

    private fun drawTooltip(c: Canvas, key: Pair<Int, Int>) {
        val entry = series.getOrNull(key.first)?.entries?.getOrNull(key.second) ?: return
        val text = "${entry.label}: ${entry.value}"
        paint.textSize = dp(13f); paint.color = config.palette.text
        val w = paint.measureText(text) + dp(20f); val h = dp(34f)
        val x = (width / 2f - w / 2f).coerceIn(dp(4f), width - w - dp(4f))
        val y = dp(8f)
        paint.color = config.palette.background; c.drawRoundRect(x, y, x + w, y + h, dp(8f), dp(8f), paint)
        paint.color = config.palette.text; c.drawText(text, x + dp(10f), y + dp(22f), paint)
    }

    private fun drawEmpty(c: Canvas) {
        paint.color = config.palette.mutedText; paint.textSize = dp(14f); paint.textAlign = Paint.Align.CENTER
        c.drawText(config.emptyMessage, width / 2f, height / 2f, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP && config.type == ChartType.LINE) {
            val r = chartRect()
            var best: Pair<Int, Int>? = null; var distance = Float.MAX_VALUE
            series.forEachIndexed { si, s ->
                val n = s.entries.size
                s.entries.forEachIndexed { i, e ->
                    val x = if (n == 1) r.centerX() else r.left + r.width() * i / (n - 1)
                    val max = (series.flatMap { it.entries }.maxOfOrNull { it.value } ?: 1f).coerceAtLeast(1f)
                    val y = r.bottom - e.value / max * r.height()
                    val d = hypot(event.x - x, event.y - y)
                    if (d < distance) { distance = d; best = si to i }
                }
            }
            selected = best.takeIf { distance < dp(32f) }
            invalidate(); performClick(); return true
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }
    private fun dp(v: Float): Float = v * resources.displayMetrics.density
}