package com.example.travelock.ui.components

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal fun formatRelativeTimestamp(createdAt: Instant): String {
    val now = Instant.now()
    val age = Duration.between(createdAt, now)
    return when {
        age.toMinutes() < 1 -> "Just now"
        age.toMinutes() < 60 -> "${age.toMinutes()}m ago"
        age.toHours() < 24 -> "${age.toHours()}h ago"
        age.toDays() < 7 -> "${age.toDays()}d ago"
        else -> {
            val zone = ZoneId.systemDefault()
            val date = createdAt.atZone(zone)
            val pattern = if (date.year == now.atZone(zone).year) "MMM d" else "MMM d, yyyy"
            DateTimeFormatter.ofPattern(pattern).format(date)
        }
    }
}
