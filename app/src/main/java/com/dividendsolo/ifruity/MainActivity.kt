package com.dividendsolo.ifruity

import android.app.WallpaperManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var apps: List<AppInfo> = emptyList()
    private var sheet: View? = null
    private lateinit var wallpaperBg: ImageView

    private val clockFmt = SimpleDateFormat("h:mm", Locale.getDefault())
    private val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

    private val ticker = object : Runnable {
        override fun run() {
            updateClock()
            findViewById<View>(R.id.root).postDelayed(this, 15_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        setContentView(R.layout.activity_main)

        wallpaperBg = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }
        val root = findViewById<FrameLayout>(R.id.root)
        root.addView(wallpaperBg, 0)

        val prefs = getSharedPreferences("ifruity", MODE_PRIVATE)
        applyWallpaper(prefs.getInt("wallpaper", 0))

        val grid = findViewById<RecyclerView>(R.id.grid)
        grid.layoutManager = GridLayoutManager(this, 4)
        apps = AppRepository.loadApps(this)
        grid.adapter = AppAdapter(apps) { app, _ -> launch(app) }

        findViewById<ImageButton>(R.id.drawer_btn).setOnClickListener { showSheet(AppRepository.loadApps(this), getString(R.string.app_drawer)) }
        findViewById<ImageButton>(R.id.settings_btn).setOnClickListener { showSheet(emptyList(), getString(R.string.settings)) }

        val badge = findViewById<TextView>(R.id.notif_badge)
        badge.text = apps.size.toString()
        findViewById<TextView>(R.id.notif_count).text =
            "${apps.size} ${getString(R.string.notifications)}"

        updateClock()
    }

    override fun onResume() {
        super.onResume()
        val root = findViewById<View>(R.id.root)
        root.removeCallbacks(ticker)
        root.post(ticker)
        val defaultHome = isDefaultLauncher()
        if (!defaultHome) {
            root.postDelayed({ promptDefault() }, 800)
        }
    }

    override fun onPause() {
        super.onPause()
        findViewById<View>(R.id.root).removeCallbacks(ticker)
    }

    private fun updateClock() {
        val now = Calendar.getInstance()
        findViewById<TextView>(R.id.clock).text = clockFmt.format(now.time)
        findViewById<TextView>(R.id.date).text = dateFmt.format(now.time)
        findViewById<TextView>(R.id.temp).text = (62 + (now.get(Calendar.HOUR_OF_DAY) % 9)).toString() + "°"
    }

    private fun isDefaultLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val ri = packageManager.resolveActivity(intent, 0) ?: return false
        return ri.activityInfo.packageName == packageName
    }

    private fun promptDefault() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                return
            } catch (_: Exception) {}
        }
        Toast.makeText(this, R.string.set_as_default, Toast.LENGTH_LONG).show()
    }

    private fun launch(app: AppInfo) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(app.packageName, app.activityName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Couldn't open ${app.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyWallpaper(index: Int) {
        val idx = index.coerceIn(0, Wallpapers.all.size - 1)
        getSharedPreferences("ifruity", MODE_PRIVATE).edit().putInt("wallpaper", idx).apply()
        wallpaperBg.setImageBitmap(renderWallpaper(Wallpapers.all[idx]))
    }

    private fun renderWallpaper(w: Wallpaper): Bitmap {
        val size = 720
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, size.toFloat(), w.top, w.bottom, Shader.TileMode.CLAMP)
            isAntiAlias = true
        }
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bg)

        val p = Paint().apply { isAntiAlias = true }
        val dots = listOf(
            Triple(0.2f, 0.2f, 0.5f), Triple(0.8f, 0.15f, 0.4f), Triple(0.5f, 0.5f, 0.6f),
            Triple(0.15f, 0.8f, 0.45f), Triple(0.85f, 0.78f, 0.55f), Triple(0.5f, 0.95f, 0.5f)
        )
        for ((i, d) in dots.withIndex()) {
            val col: Int = w.dots[i % w.dots.size].first
            val cx = size * d.first
            val cy = size * d.second
            val r = size * d.third
            p.shader = RadialGradient(cx, cy, r, Color.argb(150, Color.red(col), Color.green(col), Color.blue(col)),
                Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, r, p)
        }
        return bmp
    }

    private fun showSheet(list: List<AppInfo>, title: String) {
        sheet?.let { findViewById<FrameLayout>(R.id.root).removeView(it) }
        val v = layoutInflater.inflate(R.layout.sheet_drawer, findViewById(R.id.root), false)
        v.findViewById<TextView>(R.id.sheet_title).text = title
        val sheetGrid = v.findViewById<RecyclerView>(R.id.sheet_grid)

        if (title == getString(R.string.settings)) {
            sheetGrid.layoutManager = GridLayoutManager(this, 1)
            val rows = listOf(getString(R.string.wallpaper_title), getString(R.string.ringtone_title), getString(R.string.app_name))
            val adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                    val row = LinearLayout(parent.context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        setPadding(24, 28, 24, 28)
                        layoutParams = RecyclerView.LayoutParams(
                            RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT)
                        setBackgroundColor(Color.parseColor("#22FFFFFF"))
                    }
                    val tv = TextView(parent.context).apply {
                        setTextColor(Color.WHITE); textSize = 17f
                    }
                    row.addView(tv)
                    return object : RecyclerView.ViewHolder(row) { val t = tv }
                }
                override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                    val tv = (holder.itemView as LinearLayout).getChildAt(0) as TextView
                    tv.text = rows[position]
                    holder.itemView.setOnClickListener {
                        if (position == 0) {
                            val prefs = getSharedPreferences("ifruity", MODE_PRIVATE)
                            val next = (prefs.getInt("wallpaper", 0) + 1) % Wallpapers.all.size
                            applyWallpaper(next)
                            Toast.makeText(this@MainActivity, Wallpapers.all[next].name, Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this@MainActivity, "Coming soon", Toast.LENGTH_SHORT).show()
                        }
                        dismissSheet()
                    }
                }
                override fun getItemCount() = rows.size
            }
            sheetGrid.adapter = adapter
        } else {
            sheetGrid.layoutManager = GridLayoutManager(this, 4)
            sheetGrid.adapter = AppAdapter(list) { app, _ -> dismissSheet(); launch(app) }
        }

        val dim = View(this).apply { setBackgroundColor(Color.parseColor("#66000000")); setOnClickListener { dismissSheet() } }
        val lp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        findViewById<FrameLayout>(R.id.root).addView(dim, lp)
        val lpS = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM)
        findViewById<FrameLayout>(R.id.root).addView(v, lpS)
        v.setOnClickListener { dismissSheet() }
    }

    private fun dismissSheet() {
        val root = findViewById<FrameLayout>(R.id.root)
        while (root.childCount > 3) root.removeViewAt(root.childCount - 1)
    }
}
