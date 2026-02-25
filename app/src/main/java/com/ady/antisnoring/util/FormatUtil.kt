package com.ady.antisnoring.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtil {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    fun formatDuration(ms: Long): String {
        if (ms < 0) return "00:00"
        val totalSeconds = ms / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%02d:%02d".format(minutes, seconds)
    }

    fun formatDate(epochMs: Long): String = dateFormat.format(Date(epochMs))
}
