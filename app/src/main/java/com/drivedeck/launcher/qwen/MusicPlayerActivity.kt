package com.drivedeck.launcher.qwen

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.database.Cursor
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.util.Locale

class MusicPlayerActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var tracks: List<Track> = emptyList()
    private var currentTrackIndex = 0
    private var isPlaying = false

    private lateinit var trackTitle: TextView
    private lateinit var trackArtist: TextView
    private lateinit var currentTime: TextView
    private lateinit var totalTime: TextView
    private lateinit var seekBar: SeekBar
    private lateinit var playPauseBtn: TextView
    private lateinit var trackListContainer: LinearLayout

    private val updateProgress = object : Runnable {
        override fun run() {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) {
                    seekBar.progress = mp.currentPosition
                    currentTime.text = formatTime(mp.currentPosition)
                    handler.postDelayed(this, 1000)
                }
            }
        }
    }

    data class Track(val id: Long, val title: String, val artist: String, val path: String, val duration: Int)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = MainActivity.DriveDeckTheme.bgPrimary
        window.navigationBarColor = MainActivity.DriveDeckTheme.bgPrimary

        checkPermissionAndLoad()
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        handler.removeCallbacks(updateProgress)
    }

    private fun checkPermissionAndLoad() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(permission), 101)
        } else {
            loadTracks()
            buildUI()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            loadTracks()
            buildUI()
        } else {
            Toast.makeText(this, "Permission required to play music", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun loadTracks() {
        val trackList = mutableListOf<Track>()
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DURATION
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        var cursor: Cursor? = null
        try {
            cursor = contentResolver.query(uri, projection, selection, null, sortOrder)
            cursor?.let {
                val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val dataColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val durationColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

                while (it.moveToNext()) {
                    val id = it.getLong(idColumn)
                    val title = it.getString(titleColumn)
                    val artist = it.getString(artistColumn)
                    val data = it.getString(dataColumn)
                    val duration = it.getInt(durationColumn)

                    if (File(data).exists()) {
                        trackList.add(Track(id, title, artist ?: "Unknown Artist", data, duration))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            cursor?.close()
        }

        tracks = trackList
    }

    private fun buildUI() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(20), dp(24), dp(20))
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(MainActivity.DriveDeckTheme.bgPrimary, android.graphics.Color.parseColor("#0F1115"))
            )
        }

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(modernLabel("🎵 MUSIC PLAYER", 28f, true, MainActivity.DriveDeckTheme.accent))
        header.addView(LinearLayout(this).apply { layoutWeight = 1f })
        header.addView(dockButton("←", "BACK") { finish() })
        root.addView(header)

        // Body
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(20), 0, dp(20))
        }

        // Left: Track List
        val trackListScroll = android.widget.ScrollView(this)
        trackListContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, dp(12), 0)
        }

        if (tracks.isEmpty()) {
            trackListContainer.addView(modernLabel("No music found on device", 16f, false, MainActivity.DriveDeckTheme.textSecondary))
        } else {
            tracks.forEachIndexed { index, track ->
                val trackItem = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(16), dp(12), dp(16), dp(12))
                    background = roundedCard(MainActivity.DriveDeckTheme.bgSurface, 12f)
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { playTrack(index) }
                }
                trackItem.addView(modernLabel(track.title, 16f, true, MainActivity.DriveDeckTheme.textPrimary))
                trackItem.addView(modernLabel(track.artist, 12f, false, MainActivity.DriveDeckTheme.textSecondary))
                trackListContainer.addView(trackItem, LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(8)
                })
            }
        }

        trackListScroll.addView(trackListContainer)
        body.addView(trackListScroll, LinearLayout.LayoutParams(0, -1, 0.6f).apply { marginEnd = dp(16) })

        // Right: Player Controls
        val playerPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = roundedCard(MainActivity.DriveDeckTheme.bgSurface, 24f)
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }

        trackTitle = modernLabel("Select a track", 24f, true, MainActivity.DriveDeckTheme.textPrimary).apply {
            gravity = Gravity.CENTER
        }
        playerPanel.addView(trackTitle)

        trackArtist = modernLabel("", 16f, false, MainActivity.DriveDeckTheme.textSecondary).apply {
            gravity = Gravity.CENTER
        }
        playerPanel.addView(trackArtist, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        // Seek Bar
        seekBar = SeekBar(this).apply {
            max = 100
            progress = 0
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        mediaPlayer?.seekTo(progress)
                        currentTime.text = formatTime(progress)
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        playerPanel.addView(seekBar, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24) })

        // Time labels
        val timeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        currentTime = modernLabel("0:00", 12f, false, MainActivity.DriveDeckTheme.textSecondary)
        timeRow.addView(currentTime)
        timeRow.addView(LinearLayout(this).apply { layoutWeight = 1f })
        totalTime = modernLabel("0:00", 12f, false, MainActivity.DriveDeckTheme.textSecondary)
        timeRow.addView(totalTime)
        playerPanel.addView(timeRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })

        // Control buttons
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        controls.addView(controlButton("⏮", "Previous") { previousTrack() })
        controls.addView(controlButton("⏯", "Play/Pause") { togglePlayPause() }.apply {
            playPauseBtn = this
        })
        controls.addView(controlButton("⏭", "Next") { nextTrack() })
        playerPanel.addView(controls, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24) })

        body.addView(playerPanel, LinearLayout.LayoutParams(0, -1, 0.4f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))

        setContentView(root)
    }

    private fun playTrack(index: Int) {
        if (tracks.isEmpty() || index < 0 || index >= tracks.size) return

        currentTrackIndex = index
        val track = tracks[index]

        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(track.path)
            prepare()
            start()
            isPlaying = true
            seekBar.max = duration
            seekBar.progress = 0
            totalTime.text = formatTime(duration)
        }

        trackTitle.text = track.title
        trackArtist.text = track.artist
        playPauseBtn.text = "⏸"
        isPlaying = true

        handler.post(updateProgress)
    }

    private fun togglePlayPause() {
        mediaPlayer?.let { mp ->
            if (mp.isPlaying) {
                mp.pause()
                playPauseBtn.text = "▶"
                isPlaying = false
                handler.removeCallbacks(updateProgress)
            } else {
                mp.start()
                playPauseBtn.text = "⏸"
                isPlaying = true
                handler.post(updateProgress)
            }
        }
    }

    private fun nextTrack() {
        if (tracks.isEmpty()) return
        val nextIndex = (currentTrackIndex + 1) % tracks.size
        playTrack(nextIndex)
    }

    private fun previousTrack() {
        if (tracks.isEmpty()) return
        val prevIndex = if (currentTrackIndex == 0) tracks.size - 1 else currentTrackIndex - 1
        playTrack(prevIndex)
    }

    private fun controlButton(icon: String, description: String, action: () -> Unit): TextView {
        return TextView(this).apply {
            text = icon
            textSize = 36f
            setTextColor(MainActivity.DriveDeckTheme.accent)
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(12), dp(20), dp(12))
            contentDescription = description
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
    }

    private fun modernLabel(text: String, sizeSp: Float, isBold: Boolean = false,
                            color: Int = MainActivity.DriveDeckTheme.textPrimary): TextView {
        return TextView(this).apply {
            this.text = text
            this.textSize = sizeSp
            this.setTextColor(color)
            this.typeface = android.graphics.Typeface.create(
                if (isBold) "sans-serif-medium" else "sans-serif-light", android.graphics.Typeface.NORMAL)
            this.includeFontPadding = false
        }
    }

    private fun dockButton(icon: String, label: String, action: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(8), dp(10))
            background = roundedCard(MainActivity.DriveDeckTheme.bgSurface, 16f)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }

            addView(modernLabel(icon, 20f, false, MainActivity.DriveDeckTheme.accent),
                LinearLayout.LayoutParams(-2, -2).apply { bottomMargin = dp(4) })
            addView(modernLabel(label, 10f, true, MainActivity.DriveDeckTheme.textSecondary),
                LinearLayout.LayoutParams(-2, -2))
        }
    }

    private fun roundedCard(color: Int, radius: Float): android.graphics.drawable.GradientDrawable {
        return android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), android.graphics.Color.argb(30, 255, 255, 255))
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun formatTime(millis: Int): String {
        val minutes = millis / 1000 / 60
        val seconds = millis / 1000 % 60
        return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
}