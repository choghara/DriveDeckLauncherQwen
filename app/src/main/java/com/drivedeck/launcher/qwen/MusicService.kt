package com.drivedeck.launcher.qwen

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.MediaPlayer
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

class MusicService : Service() {

    companion object {
        var nowPlaying: Track? = null
        var playing: Boolean = false
        var posMs: Int = 0
        var durMs: Int = 0
    }

    private var mediaPlayer: MediaPlayer? = null
    private var tracks: List<Track> = emptyList()
    private var currentIndex = 0
    private var _isPlaying = false
    var isShuffle = false
    var repeatMode = 0

    private val tickHandler = Handler(Looper.getMainLooper())
    private val tickRunnable = object : Runnable {
        override fun run() {
            posMs = mediaPlayer?.currentPosition ?: 0
            tickHandler.postDelayed(this, 500)
        }
    }

    private val binder = LocalBinder()
    inner class LocalBinder : Binder() { fun getService(): MusicService = this@MusicService }
    override fun onBind(intent: Intent): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val c = NotificationChannel("MUSIC_CHANNEL", "Music", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(c)
        }
    }

    override fun onDestroy() {
        tickHandler.removeCallbacks(tickRunnable)
        playing = false
        mediaPlayer?.release()
        super.onDestroy()
    }

    fun setTracks(t: List<Track>) { tracks = t }

    fun playTrack(index: Int) {
        if (tracks.isEmpty() || index < 0 || index >= tracks.size) return
        currentIndex = index
        val track = tracks[currentIndex]
        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(track.path)
            setOnCompletionListener {
                when (repeatMode) {
                    2 -> { seekTo(0); start() }
                    1 -> playNext()
                    0 -> if (currentIndex < tracks.size - 1) playNext() else { _isPlaying = false; playing = false }
                }
            }
            prepare(); start(); _isPlaying = true
        }
        nowPlaying = track; playing = true
        durMs = mediaPlayer?.duration ?: track.duration
        tickHandler.removeCallbacks(tickRunnable); tickHandler.post(tickRunnable)
        startForeground(1, notif(track))
    }

    fun togglePlayPause() {
        mediaPlayer?.let {
            if (it.isPlaying) { it.pause(); _isPlaying = false } else { it.start(); _isPlaying = true }
        }
        playing = _isPlaying
        if (_isPlaying) tickHandler.post(tickRunnable) else tickHandler.removeCallbacks(tickRunnable)
        updateNotif()
    }

    fun playNext() {
        if (tracks.isEmpty()) return
        playTrack(if (isShuffle) tracks.indices.random() else (currentIndex + 1) % tracks.size)
    }

    fun playPrev() {
        if (tracks.isEmpty()) return
        mediaPlayer?.let { if (it.currentPosition > 3000) { it.seekTo(0); return } }
        playTrack(if (isShuffle) tracks.indices.random() else if (currentIndex == 0) tracks.size - 1 else currentIndex - 1)
    }

    fun seekTo(p: Int) { mediaPlayer?.seekTo(p) }
    fun getPos(): Int = mediaPlayer?.currentPosition ?: 0
    fun getDur(): Int = mediaPlayer?.duration ?: 0
    fun getTrack(): Track? = tracks.getOrNull(currentIndex)
    fun getPlaying(): Boolean = _isPlaying

    private fun notif(t: Track): Notification =
        NotificationCompat.Builder(this, "MUSIC_CHANNEL")
            .setContentTitle(t.title).setContentText(t.artist)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(_isPlaying).build()

    private fun updateNotif() {
        getTrack()?.let {
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(1, notif(it))
        }
    }
}
