package com.ady.antisnoring.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class SpectrumView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var data: FloatArray = FloatArray(0)
    private var maxValue = 1f

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6200EE")
        style = Paint.Style.FILL
    }

    private val backgroundPaint = Paint().apply {
        color = Color.parseColor("#F5F5F5")
        style = Paint.Style.FILL
    }

    fun setData(magnitudes: FloatArray) {
        data = magnitudes
        maxValue = if (magnitudes.isNotEmpty()) magnitudes.max().coerceAtLeast(1f) else 1f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)
        if (data.isEmpty()) return

        val displayBins = minOf(data.size, 256)
        val barWidth = width.toFloat() / displayBins
        val barGap = (barWidth * 0.15f).coerceAtLeast(1f)

        for (i in 0 until displayBins) {
            val magnitude = data[i]
            val barHeight = (magnitude / maxValue) * height
            val left = i * barWidth + barGap / 2
            val right = left + barWidth - barGap
            val top = height - barHeight
            canvas.drawRect(left, top, right, height.toFloat(), barPaint)
        }
    }
}
