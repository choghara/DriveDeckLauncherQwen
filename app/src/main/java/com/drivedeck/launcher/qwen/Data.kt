package com.drivedeck.launcher.qwen

data class Track(val id: Long, val title: String, val artist: String, val path: String, val duration: Int, val art: ByteArray? = null)
