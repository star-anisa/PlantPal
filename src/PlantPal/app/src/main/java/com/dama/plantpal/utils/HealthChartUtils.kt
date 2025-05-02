package com.dama.plantpal.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

fun daysBetween(date1: Date, date2: Date): Int {
    val diff = date2.time - date1.time
    return TimeUnit.MILLISECONDS.toDays(diff).toInt()
}

fun formatHealthDate(timestamp: String?): String {
    if (timestamp.isNullOrEmpty()) return "Not available"

    return try {
        val dateFormat = SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault()).apply {
            isLenient = false
        }
        val date = dateFormat.parse(timestamp)
        SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(date)
    } catch (e: Exception) {
        "--"
    }
}
