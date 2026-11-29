package com.vanellye.eria.lotus

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import kotlin.math.min

/** Canvas renderer for the layered, 4D-inspired emoji treatment. */
class LotusEmoji4DPreviewView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT
    }
    private var design: LotusEmoji4D? = null

    fun show(value: LotusEmoji4D) {
        design = value
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val item = design ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val colors = LotusEmoji4DEngine.palettes()[item.palette]
        canvas.drawColor(Color.rgb(25, 20, 39))

        paint.shader = RadialGradient(
            cx, cy, min(w, h) * 0.48f,
            intArrayOf(Color.parseColor(colors[0]), Color.TRANSPARENT),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, min(w, h) * 0.48f, paint)
        paint.shader = null

        val textSize = min(w * 0.48f, h * 0.58f)
        paint.textSize = textSize
        val baseline = cy - (paint.ascent() + paint.descent()) / 2f
        val phaseAngle = item.phase * 90f

        // The stacked offsets create visible parallax/depth when the preview is viewed.
        for (layer in item.depthLayers downTo 1) {
            val t = layer.toFloat() / item.depthLayers
            val color = Color.parseColor(colors[(layer - 1) % colors.size])
            paint.color = color
            paint.alpha = (36 + (1f - t) * 105).toInt().coerceIn(36, 141)
            val angle = Math.toRadians((phaseAngle + layer * 31f).toDouble())
            val dx = kotlin.math.cos(angle).toFloat() * layer * 2.1f
            val dy = kotlin.math.sin(angle).toFloat() * layer * 1.6f
            canvas.drawText(item.seed, cx + dx, baseline + dy, paint)
        }

        paint.color = Color.WHITE
        paint.alpha = 255
        paint.textSize = textSize
        paint.setShadowLayer(14f, 0f, 5f, Color.parseColor(colors[1]))
        canvas.drawText(item.seed, cx, baseline, paint)
        paint.clearShadowLayer()
        paint.alpha = 255
    }
}
