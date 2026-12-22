package com.dividendsolo.ifruity

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable

data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable,
    val key: String
)

object AppRepository {
    fun loadApps(context: Context): List<AppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        val seen = HashSet<String>()
        val out = ArrayList<AppInfo>(resolved.size)
        for (ri in resolved) {
            val pkg = ri.activityInfo.packageName
            val act = ri.activityInfo.name
            if (pkg == context.packageName) continue
            val key = "$pkg/$act"
            if (!seen.add(key)) continue
            val label = ri.loadLabel(pm).toString()
            val icon = ri.loadIcon(pm)
            out.add(AppInfo(label, pkg, act, icon, key))
        }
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
