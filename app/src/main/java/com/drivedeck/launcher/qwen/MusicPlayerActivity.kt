package com.drivedeck.launcher.qwen

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.database.Cursor
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.util.Locale

class MusicPlayerActivity : Activity() {

    private var musicService: MusicService? = null
    private var isBound = false
    private val handler = Handler(Looper.getMainLooper())
    private var tracks: List<Track> = emptyList()

    private lateinit var albumArt: ImageView
    private lateinit var trackTitle: TextView
    private lateinit var trackArtist: TextView
    private lateinit var seekBar: SeekBar
    private lateinit var currentTime: TextView
    private lateinit var totalTime: TextView
    private lateinit var btnPlayPause: ImageView
    private lateinit var btnShuffle: ImageView
    private lateinit var btnRepeat: ImageView
    private lateinit var queueContainer: LinearLayout
    private var lastTitle = ""

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            musicService = (service as MusicService.LocalBinder).getService()
            isBound = true
            if (musicService!!.getTrack() == null && tracks.isNotEmpty()) {
                musicService!!.setTracks(tracks)
                musicService!!.playTrack(0)
            }
            refreshNowPlaying()
            startProgressUpdater()
        }
        override fun onServiceDisconnected(name: ComponentName?) { isBound = false }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        buildUI()
        startForegroundService(Intent(this, MusicService::class.java))
        bindService(Intent(this, MusicService::class.java), connection, Context.BIND_AUTO_CREATE)
        checkPermissionsAndLoad()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isBound) unbindService(connection)
        handler.removeCallbacksAndMessages(null)
    }

    private fun checkPermissionsAndLoad() {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
        if (checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(perm), 101)
        else loadTracks()
    }

    override fun onRequestPermissionsResult(req: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(req, perms, res)
        if (req == 101 && res.isNotEmpty() && res[0] == PackageManager.PERMISSION_GRANTED) loadTracks()
        else Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show()
    }

    private fun cleanTitle(raw: String): String {
        var t = raw.replace("_", " ")
        t = t.replace(Regex("\\(\\d+k\\)"), "")          // strip (256k)
        t = t.replace(Regex("\\s{2,}"), " ").trim()
        if (t.isBlank()) t = raw
        return t
    }

    private fun loadTracks() {
        val list = mutableListOf<Track>()
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val proj = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.DATA, MediaStore.Audio.Media.DURATION)
        val cur: Cursor? = contentResolver.query(uri, proj,
            "${MediaStore.Audio.Media.DURATION} > 5000", null, "${MediaStore.Audio.Media.TITLE} ASC")
        cur?.use {
            while (it.moveToNext()) {
                val path = it.getString(it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA))
                if (!File(path).exists()) continue
                var title = cleanTitle(it.getString(it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)) ?: "Unknown")
                var artist = it.getString(it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)) ?: ""
                if (artist.isBlank() || artist == "<unknown>") artist = "Unknown Artist"
                list.add(Track(0, title, artist, path, it.getInt(it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION))))
            }
        }
        tracks = list
        buildUI()
        if (isBound && musicService!!.getTrack() == null && tracks.isNotEmpty()) {
            musicService!!.setTracks(tracks); musicService!!.playTrack(0); refreshNowPlaying()
        }
    }

    private fun buildUI() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(20), dp(16), dp(20), dp(16))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(MainActivity.DriveDeckTheme.bgPrimary, Color.parseColor("#0B1220")))
        }

        // ---- LEFT: QUEUE ----
        val scroll = ScrollView(this)
        queueContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        queueContainer.addView(TextView(this).apply {
            text = "QUEUE  ${tracks.size}"; textSize = 16f; letterSpacing = 0.1f
            setTextColor(MainActivity.DriveDeckTheme.accent); setTypeface(null, Typeface.BOLD)
            setPadding(dp(4), 0, 0, dp(12))
        })
        if (tracks.isEmpty()) {
            queueContainer.addView(TextView(this).apply {
                text = "No music found. Grant storage permission."; textSize = 14f
                setTextColor(MainActivity.DriveDeckTheme.textSecondary); setPadding(dp(8), dp(8), 0, 0)
            })
        } else {
            tracks.forEachIndexed { i, tr ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(14), dp(10), dp(14), dp(10))
                    background = GradientDrawable().apply {
                        setColor(MainActivity.DriveDeckTheme.bgSurface); cornerRadius = dp(14).toFloat()
                        setStroke(dp(1), Color.argb(20, 255, 255, 255))
                    }
                    setOnClickListener { musicService?.playTrack(i); refreshNowPlaying() }
                }
                row.addView(TextView(this).apply {
                    text = "${i + 1}"; textSize = 13f; setTextColor(MainActivity.DriveDeckTheme.textSecondary)
                    setPadding(0, 0, dp(12), 0)
                })
                val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -1, 1f) }
                col.addView(TextView(this).apply {
                    text = tr.title; textSize = 15f; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                    setTextColor(MainActivity.DriveDeckTheme.textPrimary); setTypeface(null, Typeface.BOLD)
                })
                col.addView(TextView(this).apply {
                    text = tr.artist; textSize = 11f; maxLines = 1; setTextColor(MainActivity.DriveDeckTheme.textSecondary)
                })
                row.addView(col)
                queueContainer.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
            }
        }
        scroll.addView(queueContainer)
        root.addView(scroll, LinearLayout.LayoutParams(0, -1, 0.42f))

        // ---- RIGHT: PLAYER ----
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(24), dp(20), dp(24), dp(20))
            background = GradientDrawable().apply {
                setColor(MainActivity.DriveDeckTheme.bgSurface); cornerRadius = dp(28).toFloat()
                setStroke(dp(1), Color.argb(40, 96, 165, 250))
            }
            layoutParams = LinearLayout.LayoutParams(0, -1, 0.58f).apply { marginStart = dp(16) }
        }

        // glowing album disc
        albumArt = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(150), dp(150)).apply { bottomMargin = dp(16) }
            scaleType = ImageView.ScaleType.CENTER_INSIDE; setPadding(dp(28), dp(28), dp(28), dp(28))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(MainActivity.DriveDeckTheme.bgSurfaceElevated)
                setStroke(dp(2), MainActivity.DriveDeckTheme.accent)
            }
            setImageResource(R.drawable.ic_music)
            setColorFilter(MainActivity.DriveDeckTheme.accent)
        }
        panel.addView(albumArt)

        trackTitle = TextView(this).apply {
            text = "Select a track"; textSize = 22f; gravity = Gravity.CENTER; maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setTextColor(MainActivity.DriveDeckTheme.textPrimary); setTypeface(null, Typeface.BOLD)
        }
        panel.addView(trackTitle)
        trackArtist = TextView(this).apply {
            text = ""; textSize = 14f; gravity = Gravity.CENTER
            setTextColor(MainActivity.DriveDeckTheme.textSecondary)
        }
        panel.addView(trackArtist, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4); bottomMargin = dp(16) })

        seekBar = SeekBar(this).apply {
            progressTintList = android.content.res.ColorStateList.valueOf(MainActivity.DriveDeckTheme.accent)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, f: Boolean) { if (f) musicService?.seekTo(p) }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        panel.addView(seekBar)

        val timeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        currentTime = TextView(this).apply { text = "0:00"; textSize = 11f; setTextColor(MainActivity.DriveDeckTheme.textSecondary) }
        totalTime = TextView(this).apply { text = "0:00"; textSize = 11f; setTextColor(MainActivity.DriveDeckTheme.textSecondary) }
        timeRow.addView(currentTime)
        timeRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, -1, 1f) })
        timeRow.addView(totalTime)
        panel.addView(timeRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        btnShuffle = circleBtn(R.drawable.ic_shuffle, 44) { musicService?.let { it.isShuffle = !it.isShuffle; refreshNowPlaying() } }
        btnRepeat = circleBtn(R.drawable.ic_repeat, 44) { musicService?.let { it.repeatMode = (it.repeatMode + 1) % 3; refreshNowPlaying() } }
        controls.addView(btnShuffle)
        controls.addView(circleBtn(R.drawable.ic_prev, 52) { musicService?.playPrev(); refreshNowPlaying() })
        btnPlayPause = circleBtn(R.drawable.ic_play, 64) { musicService?.togglePlayPause(); refreshNowPlaying() }
        controls.addView(btnPlayPause)
        controls.addView(circleBtn(R.drawable.ic_next, 52) { musicService?.playNext(); refreshNowPlaying() })
        controls.addView(btnRepeat)
        panel.addView(controls)

        root.addView(panel)
        setContentView(root)
    }

    private fun circleBtn(res: Int, size: Int, action: () -> Unit): ImageView {
        return ImageView(this).apply {
            setImageResource(res)
            layoutParams = LinearLayout.LayoutParams(size, size).apply { marginStart = dp(10); marginEnd = dp(10) }
            setPadding((size * 0.22f).toInt(), (size * 0.22f).toInt(), (size * 0.22f).toInt(), (size * 0.22f).toInt())
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL; setColor(MainActivity.DriveDeckTheme.accentDim)
                setStroke(dp(1), Color.argb(60, 96, 165, 250))
            }
            setColorFilter(MainActivity.DriveDeckTheme.accent)
            isClickable = true; setOnClickListener { action() }
        }
    }

    // refreshes title/artist/controls — called on EVERY progress tick so track changes always show
    private fun refreshNowPlaying() {
        val t = musicService?.getTrack() ?: return
        if (t.title != lastTitle) { lastTitle = t.title; trackTitle.text = t.title; trackArtist.text = t.artist }
        seekBar.max = musicService!!.getDur()
        totalTime.text = fmt(musicService!!.getDur())
        btnPlayPause.setImageResource(if (musicService!!.getPlaying()) R.drawable.ic_pause else R.drawable.ic_play)
        btnShuffle.setColorFilter(if (musicService!!.isShuffle) MainActivity.DriveDeckTheme.accent else MainActivity.DriveDeckTheme.textSecondary)
        btnRepeat.setColorFilter(if (musicService!!.repeatMode > 0) MainActivity.DriveDeckTheme.accent else MainActivity.DriveDeckTheme.textSecondary)
    }

    private fun startProgressUpdater() {
        handler.post(object : Runnable {
            override fun run() {
                if (isBound) {
                    seekBar.progress = musicService!!.getPos()
                    currentTime.text = fmt(musicService!!.getPos())
                    refreshNowPlaying()   // <-- keeps the name in sync on auto-advance
                }
                handler.postDelayed(this, 800)
            }
        })
    }


    private var visualizer: Visualizer? = null

    private fun setupVisualizer() {
        if (android.Manifest.permission.RECORD_AUDIO.let { checkSelfPermission(it) } != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), 102)
            return
        }
        visualizer = Visualizer(0) // 0 = global audio output
        visualizer?.captureSize = Visualizer.getCaptureSizeRange()[1]
        visualizer?.setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
            override fun onWaveFormDataCapture(visualizer: Visualizer?, waveform: ByteArray?, samplingRate: Int) {}
            override fun onFftDataCapture(visualizer: Visualizer?, fft: ByteArray?, samplingRate: Int) {
                // Draw spectrum here (simplified for now)
            }
        }, Visualizer.getMaxCaptureRate() / 2, false, true)
        visualizer?.enabled = true
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun fmt(ms: Int) = String.format(Locale.getDefault(), "%d:%02d", ms / 60000, ms / 1000 % 60)
}
