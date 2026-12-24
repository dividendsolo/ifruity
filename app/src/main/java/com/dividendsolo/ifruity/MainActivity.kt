package com.dividendsolo.ifruity

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.text.util.LocalePreferences
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.hypot

class MainActivity : AppCompatActivity() {

    private var apps: List<AppInfo> = emptyList()
    private var homeApps: List<AppInfo> = emptyList()
    private var selectedIndex: Int = 0
    private lateinit var wallpaperBg: ImageView
    private lateinit var gridAdapter: AppAdapter
    private var sheetOpen = false
    private var sheetView: View? = null
    private var dimView: View? = null
    private var touchDownY = 0f

    private val storagePermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) setRingtone()
            else Toast.makeText(this, R.string.ringtone_failed, Toast.LENGTH_LONG).show()
        }

    private val weather by lazy { WeatherSource(this) { updateTemperature() } }

    private val weatherPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) weather.retryNow()
            else if (!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION))
                Toast.makeText(this, R.string.weather_denied, Toast.LENGTH_LONG).show()
        }

    private val clockFmt = SimpleDateFormat("h:mm a", Locale.getDefault())

    private val ticker = object : Runnable {
        override fun run() {
            updateClock()
            weather.refreshIfOld()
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
        val grid = findViewById<RecyclerView>(R.id.grid)
        grid.layoutManager = GridLayoutManager(this, 4)
        reloadHome()

        findViewById<View>(R.id.reminders).setOnClickListener { openNotifications() }
        findViewById<View>(R.id.reminders).setOnLongClickListener {
            showSheet(emptyList(), getString(R.string.settings))
            true
        }

        findViewById<View>(R.id.weather).setOnClickListener { openWeather() }

        NotificationStore.onChange = { updateReminders() }
        updateReminders()
        updateClock()
    }

    private fun reloadHome() {
        apps = AppRepository.loadApps(this)
        homeApps = HomeOrder.arrange(this, apps).take(16)
        val iconPx = (68 * resources.displayMetrics.density).toInt()
        gridAdapter = AppAdapter(homeApps, iconPx, emptySet(),
            { app -> setHighlight(app.label) },
            { app -> launch(app) },
            { app -> openPicker(app) })
        gridAdapter.selectedKey = homeApps.getOrNull(selectedIndex)?.key ?: homeApps.firstOrNull()?.key
        selectedIndex = selectedIndex.coerceIn(0, (homeApps.size - 1).coerceAtLeast(0))
        findViewById<RecyclerView>(R.id.grid).adapter = gridAdapter
        findViewById<View>(R.id.highlight).visibility = if (homeApps.isEmpty()) View.GONE else View.VISIBLE
        if (homeApps.isNotEmpty()) setHighlight(homeApps[selectedIndex].label)
    }

    private fun openPicker(app: AppInfo) {
        val slot = app.slotId ?: return
        showSheet(AppRepository.loadApps(this), "Choose an app for ${app.label}",
            picker = { chosen -> assign(slot, chosen) },
            storeUrl = HomeOrder.storeUrlFor(slot)
                ?: "https://play.google.com/store/search?q=apps&c=apps")
    }

    private fun assign(slotId: String, app: AppInfo) {
        getSharedPreferences("ifruity", MODE_PRIVATE).edit()
            .putString("assign_$slotId", "${app.packageName}|${app.activityName}").apply()
        reloadHome()
    }

    private fun isNotificationAccessGranted(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: ""
        return enabled.contains(packageName)
    }

    private fun openNotifications() {
        val svc = IfruityAccessibilityService.instance
        if (svc != null) {
            if (!isNotificationAccessGranted()) {
                androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle(R.string.notification_access_hint)
                    .setMessage(R.string.notification_access_body)
                    .setPositiveButton(R.string.open_settings) { _, _ ->
                        try {
                            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        } catch (_: Exception) {}
                    }
                    .setNegativeButton(R.string.not_now) { _, _ -> svc.openNotificationShade() }
                    .show()
                return
            }
            svc.openNotificationShade()
        } else {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(R.string.enable_accessibility_hint)
                .setMessage(R.string.enable_accessibility_body)
                .setPositiveButton(R.string.open_accessibility) { _, _ ->
                    try {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    } catch (_: Exception) {}
                }
                .setNeutralButton(R.string.open_app_info) { _, _ ->
                    try {
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse("package:$packageName")))
                    } catch (_: Exception) {}
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        when (ev.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> touchDownY = ev.y
            android.view.MotionEvent.ACTION_UP -> {
                val swipe = touchDownY - ev.y
                if (!sheetOpen && swipe > 140 * resources.displayMetrics.density) {
                    showSheet(AppRepository.loadApps(this), getString(R.string.app_drawer))
                    return true
                }
            }
        }
        return super.dispatchTouchEvent(ev)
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

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && homeApps.isNotEmpty() && sheetOpen == false) {
            val cols = 4
            when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_RIGHT -> { moveSelection(selectedIndex + 1); return true }
                KeyEvent.KEYCODE_DPAD_LEFT -> { moveSelection(selectedIndex - 1); return true }
                KeyEvent.KEYCODE_DPAD_DOWN -> { moveSelection(selectedIndex + cols); return true }
                KeyEvent.KEYCODE_DPAD_UP -> { moveSelection(selectedIndex - cols); return true }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    homeApps.getOrNull(selectedIndex)?.let { launch(it) }
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun moveSelection(index: Int) {
        if (index !in homeApps.indices) return
        selectedIndex = index
        val app = homeApps[index]
        gridAdapter.selectedKey = app.key
        gridAdapter.notifyDataSetChanged()
        setHighlight(app.label)
    }

    override fun onResume() {
        super.onResume()
        hideStatusBar()
        val listener = IfruityNotificationListener.instance
        if (listener != null) {
            listener.refreshNow()
        } else if (isNotificationAccessGranted()) {
            try {
                NotificationListenerService.requestRebind(
                    ComponentName(this, IfruityNotificationListener::class.java))
            } catch (_: Exception) {}
        }
        val root = findViewById<View>(R.id.root)
        root.removeCallbacks(ticker)
        root.post(ticker)
        if (!isDefaultLauncher()) {
            root.postDelayed({ promptDefault() }, 800)
        }
        resumeRingtoneSetup()
    }

    /** Finishes a ringtone change after the settings screen, or offers it once on first run. */
    private fun resumeRingtoneSetup() {
        val prefs = getSharedPreferences("ifruity", MODE_PRIVATE)
        if (prefs.getBoolean("ringtone_pending", false)) {
            prefs.edit().remove("ringtone_pending").apply()
            if (Settings.System.canWrite(this)) setRingtone()
        } else if (isDefaultLauncher() && !prefs.getBoolean("ringtone_offered", false)) {
            prefs.edit().putBoolean("ringtone_offered", true).apply()
            setRingtone()
        }
    }

    /** Makes the bundled sound the phone's call ringtone, asking for any access it still needs. */
    private fun setRingtone() {
        if (!Settings.System.canWrite(this)) {
            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(R.string.ringtone_access_hint)
                .setMessage(R.string.ringtone_access_body)
                .setPositiveButton(R.string.open_settings) { _, _ ->
                    val prefs = getSharedPreferences("ifruity", MODE_PRIVATE)
                    prefs.edit().putBoolean("ringtone_pending", true).apply()
                    try {
                        startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            android.net.Uri.parse("package:$packageName")))
                    } catch (_: Exception) {
                        prefs.edit().remove("ringtone_pending").apply()
                        Toast.makeText(this, R.string.ringtone_failed, Toast.LENGTH_LONG).show()
                    }
                }
                .setNegativeButton(R.string.not_now, null)
                .show()
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }
        val app = applicationContext
        Thread {
            val message = try {
                JasonRingtone.setAsDefault(app)
                R.string.ringtone_set
            } catch (e: Exception) {
                Log.e("iFruity", "Couldn't set ringtone", e)
                R.string.ringtone_failed
            }
            runOnUiThread { Toast.makeText(app, message, Toast.LENGTH_LONG).show() }
        }.start()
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
            0 -> "No ${getString(R.string.notifications)}"
            1 -> "1 notification"
            else -> "$total ${getString(R.string.notifications)}"
        }
        gridAdapter.notifyDataSetChanged()
    }

    private fun updateClock() {
        val now = Calendar.getInstance()
        val text = clockFmt.format(now.time).replace("AM", "am").replace("PM", "pm")
        findViewById<TextView>(R.id.clock).text = text
        updateTemperature()
    }

    private fun updateTemperature() {
        val fahrenheit = LocalePreferences.getTemperatureUnit() == LocalePreferences.TemperatureUnit.FAHRENHEIT
        findViewById<TextView>(R.id.temp).text =
            Weather.text(weather.reading(), System.currentTimeMillis(), fahrenheit)
    }

    /** Opens the Weather slot's app, or first asks for the location the temperature needs. */
    private fun openWeather() {
        if (weather.isAllowed()) {
            weather.refreshIfOld()
            homeApps.firstOrNull { it.slotId == "weather" }?.let { launch(it) }
            return
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(R.string.weather_access_hint)
            .setMessage(R.string.weather_access_body)
            .setPositiveButton(R.string.weather_allow) { _, _ ->
                weatherPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            .setNegativeButton(R.string.not_now, null)
            .show()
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
        if (app.activityName.isEmpty()) {
            openPicker(app)
            return
        }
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
        if (w.name == "iFruit Teal") {
            // Drawn at the screen's own size so nothing is cropped or upscaled.
            val screen = Point().also { @Suppress("DEPRECATION") windowManager.defaultDisplay.getRealSize(it) }
            val teal = Bitmap.createBitmap(screen.x, screen.y, Bitmap.Config.ARGB_8888)
            renderIFruitTeal(Canvas(teal), screen.x, screen.y)
            return teal
        }
        val wpx = 720
        val hpx = 1440
        val bmp = Bitmap.createBitmap(wpx, hpx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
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

    /**
     * The default iFruit look: a big teal disc on the left with a thin tapering rim, two broad
     * lavender/blue bands curving across the top right, and a soft grey swoosh at the lower right.
     * Edges are given as points in screen fractions, so the layout holds on any aspect ratio.
     */
    private fun renderIFruitTeal(c: Canvas, wpx: Int, hpx: Int) {
        val w = wpx.toFloat()
        val h = hpx.toFloat()

        fun gradient(x0: Float, y0: Float, x1: Float, y1: Float, vararg stops: Pair<Float, Long>) =
            LinearGradient(x0 * w, y0 * h, x1 * w, y1 * h,
                IntArray(stops.size) { stops[it].second.toInt() },
                FloatArray(stops.size) { stops[it].first }, Shader.TileMode.CLAMP)

        /** Circle through three points given in screen fractions. */
        fun circle(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float): Path {
            val x1 = ax * w; val y1 = ay * h
            val x2 = bx * w - x1; val y2 = by * h - y1
            val x3 = cx * w - x1; val y3 = cy * h - y1
            val d = 2 * (x2 * y3 - y2 * x3)
            val s2 = x2 * x2 + y2 * y2
            val s3 = x3 * x3 + y3 * y3
            val ux = (y3 * s2 - y2 * s3) / d
            val uy = (x2 * s3 - x3 * s2) / d
            return Path().apply { addCircle(x1 + ux, y1 + uy, hypot(ux, uy), Path.Direction.CW) }
        }

        fun fill(path: Path, shader: Shader, blur: Float) = c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.shader = shader
            maskFilter = BlurMaskFilter(blur * w, BlurMaskFilter.Blur.NORMAL)
        })

        // Backdrop: mauve at the top, falling to dark slate.
        c.drawRect(0f, 0f, w, h, Paint().apply {
            shader = gradient(0f, 0f, 0f, 1f,
                0f to 0xFF5D5777, 0.22f to 0xFF4D4B70, 0.32f to 0xFF434D66,
                0.45f to 0xFF38505C, 0.65f to 0xFF344A55, 1f to 0xFF2E3B40)
        })
        c.drawRect(0f, 0f, w, h, Paint().apply {
            shader = RadialGradient(w, 0.46f * h, 0.6f * w, 0x90457078.toInt(), 0x00457078, Shader.TileMode.CLAMP)
        })

        // Top right: violet-to-blue band, with the pale blue-grey area inside it.
        fill(circle(0.20f, 0f, 0.58f, 0.265f, 1f, 0.40f),
            gradient(0.25f, 0f, 1f, 0.38f,
                0f to 0xFF62619A, 0.35f to 0xFF585E8E, 0.7f to 0xFF58688F, 1f to 0xFF6A7F9A), 0.012f)
        fill(circle(0.36f, 0f, 0.57f, 0.108f, 1f, 0.27f),
            gradient(0.4f, 0f, 1f, 0.27f,
                0f to 0xFF7C87A4, 0.5f to 0xFF7E8BA0, 1f to 0xFF6E829A), 0.008f)

        // Lower right: grey swoosh, brightest at its upper edge, melting into the dark base.
        fill(circle(0.50f, 0.675f, 0.72f, 0.610f, 1f, 0.54f),
            gradient(0.45f, 0f, 1f, 0f, 0f to 0xFF495F6D, 1f to 0xFF62737E), 0.004f)
        fill(circle(0.48f, 0.74f, 0.78f, 0.662f, 1f, 0.612f),
            gradient(0.5f, 0.68f, 0.6f, 1f,
                0f to 0xFF33464F, 0.4f to 0xFF36454D, 1f to 0xFF303B3F), 0.022f)

        // Left disc: lavender at the top through slate blue to teal, darker towards its right side.
        val disc = circle(0f, 0.24f, 0.50f, 0.65f, 0f, 0.985f)
        fill(disc, gradient(0f, 0.24f, 0f, 1f,
            0f to 0xFF635B80, 0.15f to 0xFF4C4D6B, 0.33f to 0xFF3D4D65,
            0.52f to 0xFF305467, 0.7f to 0xFF2A5E69, 0.85f to 0xFF23585D, 1f to 0xFF215256), 0.003f)
        c.save()
        c.clipPath(disc)
        c.drawRect(0f, 0f, w, h, Paint().apply {
            shader = gradient(0.05f, 0.62f, 0.47f, 0.70f, 0f to 0x00213C44L, 1f to 0xC0213C44)
        })
        c.restore()

        // Rim: a crescent, widest at the upper right, that fades out towards the disc's top.
        val rim = Path(disc).apply {
            op(circle(0f, 0.243f, 0.472f, 0.64f, 0f, 0.977f), Path.Op.DIFFERENCE)
        }
        fill(rim, gradient(0f, 0.32f, 0f, 1f,
            0f to 0x00607D90L, 0.12f to 0xFF587487, 0.4f to 0xFF56808D,
            0.65f to 0xFF4B7C83, 0.8f to 0xFF6B9499, 1f to 0xFF557F85), 0.002f)
    }

    private fun showSheet(
        list: List<AppInfo>,
        title: String,
        picker: ((AppInfo) -> Unit)? = null,
        storeUrl: String? = null
    ) {
        val root = findViewById<FrameLayout>(R.id.root)
        dismissSheet()
        val v = layoutInflater.inflate(R.layout.sheet_drawer, root, false)
        v.findViewById<TextView>(R.id.sheet_title).text = title
        val sheetGrid = v.findViewById<RecyclerView>(R.id.sheet_grid)

        if (picker != null && storeUrl != null) {
            val install = TextView(this).apply {
                text = getString(R.string.install_from_store)
                setTextColor(Color.parseColor("#BFE8E0"))
                textSize = 16f
                setPadding(8, 4, 8, 20)
                setOnClickListener {
                    dismissSheet()
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(storeUrl)))
                    } catch (_: Exception) {
                        Toast.makeText(this@MainActivity, "Play Store unavailable", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            (v as LinearLayout).addView(install, 2)
        }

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
                            else -> {
                                dismissSheet()
                                setRingtone()
                            }
                        }
                    }
                }
                override fun getItemCount() = rows.size
            }
            sheetGrid.adapter = adapter
        } else if (picker != null) {
            sheetGrid.layoutManager = GridLayoutManager(this, 4)
            val iconPx = (68 * resources.displayMetrics.density).toInt()
            sheetGrid.adapter = AppAdapter(list, iconPx, emptySet(),
                { app -> setHighlight(app.label) },
                { app -> dismissSheet(); picker(app) })
        } else {
            sheetGrid.layoutManager = GridLayoutManager(this, 4)
            val iconPx = (68 * resources.displayMetrics.density).toInt()
            sheetGrid.adapter = AppAdapter(list, iconPx, emptySet(), { app -> setHighlight(app.label) }, { app -> dismissSheet(); launch(app) })
        }

        sheetOpen = true
        val dim = View(this).apply { setBackgroundColor(Color.parseColor("#33000000")); setOnClickListener { dismissSheet() } }
        dimView = dim
        sheetView = v
        root.addView(dim, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.addView(v, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
        v.setOnClickListener { dismissSheet() }
    }

    private fun dismissSheet() {
        val root = findViewById<FrameLayout>(R.id.root)
        dimView?.let { root.removeView(it) }
        sheetView?.let { root.removeView(it) }
        dimView = null
        sheetView = null
        sheetOpen = false
    }
}
