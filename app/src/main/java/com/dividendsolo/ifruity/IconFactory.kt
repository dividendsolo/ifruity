package com.dividendsolo.ifruity

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

object IconFactory {
    val palette = intArrayOf(
        0xFF2E7BD6.toInt(), 0xFF1FA6A0.toInt(), 0xFFD9443C.toInt(), 0xFF2FA35C.toInt(),
        0xFF7A4FD0.toInt(), 0xFFE08A2E.toInt(), 0xFF2BAFD0.toInt(), 0xFFD6538A.toInt(),
        0xFF2B3A55.toInt(), 0xFFE0B32E.toInt()
    )

    fun colorFor(key: String): Int {
        var h = 0
        for (c in key) h = h * 31 + c.code
        return palette[Math.floorMod(h, palette.size)]
    }

    fun circle(label: String, color: Int, size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(size * 0.35f, size * 0.3f, size * 0.85f,
            lighten(color, 0.18f), color, Shader.TileMode.CLAMP)
        c.drawCircle(size / 2f, size / 2f, size / 2f - 1f, p)

        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeWidth = size * 0.025f
        p.color = Color.argb(70, 255, 255, 255)
        c.drawCircle(size / 2f, size / 2f, size / 2f - size * 0.02f, p)
        p.style = Paint.Style.FILL

        val letter = label.trim().take(1).uppercase()
        p.color = Color.WHITE
        p.textAlign = Paint.Align.CENTER
        p.textSize = size * 0.46f
        p.isFakeBoldText = true
        val y = size / 2f - (p.descent() + p.ascent()) / 2f
        c.drawText(letter, size / 2f, y, p)
        return bmp
    }

    fun iconCircle(icon: Drawable?, color: Int, size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(size * 0.35f, size * 0.3f, size * 0.85f,
            lighten(color, 0.18f), color, Shader.TileMode.CLAMP)
        c.drawCircle(size / 2f, size / 2f, size / 2f - 1f, p)
        p.shader = null

        if (icon != null) {
            val inner = (size * 0.64f).toInt()
            val pad = (size - inner) / 2f
            val tmp = Bitmap.createBitmap(inner, inner, Bitmap.Config.ARGB_8888)
            val tc = Canvas(tmp)
            val old = icon.bounds
            icon.setBounds(0, 0, inner, inner)
            icon.draw(tc)
            icon.bounds = old

            val path = android.graphics.Path()
            val r = inner * 0.30f
            path.addRoundRect(RectF(pad, pad, pad + inner, pad + inner), r, r, android.graphics.Path.Direction.CW)
            c.save()
            c.clipPath(path)
            c.drawBitmap(tmp, pad, pad, null)
            c.restore()
        }

        p.style = Paint.Style.STROKE
        p.strokeWidth = size * 0.03f
        p.color = Color.argb(90, 255, 255, 255)
        c.drawCircle(size / 2f, size / 2f, size / 2f - size * 0.02f, p)
        return bmp
    }

    private fun lighten(color: Int, f: Float): Int {
        val r = (Color.red(color) + (255 - Color.red(color)) * f).toInt().coerceIn(0, 255)
        val g = (Color.green(color) + (255 - Color.green(color)) * f).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) + (255 - Color.blue(color)) * f).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
