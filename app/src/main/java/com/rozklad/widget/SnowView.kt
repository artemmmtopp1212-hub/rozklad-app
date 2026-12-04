package com.rozklad.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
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
        var phase: Float,
        var rot: Float,
        val rotSpeed: Float,
        val isCrystal: Boolean
    )

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val crystalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(225, 242, 255)
        style = Paint.Style.STROKE
        strokeWidth = 2f
        strokeCap = Paint.Cap.ROUND
    }

    private var flakes: List<Flake> = emptyList()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) return
        flakes = List(70) { idx ->
            val crystal = idx % 7 == 0
            Flake(
                x = Random.nextFloat() * w,
                y = Random.nextFloat() * h,
                r = if (crystal) Random.nextFloat() * 6f + 6f else Random.nextFloat() * 3.5f + 1.5f,
                vy = if (crystal) Random.nextFloat() * 1.1f + 0.6f else Random.nextFloat() * 1.7f + 0.7f,
                vx = (Random.nextFloat() - 0.5f) * 0.8f,
                alpha = if (crystal) Random.nextInt(90, 175) else Random.nextInt(55, 165),
                phase = Random.nextFloat() * 6.28f,
                rot = Random.nextFloat() * 3.14f,
                rotSpeed = (Random.nextFloat() - 0.5f) * 0.03f,
                isCrystal = crystal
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
            f.rot += f.rotSpeed
            f.x += f.vx + sin(f.phase) * 0.45f
            f.y += f.vy

            if (f.y > h + 8f) {
                f.y = -8f
                f.x = Random.nextFloat() * w
            }
            if (f.x > w + 8f) f.x = -8f
            if (f.x < -8f) f.x = w + 8f

            if (f.isCrystal) {
                crystalPaint.alpha = f.alpha
                for (a in 0 until 3) {
                    val ang = f.rot + a * 1.0472f
                    val dx = cos(ang) * f.r
                    val dy = sin(ang) * f.r
                    canvas.drawLine(f.x - dx, f.y - dy, f.x + dx, f.y + dy, crystalPaint)
                }
            } else {
                dotPaint.alpha = f.alpha
                canvas.drawCircle(f.x, f.y, f.r, dotPaint)
            }
        }
        postInvalidateOnAnimation()
    }
}
