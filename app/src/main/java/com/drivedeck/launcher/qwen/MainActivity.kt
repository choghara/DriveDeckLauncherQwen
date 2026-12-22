package com.drivedeck.launcher.qwen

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

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(16))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(DriveDeckTheme.bgPrimary, Color.parseColor("#0B1220")))
        }

        // HEADER with logo
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), dp(12))
        }
        
        val logoView = ImageView(this).apply {
            setImageResource(R.drawable.app_logo)
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            setPadding(0, 0, dp(12), 0)
        }
        header.addView(logoView)
        
        val brand = TextView(this).apply {
            text = "DRIVE DECK"
            textSize = 22f
            letterSpacing = 0.18f
            setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD))
            setTextColor(DriveDeckTheme.textPrimary)
        }
        header.addView(brand)
        header.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, -1, 1f) })
        
        val gpsPill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(6), dp(12), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(Color.argb(60, 251, 191, 36))
                setStroke(dp(1), Color.argb(120, 251, 191, 36))
            }
        }
        gpsPill.addView(TextView(this).apply { text = "●"; textSize = 12f; setTextColor(DriveDeckTheme.textWarning); setPadding(0, 0, dp(6), 0) })
        gpsPill.addView(modernLabel("GPS ACTIVE", 12f, true, DriveDeckTheme.textWarning))
        header.addView(gpsPill)
        root.addView(header)

        // MAIN CONTENT: Clock + Navigation side by side
        val contentRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { bottomMargin = dp(16) }
        }

        // LEFT: Clock + Weather card
        val leftCard = glassCard().apply {
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply { marginEnd = dp(12) }
        }
        
        val analog = AnalogClockView(this).apply {
            tag = "analogClock"
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        leftCard.addView(analog)

        val weatherRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.argb(70, 30, 58, 138), Color.argb(40, 96, 165, 250))).apply {
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.argb(70, 96, 165, 250))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) }
        }
        val weatherAnim = WeatherAnimationView(this).apply {
            tag = "weatherAnim"
            layoutParams = LinearLayout.LayoutParams(dp(60), dp(60))
        }
        weatherRow.addView(weatherAnim)
        val wInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
        }
        wInfo.addView(modernLabel("WEATHER", 10f, true, DriveDeckTheme.accent))
        wInfo.addView(modernLabel("Waiting for GPS…", 17f, true, DriveDeckTheme.textPrimary).apply {
            id = View.generateViewId(); tag = "weatherValue"
        })
        wInfo.addView(modernLabel("", 11f, false, DriveDeckTheme.textSecondary).apply {
            id = View.generateViewId(); tag = "weatherCity"
        })
        weatherRow.addView(wInfo)
        leftCard.addView(weatherRow)
        contentRow.addView(leftCard)

        // RIGHT: Navigation card with map
        val navCard = glassCard().apply {
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
        }
        
        val mapWebView = MapWebView(this)
        navCard.addView(mapWebView, LinearLayout.LayoutParams(-1, 0, 1f))
        
        val navInstruction = modernLabel("No active route", 16f, true, DriveDeckTheme.textPrimary).apply {
            gravity = Gravity.CENTER
            id = View.generateViewId()
            setPadding(0, dp(12), 0, dp(12))
        }
        navCard.addView(navInstruction, LinearLayout.LayoutParams(-1, -2))

        val navPermBtn = Button(this).apply {
            text = "ENABLE TRACKING"
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(DriveDeckTheme.bgPrimary)
            background = roundedCard(DriveDeckTheme.accent, DriveDeckTheme.radiusSmall)
            visibility = if (isNavPermissionGranted()) View.GONE else View.VISIBLE
            setPadding(dp(24), dp(10), dp(24), dp(10))
            setOnClickListener { requestNavPermission() }
        }
        navCard.addView(navPermBtn, LinearLayout.LayoutParams(-2, -2).apply { 
            topMargin = dp(8); bottomMargin = dp(12); gravity = Gravity.CENTER 
        })
        contentRow.addView(navCard)

        root.addView(contentRow)

        // DOCK
        val dock = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        dock.addView(glassDockBtn(R.drawable.ic_maps, "MAPS") { openMaps() }, LinearLayout.LayoutParams(0, dp(78), 1f).apply { marginEnd = dp(10) })
        dock.addView(glassDockBtn(R.drawable.ic_phone, "PHONE") { openPhone() }, LinearLayout.LayoutParams(0, dp(78), 1f).apply { marginEnd = dp(10) })
        dock.addView(glassDockBtn(R.drawable.ic_music, "MUSIC") { openMusic() }, LinearLayout.LayoutParams(0, dp(78), 1f).apply { marginEnd = dp(10) })
        dock.addView(glassDockBtn(R.drawable.ic_apps, "APPS") { showApps() }, LinearLayout.LayoutParams(0, dp(78), 1f).apply { marginEnd = dp(10) })
        dock.addView(glassDockBtn(R.drawable.ic_settings, "SETTINGS") { openSettings() }, LinearLayout.LayoutParams(0, dp(78), 1f))
        root.addView(dock)

        setContentView(root)

        // Date updater
        handler.post(object : Runnable {
            override fun run() {
                val now = Calendar.getInstance()
                analog.dateText = SimpleDateFormat("EEE, MMM dd  •  yyyy", Locale.getDefault()).format(now.time)
                handler.postDelayed(this, 30_000)
            }
        })

        if (!navListenerRegistered) {
            NavStateManager.addListener { instruction, details ->
                runOnUiThread {
                    root.findViewWithTag<TextView>(navInstruction.id)?.text = instruction
                    if (instruction != "No active navigation") {
                        navPermBtn.visibility = View.GONE
                    }
                }
            }
            navListenerRegistered = true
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
