package com.vanellye.eria.orchid

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import kotlin.math.min

/**
 * Renders generator-owned vector polylines without relying on installed fonts or Unicode glyph coverage.
 * The inserted text token remains stable and portable; the artwork is rendered by ORCHID itself.
 */
class GeneratedVectorSymbolView(
    context: Context,
    private val strokes: List<List<Pair<Float, Float>>>
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(218, 205, 255)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val side = min(width, height).toFloat() * 0.82f
        val left = (width - side) / 2f
        val top = (height - side) / 2f
        paint.strokeWidth = (side * 0.012f).coerceAtLeast(1.6f)
        strokes.forEach { points ->
            if (points.size < 2) return@forEach
            val path = Path()
            points.forEachIndexed { index, point ->
                val x = left + point.first / 1000f * side
                val y = top + point.second / 1000f * side
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(path, paint)
        }
    }
}
