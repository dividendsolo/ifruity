package com.dividendsolo.ifruity

import android.graphics.Color

data class Wallpaper(val name: String, val top: Int, val bottom: Int, val dots: List<Int>, val arcs: Boolean = true)

object Wallpapers {
    val all = listOf(
        Wallpaper("iFruit Teal", Color.parseColor("#3E8E8A"), Color.parseColor("#0F2F3C"), listOf(
            Color.parseColor("#6FD3C7"), Color.parseColor("#2A6E8F"), Color.parseColor("#BFE8E0"))),
        Wallpaper("Palm Dusk", Color.parseColor("#2A1A4A"), Color.parseColor("#0E1526"), listOf(
            Color.parseColor("#F0A35C"), Color.parseColor("#E86A7A"), Color.parseColor("#7A5CC8"))),
        Wallpaper("Neon Coast", Color.parseColor("#0B2A3A"), Color.parseColor("#07121E"), listOf(
            Color.parseColor("#3AD6C9"), Color.parseColor("#F06292"), Color.parseColor("#FFD54F"))),
        Wallpaper("Rose Bokeh", Color.parseColor("#3A1420"), Color.parseColor("#12060C"), listOf(
            Color.parseColor("#FF6F91"), Color.parseColor("#FF9671"), Color.parseColor("#FFC75F"))),
        Wallpaper("Livid Circles", Color.parseColor("#1B2440"), Color.parseColor("#080B14"), listOf(
            Color.parseColor("#6C8CFF"), Color.parseColor("#A06CFF"), Color.parseColor("#40E0D0"))),
        Wallpaper("Midnight Palm", Color.parseColor("#0F2C22"), Color.parseColor("#050C09"), listOf(
            Color.parseColor("#4FD68A"), Color.parseColor("#E0C068"), Color.parseColor("#40A0C0")))
    )
}
