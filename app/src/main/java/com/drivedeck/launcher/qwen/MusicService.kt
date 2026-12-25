package com.drivedeck.launcher.qwen

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.MediaPlayer
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class MusicService : Service() {

    companion object { var nowPlaying: Track? = null; var playing: Boolean = false }

    private var mediaPlayer: MediaPlayer? = null
    private var tracks: List<Track> = emptyList()
    private var currentIndex = 0
    private var _isPlaying = false
    var isShuffle = false
    var repeatMode = 0

    private val binder = LocalBinder()
    inner class LocalBinder : Binder() { fun getService(): MusicService = this@MusicService }
    override fun onBind(intent: Intent): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel("MUSIC_CHANNEL", "Music", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    fun setTracks(newTracks: List<Track>) { tracks = newTracks }

    fun playTrack(index: Int) {
        if (tracks.isEmpty() || index < 0 || index >= tracks.size) return
        currentIndex = index
        val track = tracks[currentIndex]
        nowPlaying = track; playing = true
        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(track.path)
            setOnCompletionListener {
                when (repeatMode) {
                    2 -> { seekTo(0); start() }
                    1 -> playNext()
                    0 -> if (currentIndex < tracks.size - 1) playNext() else stopSelf()
                }
            }
            prepare(); start(); _isPlaying = true
        }
        startForeground(1, NotificationCompat.Builder(this@MusicService, "MUSIC_CHANNEL")
            .setContentTitle(track.title).setContentText(track.artist)
            .setSmallIcon(android.R.drawable.ic_media_play).setOngoing(true).build())
    }

    fun togglePlayPause() {
        mediaPlayer?.let {
            if (it.isPlaying) { it.pause(); _isPlaying = false } else { it.start(); _isPlaying = true }
            playing = _isPlaying
        }
    }

    fun playNext() {
        if (tracks.isEmpty()) return
        playNextIndex(if (isShuffle) (0 until tracks.size).random() else (currentIndex + 1) % tracks.size)
    }

    fun playPrev() {
        if (tracks.isEmpty()) return
        mediaPlayer?.let { if (it.currentPosition > 3000) { it.seekTo(0); return } }
        playPrevIndex(if (isShuffle) (0 until tracks.size).random() else if (currentIndex == 0) tracks.size - 1 else currentIndex - 1)
    }
    
    private fun playNextIndex(i: Int) { currentIndex = i; playTrack(i) }
    private fun playPrevIndex(i: Int) { currentIndex = i; playTrack(i) }

    fun seekTo(pos: Int) { mediaPlayer?.seekTo(pos) }
    fun getPos(): Int = mediaPlayer?.currentPosition ?: 0
    fun getDur(): Int = mediaPlayer?.duration ?: 0
    fun getTrack(): Track? = if (tracks.isNotEmpty()) tracks[currentIndex] else null
    fun getPlaying(): Boolean = _isPlaying
}
