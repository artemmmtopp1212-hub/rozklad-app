package com.rozklad.widget

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.view.animation.OvershootInterpolator
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

object CustomDialog {

    private fun manrope(context: Context, weight: Int): Typeface {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Typeface.Builder(context.assets, "fonts/Inter.ttf")
                    .setFontVariationSettings("'wght' $weight")
                    .build()
            } else {
                Typeface.createFromAsset(context.assets, "fonts/Inter.ttf")
            }
        } catch (_: Exception) {
            Typeface.create("sans-serif", Typeface.BOLD)
        }
    }

    private fun glassBg(color: Int, radius: Float, strokeAlpha: Int = 40): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            setStroke(2, Color.argb(strokeAlpha, 255, 255, 255))
        }
    }

    fun showMessage(
        context: Context,
        title: String,
        message: String,
        positiveText: String,
        negativeText: String? = null,
        onNegative: (() -> Unit)? = null,
        onPositive: () -> Unit
    ) {
        val theme = ThemeStore.getTheme(context)
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val bold = manrope(context, 800)
        val med = manrope(context, 700)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBg(theme.cardColor, 48f, 45)
            setPadding(44, 40, 44, 36)
        }

        val titleTv = TextView(context).apply {
            text = title
            textSize = 18f
            typeface = bold
            setTextColor(Color.WHITE)
        }

        val msgTv = TextView(context).apply {
            text = message
            textSize = 14f
            typeface = med
            setTextColor(Color.parseColor("#AEAEB2"))
            setPadding(0, 14, 0, 28)
        }

        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }

        if (negativeText != null) {
            val negBtn = Button(context).apply {
                text = negativeText
                isAllCaps = false
                textSize = 13f
                typeface = bold
                setTextColor(Color.parseColor("#8E8E93"))
                background = glassBg(Color.argb(18, 255, 255, 255), 999f, 25)
                setPadding(28, 12, 28, 12)
                setOnClickListener {
                    dialog.dismiss()
                    onNegative?.invoke()
                }
            }
            btnRow.addView(negBtn)
        }

        val posBtn = Button(context).apply {
            text = positiveText
            isAllCaps = false
            textSize = 13f
            typeface = bold
            setTextColor(Color.WHITE)
            background = glassBg(Color.argb(48, 255, 255, 255), 999f, 60)
            setPadding(32, 12, 32, 12)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = 16 }
            setOnClickListener {
                dialog.dismiss()
                onPositive()
            }
        }
        btnRow.addView(posBtn)

        root.addView(titleTv)
        root.addView(msgTv)
        root.addView(btnRow)

        dialog.setContentView(root)
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.86).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        root.scaleX = 0.88f
        root.scaleY = 0.88f
        root.alpha = 0f
        dialog.show()
        root.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(220)
            .setInterpolator(OvershootInterpolator(1.1f)).start()
    }

    fun showListPicker(
        context: Context,
        title: String,
        items: List<String>,
        selectedIndex: Int,
        onSelect: (Int) -> Unit
    ) {
        val theme = ThemeStore.getTheme(context)
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val bold = manrope(context, 800)
        val med = manrope(context, 700)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = glassBg(theme.cardColor, 48f, 45)
            setPadding(36, 36, 36, 28)
        }

        val titleTv = TextView(context).apply {
            text = title
            textSize = 18f
            typeface = bold
            setTextColor(Color.WHITE)
            setPadding(8, 0, 8, 18)
        }
        root.addView(titleTv)

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (context.resources.displayMetrics.heightPixels * 0.5).toInt()
            )
        }
        val listCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        items.forEachIndexed { idx, label ->
            val isSel = idx == selectedIndex
            val row = TextView(context).apply {
                text = if (isSel) "✓  $label" else "    $label"
                textSize = 14f
                typeface = if (isSel) bold else med
                setTextColor(if (isSel) Color.WHITE else Color.parseColor("#AEAEB2"))
                setPadding(28, 22, 28, 22)
                background = if (isSel) glassBg(Color.argb(38, 255, 255, 255), 24f, 50)
                else glassBg(Color.argb(12, 255, 255, 255), 24f, 18)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 10 }
                setOnClickListener {
                    dialog.dismiss()
                    onSelect(idx)
                }
            }
            listCol.addView(row)
        }

        scroll.addView(listCol)
        root.addView(scroll)

        val closeBtn = Button(context).apply {
            text = "✕ Закрити"
            isAllCaps = false
            textSize = 13f
            typeface = bold
            setTextColor(Color.parseColor("#8E8E93"))
            background = glassBg(Color.argb(14, 255, 255, 255), 999f, 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 16 }
            setOnClickListener { dialog.dismiss() }
        }
        root.addView(closeBtn)

        dialog.setContentView(root)
        dialog.window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.86).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        root.scaleX = 0.88f
        root.scaleY = 0.88f
        root.alpha = 0f
        dialog.show()
        root.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(220)
            .setInterpolator(OvershootInterpolator(1.1f)).start()
    }
}
