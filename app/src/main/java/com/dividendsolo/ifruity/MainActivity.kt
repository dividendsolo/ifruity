package com.dividendsolo.ifruity

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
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
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var apps: List<AppInfo> = emptyList()
    private lateinit var wallpaperBg: ImageView
    private lateinit var gridAdapter: AppAdapter

    private val clockFmt = SimpleDateFormat("h:mm a", Locale.getDefault())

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

        val home = findViewById<LinearLayout>(R.id.home)
        home.setPadding(home.paddingLeft, (14 * resources.displayMetrics.density).toInt(), home.paddingRight, home.paddingBottom)
        hideStatusBar()

        val prefs = getSharedPreferences("ifruity", MODE_PRIVATE)
        applyWallpaper(prefs.getInt("wallpaper", 0))

        apps = AppRepository.loadApps(this)
        val iconPx = (58 * resources.displayMetrics.density).toInt()
        gridAdapter = AppAdapter(apps, iconPx, { app -> setHighlight(app.label) }, { app -> launch(app) })
        val grid = findViewById<RecyclerView>(R.id.grid)
        grid.layoutManager = GridLayoutManager(this, 4)
        grid.adapter = gridAdapter
        if (apps.isNotEmpty()) setHighlight(apps.first().label)

        findViewById<ImageButton>(R.id.drawer_btn).setOnClickListener {
            showSheet(AppRepository.loadApps(this), getString(R.string.app_drawer))
        }
        findViewById<ImageButton>(R.id.settings_btn).setOnClickListener {
            showSheet(emptyList(), getString(R.string.settings))
        }

        NotificationStore.onChange = { updateReminders() }
        updateReminders()
        updateClock()
    }

    private fun hideStatusBar() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val c = WindowInsetsControllerCompat(window, window.decorView)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        c.hide(WindowInsetsCompat.Type.statusBars())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideStatusBar()
    }

    override fun onResume() {
        super.onResume()
        hideStatusBar()
        val root = findViewById<View>(R.id.root)
        root.removeCallbacks(ticker)
        root.post(ticker)
        if (!isDefaultLauncher()) {
            root.postDelayed({ promptDefault() }, 800)
        }
    }

    override fun onPause() {
        super.onPause()
        findViewById<View>(R.id.root).removeCallbacks(ticker)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (NotificationStore.onChange != null) NotificationStore.onChange = null
    }

    private fun setHighlight(label: String) {
        findViewById<TextView>(R.id.highlight).text = label
    }

    private fun updateReminders() {
        val total = NotificationStore.total()
        findViewById<TextView>(R.id.notif_count).text = when (total) {
            0 -> "No new ${getString(R.string.notifications)}"
            1 -> "1 notification"
            else -> "$total ${getString(R.string.notifications)}"
        }
        gridAdapter.notifyDataSetChanged()
    }

    private fun updateClock() {
        val now = Calendar.getInstance()
        val text = clockFmt.format(now.time).replace("AM", "am").replace("PM", "pm")
        findViewById<TextView>(R.id.clock).text = text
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
        val wpx = 720
        val hpx = 1440
        val bmp = Bitmap.createBitmap(wpx, hpx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (w.name == "iFruit Teal") {
            renderIFruitTeal(c, wpx, hpx)
            return bmp
        }
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, hpx.toFloat(), w.top, w.bottom, Shader.TileMode.CLAMP)
            isAntiAlias = true
        }
        c.drawRect(0f, 0f, wpx.toFloat(), hpx.toFloat(), bg)

        val p = Paint().apply { isAntiAlias = true }
        val dots = listOf(
            Triple(0.18f, 0.16f, 0.55f), Triple(0.85f, 0.12f, 0.45f), Triple(0.55f, 0.48f, 0.7f),
            Triple(0.12f, 0.78f, 0.5f), Triple(0.88f, 0.72f, 0.6f), Triple(0.5f, 0.98f, 0.55f)
        )
        for ((i, d) in dots.withIndex()) {
            val col = w.dots[i % w.dots.size]
            val cx = wpx * d.first
            val cy = hpx * d.second
            val r = wpx * d.third
            p.shader = RadialGradient(cx, cy, r,
                Color.argb(140, Color.red(col), Color.green(col), Color.blue(col)),
                Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, r, p)
        }

        if (w.arcs) {
            p.shader = null
            p.style = Paint.Style.STROKE
            p.strokeWidth = 5f
            p.color = Color.argb(85, 255, 255, 255)
            val oval = RectF(-wpx * 0.7f, hpx * 0.30f, wpx * 1.7f, hpx * 1.25f)
            c.drawArc(oval, 200f, 120f, false, p)
            p.color = Color.argb(35, 255, 255, 255)
            p.strokeWidth = 2f
            val oval2 = RectF(-wpx * 0.4f, hpx * 0.42f, wpx * 1.5f, hpx * 1.3f)
            c.drawArc(oval2, 195f, 110f, false, p)
            p.style = Paint.Style.FILL
        }
        return bmp
    }

    private fun renderIFruitTeal(c: Canvas, wpx: Int, hpx: Int) {
        val colors = intArrayOf(
            0xFF8B8FB8.toInt(), 0xFF5A7E9C.toInt(), 0xFF2E8E95.toInt(),
            0xFF2A7387.toInt(), 0xFF1E4E5A.toInt(), 0xFF15323C.toInt()
        )
        val positions = floatArrayOf(0f, 0.18f, 0.40f, 0.62f, 0.82f, 1f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, hpx.toFloat(), colors, positions, Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, wpx.toFloat(), hpx.toFloat(), bg)

        fun blob(fx: Float, fy: Float, fr: Float, col: Int, alpha: Int) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.shader = RadialGradient(wpx * fx, hpx * fy, wpx * fr,
                Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col)),
                Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawCircle(wpx * fx, hpx * fy, wpx * fr, p)
        }
        blob(0.82f, 0.06f, 0.55f, 0xFFC9B8E8.toInt(), 130)
        blob(0.12f, 0.10f, 0.45f, 0xFF8FB6E0.toInt(), 90)
        blob(0.08f, 0.52f, 0.50f, 0xFF4FD6C8.toInt(), 110)
        blob(0.50f, 0.66f, 0.55f, 0xFF39B8A0.toInt(), 80)
        blob(0.92f, 0.44f, 0.50f, 0xFF2F7FB8.toInt(), 90)
        blob(0.50f, 1.02f, 0.70f, 0xFF0E2C36.toInt(), 170)

        val soft = { alpha: Int, width: Float, blur: Float ->
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = width * wpx
                color = Color.argb(alpha, 250, 255, 255)
                maskFilter = BlurMaskFilter(blur * wpx, BlurMaskFilter.Blur.NORMAL)
                strokeCap = Paint.Cap.ROUND
            }
        }

        val sky1 = Path().apply {
            moveTo(-0.15f * wpx, 0.20f * hpx)
            cubicTo(0.20f * wpx, 0.10f * hpx, 0.55f * wpx, 0.06f * hpx, 0.95f * wpx, -0.04f * hpx)
        }
        c.drawPath(sky1, soft(65, 0.14f, 0.07f))

        val sky2 = Path().apply {
            moveTo(0.05f * wpx, 0.26f * hpx)
            cubicTo(0.35f * wpx, 0.18f * hpx, 0.70f * wpx, 0.12f * hpx, 1.05f * wpx, 0.02f * hpx)
        }
        c.drawPath(sky2, soft(50, 0.07f, 0.05f))

        val shore = Path().apply {
            moveTo(0.30f * wpx, 0.93f * hpx)
            cubicTo(0.50f * wpx, 0.80f * hpx, 0.72f * wpx, 0.68f * hpx, 1.08f * wpx, 0.56f * hpx)
        }
        c.drawPath(shore, soft(95, 0.11f, 0.06f))
        c.drawPath(shore, soft(120, 0.035f, 0.02f))

        val shore2 = Path().apply {
            moveTo(0.42f * wpx, 1.02f * hpx)
            cubicTo(0.62f * wpx, 0.90f * hpx, 0.85f * wpx, 0.80f * hpx, 1.10f * wpx, 0.70f * hpx)
        }
        c.drawPath(shore2, soft(60, 0.09f, 0.055f))

        val arcP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.010f * wpx
            color = Color.argb(210, 250, 255, 255)
            maskFilter = BlurMaskFilter(0.004f * wpx, BlurMaskFilter.Blur.NORMAL)
            strokeCap = Paint.Cap.ROUND
        }
        val cx = -2.0f * wpx
        val cy = 0.296f * hpx
        val r = 2.55f * wpx
        c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 0f, 38f, false, arcP)
    }

    private fun showSheet(list: List<AppInfo>, title: String) {
        val root = findViewById<FrameLayout>(R.id.root)
        dismissSheet()
        val v = layoutInflater.inflate(R.layout.sheet_drawer, root, false)
        v.findViewById<TextView>(R.id.sheet_title).text = title
        val sheetGrid = v.findViewById<RecyclerView>(R.id.sheet_grid)

        if (title == getString(R.string.settings)) {
            sheetGrid.layoutManager = GridLayoutManager(this, 1)
            val rows = listOf(
                getString(R.string.wallpaper_title),
                getString(R.string.notification_access),
                getString(R.string.ringtone_title)
            )
            val adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                    val row = LinearLayout(parent.context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        setPadding(48, 56, 48, 56)
                        layoutParams = RecyclerView.LayoutParams(
                            RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT)
                        setBackgroundColor(Color.parseColor("#1AFFFFFF"))
                    }
                    val tv = TextView(parent.context).apply {
                        setTextColor(Color.WHITE); textSize = 17f
                    }
                    row.addView(tv)
                    return object : RecyclerView.ViewHolder(row) { }
                }
                override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                    val tv = (holder.itemView as LinearLayout).getChildAt(0) as TextView
                    tv.text = rows[position]
                    holder.itemView.setOnClickListener {
                        when (position) {
                            0 -> {
                                val prefs = getSharedPreferences("ifruity", MODE_PRIVATE)
                                val next = (prefs.getInt("wallpaper", 0) + 1) % Wallpapers.all.size
                                applyWallpaper(next)
                                Toast.makeText(this@MainActivity, Wallpapers.all[next].name, Toast.LENGTH_SHORT).show()
                                dismissSheet()
                            }
                            1 -> {
                                dismissSheet()
                                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            }
                            else -> Toast.makeText(this@MainActivity, "Coming soon", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                override fun getItemCount() = rows.size
            }
            sheetGrid.adapter = adapter
        } else {
            sheetGrid.layoutManager = GridLayoutManager(this, 4)
            val iconPx = (58 * resources.displayMetrics.density).toInt()
            sheetGrid.adapter = AppAdapter(list, iconPx, { app -> setHighlight(app.label) }, { app -> dismissSheet(); launch(app) })
        }

        val dim = View(this).apply { setBackgroundColor(Color.parseColor("#33000000")); setOnClickListener { dismissSheet() } }
        root.addView(dim, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.addView(v, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
        v.setOnClickListener { dismissSheet() }
    }

    private fun dismissSheet() {
        val root = findViewById<FrameLayout>(R.id.root)
        while (root.childCount > 3) root.removeViewAt(root.childCount - 1)
    }
}
