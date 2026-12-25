package com.drivedeck.launcher.qwen
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.graphics.Outline

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.RadialGradient
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.Geocoder
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.graphics.drawable.LayerDrawable
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.VectorDrawable
import android.widget.ImageView
import android.view.animation.ScaleAnimation
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), LocationListener {

    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private lateinit var locationManager: LocationManager

    private var lastWeatherFetch = 0L
    private var locationStarted = false
    private var showingApps = false
    private var navListenerRegistered = false
    private var stageClock: AnalogClockView? = null
    private var stageMap: MapWebView? = null
    private var digitalTop: TextView? = null
    private var navInstructionView: TextView? = null

    private val navListener: (String, String) -> Unit = { _, _ -> }

    private val tick = object : Runnable {
        override fun run() {
            handler.postDelayed(this, 30_000)
        }
    }

            object DriveDeckTheme {
        val bgPrimary = Color.parseColor("#0F172A") // Deep metallic slate
        val bgSurface = Color.parseColor("#1E293B") // Lighter slate
        val bgSurfaceElevated = Color.parseColor("#334155")
        val accent = Color.parseColor("#60A5FA") // Premium bright blue
        val accentDim = Color.parseColor("#1E3A8A") // Dark metallic blue
        val textPrimary = Color.parseColor("#F8FAFC") // Silver white
        val textSecondary = Color.parseColor("#94A3B8")
        val textTertiary = Color.parseColor("#5E6C82")
        val success = Color.parseColor("#A3E635")
        val danger = Color.parseColor("#F4564E")
        val textWarning = Color.parseColor("#FBBF24")
        val radiusLarge = 24f
        val radiusMedium = 16f
        val radiusSmall = 12f
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = DriveDeckTheme.bgPrimary
        window.navigationBarColor = DriveDeckTheme.bgPrimary
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        buildHome()
        handler.post(tick)
        requestGpsPermissionIfNeeded()
    }

    override fun onResume() {
        super.onResume()
        if (::locationManager.isInitialized) startGpsIfAllowed()
        if (isNavPermissionGranted()) {
            try {
                android.service.notification.NotificationListenerService.requestRebind(
                    android.content.ComponentName(this, NavNotificationListenerService::class.java))
            } catch (_: Exception) {}
        }
        if (!showingApps) {
            buildHome()
        }
    }

    override fun onPause() {
        stopGps()
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopGps()
        if (navListenerRegistered) {
            NavStateManager.removeListener(navListener)
            navListenerRegistered = false
        }
        io.shutdown()
        super.onDestroy()
    }

    private fun buildHome() {
        showingApps = false
        locationStarted = false
        val lime = Color.parseColor("#D4E157")
        var dialMode = 0
        var lastPlaying = false
        var lastArt = ""

        val root = FrameLayout(this)
        root.addView(CarbonBackgroundView(this), FrameLayout.LayoutParams(-1, -1))
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(6), dp(16), dp(6))
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        root.addView(col)

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, dp(50))
        }
        top.addView(ImageView(this).apply {
            setImageResource(R.drawable.app_logo)
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(12) }
        })
        val dayTv = TextView(this).apply { textSize = 34f; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD) }
        top.addView(dayTv)
        val dateCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), 0, 0, 0) }
        val monthTv = TextView(this).apply { textSize = 13f; setTextColor(Color.parseColor("#b9bfc5")) }
        val weekTv = TextView(this).apply { textSize = 13f; setTextColor(Color.parseColor("#b9bfc5")) }
        dateCol.addView(monthTv); dateCol.addView(weekTv)
        top.addView(dateCol)
        top.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, -1, 1f) })
        val timeTv = TextView(this).apply {
            textSize = 30f; setTextColor(Color.parseColor("#e8eaec"))
            setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL))
        }
        top.addView(timeTv)
        top.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_apps); setColorFilter(Color.parseColor("#b9bfc5"))
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginStart = dp(14) }
            setOnClickListener { showApps() }
        })
        col.addView(top)

        val mid = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL }
        left.addView(menuRow("Files Manager", R.drawable.ic_apps, lime) { showApps() })
        left.addView(menuRow("Navi", R.drawable.ic_maps, lime) { openMaps() })
        left.addView(menuRow("Music", R.drawable.ic_music, lime) { openMusic() })
        mid.addView(left, LinearLayout.LayoutParams(dp(170), -1))

        val center = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply { marginStart = dp(6); marginEnd = dp(6) }
        }
        val dial = CockpitDialView(this)
        center.addView(dial, FrameLayout.LayoutParams(-1, -1))

        val centerContent = FrameLayout(this).apply { isClickable = true; isFocusable = true }
        val speedCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        val speedTv = TextView(this).apply {
            text = "0"; textSize = 52f; setTextColor(Color.WHITE)
            setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD)); tag = "dialSpeed"
        }
        speedCol.addView(speedTv)
        speedCol.addView(TextView(this).apply { text = "KM/H"; textSize = 13f; setTextColor(Color.parseColor("#9aa0a6")) })
        centerContent.addView(speedCol, FrameLayout.LayoutParams(-1, -1))

        val musicCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; visibility = View.GONE }
        val artIv = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.ic_music)
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, o: Outline) { o.setOval(0, 0, v.width, v.height) }
            }
            clipToOutline = true
        }
        musicCol.addView(artIv, LinearLayout.LayoutParams(-1, 0, 1f))
        val titleTv = TextView(this).apply { textSize = 13f; setTextColor(Color.WHITE); maxLines = 1; gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD) }
        val artistTv = TextView(this).apply { textSize = 10f; setTextColor(Color.parseColor("#9aa0a6")); maxLines = 1; gravity = Gravity.CENTER }
        musicCol.addView(titleTv, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        musicCol.addView(artistTv, LinearLayout.LayoutParams(-1, -2))
        centerContent.addView(musicCol, FrameLayout.LayoutParams(-1, -1).apply { setMargins(dp(12), dp(12), dp(12), dp(12)) })

        val clockFace = AnalogClockView(this).apply { compact = true; dateText = ""; visibility = View.GONE }
        centerContent.addView(clockFace, FrameLayout.LayoutParams(-1, -1).apply { setMargins(dp(8), dp(8), dp(8), dp(8)) })
        center.addView(centerContent, FrameLayout.LayoutParams(dp(160), dp(160), Gravity.CENTER))

        val modeTv = TextView(this).apply {
            text = "SPEED"; textSize = 9f; letterSpacing = 0.25f
            setTextColor(Color.parseColor("#6f757b")); gravity = Gravity.CENTER
        }
        center.addView(modeTv, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(2) })

        fun renderMode() {
            speedCol.visibility = if (dialMode == 0) View.VISIBLE else View.GONE
            musicCol.visibility = if (dialMode == 1) View.VISIBLE else View.GONE
            clockFace.visibility = if (dialMode == 2) View.VISIBLE else View.GONE
            modeTv.text = arrayOf("SPEED", "MEDIA", "CLOCK")[dialMode]
        }
        centerContent.setOnClickListener { dialMode = (dialMode + 1) % 3; renderMode() }
        renderMode()

        val segs = mutableListOf<ImageView>()
        segs.add(segBtn(R.drawable.ic_vol_down) { vol(-1) })
        segs.add(segBtn(R.drawable.ic_vol_up) { vol(1) })
        segs.add(segBtn(R.drawable.ic_prev) { mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) })
        segs.add(segBtn(R.drawable.ic_next) { mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) })
        segs.add(segBtn(R.drawable.ic_play) { mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) })
        segs.add(segBtn(R.drawable.ic_shuffle) { openMusic() })
        val angles = doubleArrayOf(-120.0, -60.0, 180.0, 0.0, 120.0, 60.0)
        segs.forEach { center.addView(it, FrameLayout.LayoutParams(dp(46), dp(46), Gravity.CENTER)) }
        center.post {
            val m = minOf(center.width, center.height)
            val metalR = m / 2f * 0.94f
            val innerR = metalR * 0.66f
            val r = (metalR + innerR) / 2f
            segs.forEachIndexed { i, b ->
                val a = Math.toRadians(angles[i])
                b.translationX = (Math.cos(a) * r).toFloat()
                b.translationY = (Math.sin(a) * r).toFloat()
            }
            val csz = (innerR * 2 * 0.90f).toInt()
            centerContent.layoutParams = FrameLayout.LayoutParams(csz, csz, Gravity.CENTER)
        }
        mid.addView(center)

        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL }
        right.addView(menuRow("Phone", R.drawable.ic_phone, lime) { openPhone() })
        right.addView(menuRow("Internet", R.drawable.ic_wifi, lime) {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))) } catch (_: Exception) {}
        })
        right.addView(menuRow("Apps", R.drawable.ic_apps, lime) { showApps() })
        mid.addView(right, LinearLayout.LayoutParams(dp(170), -1))
        col.addView(mid)

        val bot = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(-1, dp(46)) }
        bot.addView(View(this).apply {
            layoutParams = FrameLayout.LayoutParams(-1, dp(2), Gravity.TOP).apply { topMargin = dp(6) }
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#14161a"), Color.parseColor("#5a5f64"), Color.parseColor("#14161a")))
        })
        bot.addView(TextView(this).apply {
            text = "DRIVEDECK"; textSize = 10f; letterSpacing = 0.2f
            setTextColor(Color.parseColor("#12100a")); setTypeface(null, Typeface.BOLD)
            setPadding(dp(16), dp(4), dp(16), dp(4))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#ffc24d"), Color.parseColor("#ff8a00"))).apply { cornerRadius = dp(12).toFloat() }
            layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL)
        })
        val botRight = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = FrameLayout.LayoutParams(-2, -1, Gravity.END or Gravity.CENTER_VERTICAL)
        }
        botRight.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_wifi); setColorFilter(Color.parseColor("#b9bfc5"))
            layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(28) }
        })
        botRight.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_brightness); setColorFilter(Color.parseColor("#ffb020"))
            layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
            setOnClickListener { openSettings() }
        })
        bot.addView(botRight)
        col.addView(bot)

        setContentView(root)

        handler.post(object : Runnable {
            override fun run() {
                val now = Calendar.getInstance()
                timeTv.text = String.format(Locale.getDefault(), "%02d:%02d",
                    now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
                dayTv.text = SimpleDateFormat("d", Locale.getDefault()).format(now.time)
                monthTv.text = SimpleDateFormat("MMMM", Locale.getDefault()).format(now.time)
                weekTv.text = SimpleDateFormat("EEEE", Locale.getDefault()).format(now.time)
                val np = MusicService.nowPlaying
                if (MusicService.playing && !lastPlaying) { dialMode = 1; renderMode() }
                lastPlaying = MusicService.playing
                if (np != null && np.path != lastArt) {
                    lastArt = np.path
                    val b = np.art?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                    if (b != null) artIv.setImageBitmap(b) else artIv.setImageResource(R.drawable.ic_music)
                }
                titleTv.text = np?.title ?: "Nothing playing"
                artistTv.text = np?.artist ?: ""
                dial.progress = when (dialMode) {
                    0 -> (speedTv.text.toString().toFloatOrNull() ?: 0f) / 200f
                    1 -> if (MusicService.durMs > 0) MusicService.posMs.toFloat() / MusicService.durMs else 0f
                    else -> (now.get(Calendar.SECOND) + now.get(Calendar.MILLISECOND) / 1000f) / 60f
                }
                handler.postDelayed(this, 500)
            }
        })

        if (!navListenerRegistered) {
            NavStateManager.addListener { instr, _ -> runOnUiThread { applyNavState(instr) } }
            navListenerRegistered = true
        }
    }
    private fun menuRow(label: String, iconRes: Int, lime: Int, action: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(8) }
            background = metalRow(false, lime)
            isClickable = true; isFocusable = true
            setOnClickListener { background = metalRow(true, lime); action() }
            addView(TextView(this@MainActivity).apply {
                text = label; textSize = 14f; setTextColor(Color.parseColor("#d3d7db"))
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(14) }
            })
            addView(ImageView(this@MainActivity).apply {
                setImageResource(iconRes); setColorFilter(Color.parseColor("#aeb4ba"))
                layoutParams = LinearLayout.LayoutParams(dp(20), dp(20)).apply { marginEnd = dp(14) }
            })
        }
    }

    private fun metalRow(active: Boolean, lime: Int): LayerDrawable {
        val body = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            if (active) intArrayOf(Color.parseColor("#cddc39"), Color.parseColor("#8a9a1b"), Color.parseColor("#5f6c12"))
            else intArrayOf(Color.parseColor("#6a6f74"), Color.parseColor("#3a3f44"), Color.parseColor("#23272b"), Color.parseColor("#383d42"))).apply {
            cornerRadius = dp(5).toFloat()
            setStroke(dp(1), Color.parseColor("#0c0e10"))
        }
        val hi = GradientDrawable().apply {
            setColor(Color.argb(if (active) 90 else 70, 255, 255, 255))
            cornerRadius = dp(5).toFloat()
        }
        return LayerDrawable(arrayOf(body, hi)).apply {
            setLayerInset(1, dp(2), dp(2), dp(2), dp(40))
        }
    }

    private fun segBtn(iconRes: Int, action: () -> Unit): ImageView {
        return ImageView(this).apply {
            setImageResource(iconRes); setColorFilter(Color.parseColor("#d6dade"))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            elevation = dp(4).toFloat()
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#5a5f64"), Color.parseColor("#2a2e32"))).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(1), Color.parseColor("#101214"))
            }
            isClickable = true; isFocusable = true
            setOnClickListener { action() }
        }
    }

    private fun vol(dir: Int) {
        try {
            val a = getSystemService(AUDIO_SERVICE) as AudioManager
            a.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                if (dir < 0) AudioManager.ADJUST_LOWER else AudioManager.ADJUST_RAISE,
                AudioManager.FLAG_SHOW_UI)
        } catch (_: Exception) {}
    }
    private fun applyNavState(instr: String) {
        val active = instr.isNotBlank() && instr != "No active navigation" && instr != "No active route"
        stageClock?.visibility = if (active) View.GONE else View.VISIBLE
        stageMap?.visibility = if (active) View.VISIBLE else View.GONE
        digitalTop?.visibility = if (active) View.VISIBLE else View.GONE
        navInstructionView?.visibility = if (active) View.VISIBLE else View.GONE
        navInstructionView?.text = instr
    }

    private fun circleBtn(iconRes: Int, label: String, action: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            elevation = dp(8).toFloat()
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(120, 18, 25, 38))
                setStroke(dp(2), Color.argb(120, 255, 176, 32))
            }
            isClickable = true; isFocusable = true
            setOnClickListener { action() }
            addView(ImageView(this@MainActivity).apply {
                setImageResource(iconRes); setColorFilter(DriveDeckTheme.accent)
                layoutParams = LinearLayout.LayoutParams(dp(26), dp(26)).apply { bottomMargin = dp(3) }
            })
            addView(modernLabel(label, 9f, true, DriveDeckTheme.textSecondary),
                LinearLayout.LayoutParams(-2, -2))
        }
    }
    private fun showApps() {
        showingApps = true
        stopGps()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(20), dp(24), dp(20))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(DriveDeckTheme.bgPrimary, Color.parseColor("#0F1115")))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(modernLabel("YOUR APPS", 24f, true, DriveDeckTheme.textPrimary),
            LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(dockButton("←", "HOME") { buildHome(); startGpsIfAllowed() })
        root.addView(header)

        val recyclerView = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            setPadding(0, dp(16), 0, 0)
            clipToPadding = false
        }
        root.addView(recyclerView, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        io.execute {
            val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val apps = packageManager.queryIntentActivities(query, 0)
                .filter { it.activityInfo.packageName != packageName }
                .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.getDefault()) }

            runOnUiThread {
                recyclerView.adapter = AppAdapter(apps, packageManager) { info ->
                    val launch = packageManager.getLaunchIntentForPackage(info.activityInfo.packageName)
                    if (launch != null) try { startActivity(launch) } catch (_: Exception) {}
                }
            }
        }
    }

    private fun modernCard(color: Int = DriveDeckTheme.bgSurface): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedCard(color, DriveDeckTheme.radiusLarge)
        }
    }

    private fun roundedCard(color: Int, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius)
            setStroke(dp(1), Color.argb(30, 255, 255, 255))
        }
    }

    private fun modernLabel(text: String, sizeSp: Float, isBold: Boolean = false,
                            color: Int = DriveDeckTheme.textPrimary, isMono: Boolean = false): TextView {
        return TextView(this).apply {
            this.text = text
            this.textSize = sizeSp
            this.setTextColor(color)
            this.typeface = when {
                isMono -> Typeface.MONOSPACE
                isBold -> Typeface.create("sans-serif-condensed", Typeface.BOLD)
                else -> Typeface.create("sans-serif", Typeface.NORMAL)
            }
            this.includeFontPadding = false
        }
    }

    private fun dockButton(icon: String, label: String, action: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(8), dp(10))
            background = roundedCard(DriveDeckTheme.bgSurface, DriveDeckTheme.radiusMedium)
            isClickable = true
            isFocusable = true

            setOnTouchListener { _, event ->
                background = roundedCard(
                    if (event.action == MotionEvent.ACTION_DOWN) DriveDeckTheme.bgSurfaceElevated
                    else DriveDeckTheme.bgSurface,
                    DriveDeckTheme.radiusMedium
                )
                false
            }
            setOnClickListener { action() }

            addView(modernLabel(icon, 26f, false, DriveDeckTheme.accent),
                LinearLayout.LayoutParams(-2, -2).apply { bottomMargin = dp(4) })
            addView(modernLabel(label, 11f, true, DriveDeckTheme.textSecondary),
                LinearLayout.LayoutParams(-2, -2))
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun dp(value: Float): Float = value * resources.displayMetrics.density

    private fun requestGpsPermissionIfNeeded() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ), 501)
        } else startGpsIfAllowed()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>,
                                            grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 501 && grantResults.isNotEmpty() &&
            grantResults.any { it == PackageManager.PERMISSION_GRANTED }) {
            startGpsIfAllowed()
        }
    }

    private fun startGpsIfAllowed() {
        if (showingApps || locationStarted) return
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        try {
            var started = false
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, Looper.getMainLooper())
                started = true
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5000L, 10f, this, Looper.getMainLooper())
                started = true
            }
            locationStarted = started
            if (!started) return
            val last = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            if (last != null) onLocationChanged(last)
        } catch (_: Exception) {}
    }

    private fun stopGps() {
        if (locationStarted) {
            try { locationManager.removeUpdates(this) } catch (_: Exception) {}
            locationStarted = false
        }
    }

    override fun onLocationChanged(location: Location) {
        val kmh = if (location.hasSpeed()) location.speed * 3.6f else 0f
        val accuracy = if (location.hasAccuracy()) "±${location.accuracy.toInt()} m" else ""
        val decorView = window.decorView
        decorView.findViewWithTag<TextView>("speedValue")?.text = String.format(Locale.getDefault(), "%.0f", kmh)
        decorView.findViewWithTag<TextView>("dialSpeed")?.text = String.format(Locale.getDefault(), "%.0f", kmh)
        decorView.findViewWithTag<TextView>("gpsStatus")?.text = "GPS FIX  •  $accuracy"

        val now = System.currentTimeMillis()
        if (now - lastWeatherFetch > 10 * 60 * 1000L) {
            lastWeatherFetch = now
            fetchWeather(location.latitude, location.longitude)
        }
        
        // Fetch city name
        io.execute {
            try {
                val geocoder = Geocoder(this, java.util.Locale.getDefault())
                val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                if (addresses != null && addresses.isNotEmpty()) {
                    val city = buildCityName(addresses[0])
                    runOnUiThread {
                        window.decorView.findViewWithTag<TextView>("weatherCity")?.text = city
                    }
                }
            } catch (_: Exception) {}
        }
    }

    @Deprecated("Deprecated by Android")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}

    private fun fetchWeather(lat: Double, lon: Double) {
        io.execute {
            try {
                val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code,wind_speed_10m,wind_direction_10m&timezone=auto")
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                val response = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val current = JSONObject(response).getJSONObject("current")
                val temp = current.optDouble("temperature_2m")
                val code = current.optInt("weather_code")
                val windSpeed = current.optJSONObject("wind_speed_10m")?.optDouble("value") ?: current.optDouble("wind_speed_10m", 0.0)
                val summary = "${temp.toInt()}°C  •  ${weatherDescription(code)}  •  💨 ${windSpeed.toInt()} km/h"
                runOnUiThread {
                    window.decorView.findViewWithTag<TextView>("weatherValue")?.text = summary
                    window.decorView.findViewWithTag<WeatherAnimationView>("weatherAnim")?.weatherCode = code
                }
            } catch (_: Exception) {
                runOnUiThread {
                    window.decorView.findViewWithTag<TextView>("weatherValue")?.text = "Weather unavailable"
                }
            }
        }
    }

    private fun weatherDescription(code: Int): String = when (code) {
        0 -> "Clear"; 1, 2 -> "Mostly clear"; 3 -> "Cloudy"
        45, 48 -> "Fog"; 51, 53, 55 -> "Drizzle"
        61, 63, 65, 80, 81, 82 -> "Rain"; 71, 73, 75, 77 -> "Snow"
        95, 96, 99 -> "Thunderstorm"
        else -> "Current conditions"
    }

    private fun weatherEmoji(code: Int): String = when (code) {
        0 -> "☀"; 1, 2 -> "🌤"; 3 -> "☁"; 45, 48 -> "🌫"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "🌧"
        71, 73, 75, 77 -> "❄"; 95, 96, 99 -> "⛈"
        else -> "🌡"
    }

    private fun mediaKey(keyCode: Int) {
        try {
            val audio = getSystemService(AUDIO_SERVICE) as AudioManager
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        } catch (_: Exception) {}
    }

    private fun launchFirst(vararg packages: String): Boolean {
        for (pkg in packages) {
            val intent = packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                try { startActivity(intent); return true } catch (_: Exception) {}
            }
        }
        return false
    }

    private fun openMaps() {
        if (!launchFirst("com.google.android.apps.maps", "com.waze")) {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=navigation"))) }
            catch (_: Exception) { toast("No navigation app found") }
        }
    }

    private fun openMusic() {
        try {
            startActivity(Intent(this, MusicPlayerActivity::class.java))
        } catch (e: Exception) {
            toast("Could not open music player")
        }
    }

    private fun openPhone() {
        try { startActivity(Intent(Intent.ACTION_DIAL)) }
        catch (_: Exception) { toast("Phone app unavailable") }
    }

    private fun openSettings() {
        try { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        catch (_: Exception) { toast("Settings unavailable") }
    }

    private fun isNavPermissionGranted(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        return enabled?.contains(packageName) == true
    }

    private fun requestNavPermission() {
        try {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            toast("Enable 'DriveDeck Nav Listener'")
        } catch (_: Exception) { toast("Could not open settings") }
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun buildCityName(a: android.location.Address): String {
        val parts = listOf(a.locality, a.subAdminArea, a.adminArea)
            .filterNotNull().map { it.trim() }.filter { it.isNotBlank() }.distinct()
        return parts.joinToString(", ").ifBlank { "Current Location" }
    }

    private fun iconButton(iconRes: Int, label: String, action: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(8), dp(10))
            background = roundedCard(DriveDeckTheme.bgSurface, DriveDeckTheme.radiusMedium)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }

            val iconView = ImageView(this@MainActivity).apply {
                setImageResource(iconRes)
                layoutParams = LinearLayout.LayoutParams(dp(32), dp(32)).apply {
                    bottomMargin = dp(4)
                }
                setColorFilter(DriveDeckTheme.accent)
            }
            addView(iconView)
            addView(modernLabel(label, 11f, true, DriveDeckTheme.textSecondary),
                LinearLayout.LayoutParams(-2, -2))
        }
    }

    private fun glassCard(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            elevation = dp(12).toFloat()
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#121926"), Color.parseColor("#0D1320"))).apply {
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), Color.argb(38, 140, 160, 190))
            }
            setPadding(dp(20), dp(18), dp(20), dp(18))
        }
    }

    private fun glassButton(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(14), dp(12), dp(14))
            background = GradientDrawable().apply {
                cornerRadius = dp(22).toFloat()
                setColor(Color.argb(40, 30, 41, 59))
                setStroke(dp(1), Color.argb(45, 96, 165, 250))
            }
            isClickable = true
            isFocusable = true
        }
    }

    private fun glassDockBtn(iconRes: Int, label: String, action: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            elevation = dp(8).toFloat()
            setPadding(dp(10), dp(14), dp(10), dp(14))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setColor(Color.parseColor("#182233"))
                setStroke(dp(1), Color.argb(38, 140, 160, 190))
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }

            val iconView = ImageView(this@MainActivity).apply {
                setImageResource(iconRes)
                layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply { bottomMargin = dp(6) }
                setColorFilter(DriveDeckTheme.accent)
            }
            addView(iconView)
            addView(modernLabel(label, 10f, true, DriveDeckTheme.textSecondary),
                LinearLayout.LayoutParams(-2, -2))
        }
    }

    private class RadialGradientDrawable(color: Int) : android.graphics.drawable.GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(color, Color.TRANSPARENT)
    ) {
        init {
            shape = OVAL
            setColors(intArrayOf(android.graphics.Color.argb(60, android.graphics.Color.red(color), android.graphics.Color.green(color), android.graphics.Color.blue(color)), Color.TRANSPARENT))
            gradientType = RADIAL_GRADIENT
            setColors(intArrayOf(android.graphics.Color.argb(70, 96, 165, 250), Color.TRANSPARENT))
        }
    }
}
