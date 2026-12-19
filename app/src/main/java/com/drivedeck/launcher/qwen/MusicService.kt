package com.drivedeck.launcher.qwen

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.MediaPlayer
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.provider.MediaStore
import androidx.core.app.NotificationCompat

class MusicService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var tracks: List<MainActivity.Track> = emptyList()
    private var currentIndex = 0
    var isPlaying = false
        private set
    var isShuffle = false
    var repeatMode = 0 // 0: No repeat, 1: Repeat all, 2: Repeat one

    private val binder = LocalBinder()

    inner class LocalBinder : Binder() {
        fun getService(): MusicService = this@MusicService
    }

    override fun onBind(intent: Intent): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    fun setTracks(newTracks: List<MainActivity.Track>) {
        tracks = newTracks
    }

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
                    0 -> if (currentIndex < tracks.size - 1) playNext() else stopSelf()
                }
            }
            prepare()
            start()
            isPlaying = true
        }
        startForeground(1, buildNotification(track))
    }

    fun togglePlayPause() {
        mediaPlayer?.let {
            if (it.isPlaying) { it.pause(); isPlaying = false } 
            else { it.start(); isPlaying = true }
        }
        updateNotification()
    }

    fun playNext() {
        if (tracks.isEmpty()) return
        val nextIndex = if (isShuffle) (0 until tracks.size).random() else (currentIndex + 1) % tracks.size
        playTrack(nextIndex)
    }

    fun playPrev() {
        if (tracks.isEmpty()) return
        mediaPlayer?.let {
            if (it.currentPosition > 3000) { it.seekTo(0); return }
        }
        val prevIndex = if (isShuffle) (0 until tracks.size).random() else if (currentIndex == 0) tracks.size - 1 else currentIndex - 1
        playTrack(prevIndex)
    }

    fun seekTo(position: Int) { mediaPlayer?.seekTo(position) }
    fun getCurrentPosition(): Int = mediaPlayer?.currentPosition ?: 0
    fun getDuration(): Int = mediaPlayer?.duration ?: 0
    fun getCurrentTrack(): MainActivity.Track? = if (tracks.isNotEmpty()) tracks[currentIndex] else null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel("MUSIC_CHANNEL", "Music Playback", NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(track: MainActivity.Track): android.app.Notification {
        val playPauseAction = if (isPlaying) "Pause" else "Play"
        return NotificationCompat.Builder(this, "MUSIC_CHANNEL")
            .setContentTitle(track.title)
            .setContentText(track.artist)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(isPlaying)
            .build()
    }

    private fun updateNotification() {
        getCurrentTrack()?.let {
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(1, buildNotification(it))
        }
    }
}
