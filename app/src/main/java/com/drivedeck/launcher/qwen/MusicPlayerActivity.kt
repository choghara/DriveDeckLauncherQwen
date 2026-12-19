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
    private lateinit var rootLayout: LinearLayout

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MusicService.LocalBinder
            musicService = binder.getService()
            isBound = true
            if (musicService!!.getTrack() == null && tracks.isNotEmpty()) {
                musicService!!.setTracks(tracks)
                musicService!!.playTrack(0)
            }
            updateUI()
            startProgressUpdater()
        }
        override fun onServiceDisconnected(name: ComponentName?) { isBound = false }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        
        buildUI() // Build empty UI first
        
        val intent = Intent(this, MusicService::class.java)
        startForegroundService(intent)
        bindService(intent, connection, Context.BIND_AUTO_CREATE)
        
        checkPermissionsAndLoad()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isBound) unbindService(connection)
        handler.removeCallbacksAndMessages(null)
    }

    private fun checkPermissionsAndLoad() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(permission), 101)
        } else {
            loadTracks()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            loadTracks()
        } else {
            Toast.makeText(this, "Permission denied. Cannot show songs.", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadTracks() {
        val trackList = mutableListOf<Track>()
        val uri: Uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val proj = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DURATION
        )
        // Filter out files shorter than 5 seconds to avoid sound effects
        val selection = "${MediaStore.Audio.Media.DURATION} > 5000"
        val cursor: Cursor? = contentResolver.query(uri, proj, selection, null, "${MediaStore.Audio.Media.TITLE} ASC")
        
        cursor?.use {
            while (it.moveToNext()) {
                val path = it.getString(it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA))
                val title = it.getString(it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE))
                val artist = it.getString(it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST))
                val duration = it.getInt(it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION))
                
                if (File(path).exists()) {
                    trackList.add(Track(0, title ?: "Unknown", artist ?: "Unknown", path, duration))
                }
            }
        }
        tracks = trackList
        
        // Rebuild UI with tracks
        buildUI()
        
        if (isBound && musicService!!.getTrack() == null && tracks.isNotEmpty()) {
            musicService!!.setTracks(tracks)
            musicService!!.playTrack(0)
            updateUI()
        }
    }

    private fun buildUI() {
        if (::rootLayout.isInitialized) rootLayout.removeAllViews()
        else rootLayout = LinearLayout(this)

        rootLayout.apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(24), dp(20), dp(24), dp(20))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(MainActivity.DriveDeckTheme.bgPrimary, Color.parseColor("#0F1115")))
            layoutParams = LinearLayout.LayoutParams(-1, -1)
        }

        // LEFT: QUEUE
        val queueScroll = ScrollView(this)
        queueContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, dp(16), 0) }
        
        queueContainer.addView(TextView(this).apply { 
            text = "QUEUE (${tracks.size})"; textSize = 18f; setTextColor(MainActivity.DriveDeckTheme.accent)
            setTypeface(null, Typeface.BOLD); setPadding(0, 0, 0, dp(16)) 
        })

        if (tracks.isEmpty()) {
            queueContainer.addView(TextView(this).apply { text = "No music found. Check permissions."; textSize = 16f; setTextColor(MainActivity.DriveDeckTheme.textSecondary) })
        } else {
            tracks.forEachIndexed { index, track ->
                val item = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(16), dp(12), dp(16), dp(12))
                    background = GradientDrawable().apply { setColor(MainActivity.DriveDeckTheme.bgSurface); cornerRadius = dp(12).toFloat() }
                    setOnClickListener { musicService?.playTrack(index) }
                }
                item.addView(TextView(this).apply { text = "${index + 1}"; textSize = 14f; setTextColor(MainActivity.DriveDeckTheme.textSecondary); setPadding(0, 0, dp(16), 0) })
                val textCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -1, 1f) }
                textCol.addView(TextView(this).apply { text = track.title; textSize = 16f; setTextColor(MainActivity.DriveDeckTheme.textPrimary); setTypeface(null, Typeface.BOLD) })
                textCol.addView(TextView(this).apply { text = track.artist; textSize = 12f; setTextColor(MainActivity.DriveDeckTheme.textSecondary) })
                item.addView(textCol)
                queueContainer.addView(item, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
            }
        }
        queueScroll.addView(queueContainer)
        rootLayout.addView(queueScroll, LinearLayout.LayoutParams(0, -1, 0.4f))

        // RIGHT: PLAYER
        val playerPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = GradientDrawable().apply { setColor(MainActivity.DriveDeckTheme.bgSurface); cornerRadius = dp(24).toFloat() }
            setPadding(dp(32), dp(32), dp(32), dp(32))
            layoutParams = LinearLayout.LayoutParams(0, -1, 0.6f).apply { marginStart = dp(16) }
        }

        albumArt = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(200), dp(200)).apply { gravity = Gravity.CENTER; bottomMargin = dp(24) }
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply { setColor(MainActivity.DriveDeckTheme.bgSurfaceElevated); cornerRadius = dp(16).toFloat() }
            setImageResource(R.drawable.ic_music)
        }
        playerPanel.addView(albumArt)

        trackTitle = TextView(this).apply { text = "Select a track"; textSize = 24f; setTextColor(MainActivity.DriveDeckTheme.textPrimary); setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER }
        playerPanel.addView(trackTitle)
        
        trackArtist = TextView(this).apply { text = ""; textSize = 16f; setTextColor(MainActivity.DriveDeckTheme.textSecondary); gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(24)) }
        playerPanel.addView(trackArtist)

        seekBar = SeekBar(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, -2)
            progressTintList = android.content.res.ColorStateList.valueOf(MainActivity.DriveDeckTheme.accent)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, f: Boolean) { if (f) musicService?.seekTo(p) }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        playerPanel.addView(seekBar)

        val timeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) } }
        currentTime = TextView(this).apply { text = "0:00"; textSize = 12f; setTextColor(MainActivity.DriveDeckTheme.textSecondary) }
        totalTime = TextView(this).apply { text = "0:00"; textSize = 12f; setTextColor(MainActivity.DriveDeckTheme.textSecondary); gravity = Gravity.END }
        timeRow.addView(currentTime)
        timeRow.addView(TextView(this).apply { layoutParams = LinearLayout.LayoutParams(0, -1, 1f) })
        timeRow.addView(totalTime)
        playerPanel.addView(timeRow)

        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(32) } }
        
        btnShuffle = iconBtn(R.drawable.ic_shuffle, 48) { musicService?.let { it.isShuffle = !it.isShuffle; updateBtnStates() } }
        btnRepeat = iconBtn(R.drawable.ic_repeat, 48) { musicService?.let { it.repeatMode = (it.repeatMode + 1) % 3; updateBtnStates() } }
        
        controls.addView(btnShuffle)
        controls.addView(iconBtn(R.drawable.ic_prev, 56) { musicService?.playPrev() })
        btnPlayPause = iconBtn(R.drawable.ic_play, 72) { musicService?.togglePlayPause() }
        controls.addView(btnPlayPause)
        controls.addView(iconBtn(R.drawable.ic_next, 56) { musicService?.playNext() })
        controls.addView(btnRepeat)
        playerPanel.addView(controls)

        rootLayout.addView(playerPanel)
        setContentView(rootLayout)
    }

    private fun iconBtn(res: Int, size: Int, action: () -> Unit): ImageView {
        return ImageView(this).apply {
            setImageResource(res)
            layoutParams = LinearLayout.LayoutParams(size, size).apply { marginStart = dp(12); marginEnd = dp(12) }
            setColorFilter(MainActivity.DriveDeckTheme.accent)
            isClickable = true
            setOnClickListener { action() }
        }
    }

    private fun updateUI() {
        musicService?.getTrack()?.let { track ->
            trackTitle.text = track.title
            trackArtist.text = track.artist
            seekBar.max = musicService!!.getDur()
            totalTime.text = formatTime(musicService!!.getDur())
            updateBtnStates()
        }
    }

    private fun updateBtnStates() {
        musicService?.let {
            btnPlayPause.setImageResource(if (it.getPlaying()) R.drawable.ic_pause else R.drawable.ic_play)
            btnShuffle.setColorFilter(if (it.isShuffle) MainActivity.DriveDeckTheme.accent else MainActivity.DriveDeckTheme.textSecondary)
            btnRepeat.setColorFilter(if (it.repeatMode > 0) MainActivity.DriveDeckTheme.accent else MainActivity.DriveDeckTheme.textSecondary)
        }
    }

    private fun startProgressUpdater() {
        handler.post(object : Runnable {
            override fun run() {
                if (isBound) {
                    seekBar.progress = musicService!!.getPos()
                    currentTime.text = formatTime(musicService!!.getPos())
                }
                handler.postDelayed(this, 1000)
            }
        })
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun formatTime(ms: Int): String {
        val m = ms / 1000 / 60; val s = ms / 1000 % 60
        return String.format(Locale.getDefault(), "%d:%02d", m, s)
    }
}
