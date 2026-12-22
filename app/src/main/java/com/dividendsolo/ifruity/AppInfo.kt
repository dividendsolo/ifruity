package com.dividendsolo.ifruity

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import java.util.concurrent.ConcurrentHashMap

data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable?,
    val key: String,
    val color: Int,
    val storeUrl: String? = null,
    val letter: String? = null,
    /** Finished round artwork that replaces the app's own icon on the home screen. */
    val art: Int? = null,
    /** Which home-screen slot this entry represents (WhatUp, ScooterBros, ...). */
    val slotId: String? = null
)

object AppRepository {
    private val packages = ConcurrentHashMap<String, Boolean>()

    fun loadApps(context: Context): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        val seen = HashSet<String>()
        val out = ArrayList<AppInfo>(resolved.size)
        packages.clear()
        for (ri in resolved) {
            val pkg = ri.activityInfo.packageName
            val act = ri.activityInfo.name
            if (pkg == context.packageName) continue
            val key = "$pkg/$act"
            if (!seen.add(key)) continue
            packages[pkg] = true
            val label = ri.loadLabel(pm).toString()
            val icon = ri.loadIcon(pm)
            out.add(AppInfo(label, pkg, act, icon, key, IconFactory.colorFor(pkg)))
        }
        NotificationStore.setKnown(out.map { it.packageName })
        return out.sortedBy { it.label.lowercase() }
    }

    fun toBitmap(d: Drawable, size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val old = d.bounds
        d.setBounds(0, 0, size, size)
        d.draw(canvas)
        d.bounds = old
        return bmp
    }
}
