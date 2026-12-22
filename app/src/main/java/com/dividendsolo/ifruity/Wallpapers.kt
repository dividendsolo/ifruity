package com.dividendsolo.ifruity

import android.graphics.Color

data class Wallpaper(val name: String, val top: Int, val bottom: Int, val dots: List<Pair<Int, Int>>)

object Wallpapers {
    val all = listOf(
        Wallpaper("Palm Dusk", Color.parseColor("#2A1A4A"), Color.parseColor("#0E1526"), listOf(
            Color.parseColor("#F0A35C") to 0, Color.parseColor("#E86A7A") to 0, Color.parseColor("#7A5CC8") to 0)),
        Wallpaper("Neon Coast", Color.parseColor("#0B2A3A"), Color.parseColor("#07121E"), listOf(
            Color.parseColor("#3AD6C9") to 0, Color.parseColor("#F06292") to 0, Color.parseColor("#FFD54F") to 0)),
        Wallpaper("Rose Bokeh", Color.parseColor("#3A1420"), Color.parseColor("#12060C"), listOf(
            Color.parseColor("#FF6F91") to 0, Color.parseColor("#FF9671") to 0, Color.parseColor("#FFC75F") to 0)),
        Wallpaper("Livid Circles", Color.parseColor("#1B2440"), Color.parseColor("#080B14"), listOf(
            Color.parseColor("#6C8CFF") to 0, Color.parseColor("#A06CFF") to 0, Color.parseColor("#40E0D0") to 0)),
        Wallpaper("Midnight Palm", Color.parseColor("#0F2C22"), Color.parseColor("#050C09"), listOf(
            Color.parseColor("#4FD68A") to 0, Color.parseColor("#E0C068") to 0, Color.parseColor("#40A0C0") to 0))
    )
}
