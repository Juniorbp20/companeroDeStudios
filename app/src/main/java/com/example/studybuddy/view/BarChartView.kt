package com.example.studybuddy.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.graphics.Typeface
import android.view.View
import androidx.core.content.ContextCompat
import com.example.studybuddy.R

class BarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class BarData(val label: String, val value: Int)

    private var data: Array<BarData> = emptyArray()
    private val density = resources.displayMetrics.density

    /** Índice de la barra que se resalta (por defecto la última: hoy). */
    var highlightIndex: Int = -1

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chart_bar)
    }
    private val todayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chart_bar_today)
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chart_label)
        textSize = 11 * density
        textAlign = Paint.Align.CENTER
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chart_value)
        textSize = 12 * density
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chart_bar_empty)
    }

    fun setData(newData: Array<BarData>) {
        data = newData
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (data.isEmpty()) return

        val maxValue = (data.maxOfOrNull { it.value } ?: 0).coerceAtLeast(1)
        val chartHeight = height - 28f * density
        val barWidth = width / (data.size * 2f)
        val spacing = width / (data.size.toFloat())

        data.forEachIndexed { index, bar ->
            val centerX = spacing * index + spacing / 2f
            val barHeight = (bar.value.toFloat() / maxValue) * chartHeight
            val top = chartHeight - barHeight

            val rect = RectF(
                centerX - barWidth / 2f,
                top,
                centerX + barWidth / 2f,
                chartHeight
            )
            val highlighted = index == (if (highlightIndex >= 0) highlightIndex else data.lastIndex)
            val radius = 8f * density
            if (bar.value > 0) {
                canvas.drawRoundRect(rect, radius, radius, if (highlighted) todayPaint else barPaint)
            } else {
                // Barra vacía: una píldora baja para que se vea el día.
                val stub = RectF(rect.left, chartHeight - 6f * density, rect.right, chartHeight)
                canvas.drawRoundRect(stub, radius, radius, emptyPaint)
            }

            if (bar.value > 0) {
                canvas.drawText(
                    bar.value.toString(),
                    centerX,
                    top - 6f * density,
                    valuePaint
                )
            }
            canvas.drawText(
                bar.label,
                centerX,
                height - 8f * density,
                textPaint
            )
        }
    }
}