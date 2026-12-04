package com.rozklad.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin
import kotlin.random.Random

class SnowView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private data class Flake(
        var x: Float,
        var y: Float,
        val r: Float,
        val vy: Float,
        val vx: Float,
        val alpha: Int,
        var phase: Float
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private var flakes: List<Flake> = emptyList()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        flakes = List(55) {
            Flake(
                x = Random.nextFloat() * w,
                y = Random.nextFloat() * h,
                r = Random.nextFloat() * 3.5f + 1.5f,
                vy = Random.nextFloat() * 1.6f + 0.7f,
                vx = (Random.nextFloat() - 0.5f) * 0.8f,
                alpha = Random.nextInt(55, 165),
                phase = Random.nextFloat() * 6.28f
            )
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        for (f in flakes) {
            f.phase += 0.03f
            f.x += f.vx + sin(f.phase) * 0.45f
            f.y += f.vy

            if (f.y > h + 6f) {
                f.y = -6f
                f.x = Random.nextFloat() * w
            }
            if (f.x > w + 6f) f.x = -6f
            if (f.x < -6f) f.x = w + 6f

            paint.alpha = f.alpha
            canvas.drawCircle(f.x, f.y, f.r, paint)
        }
        postInvalidateOnAnimation()
    }
}
