package com.example.travelock.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun DestinationVisitBadge(isLocked: Boolean, isEnrolled: Boolean) {
    val planned = isLocked && isEnrolled
    val (label, icon) = when {
        !isLocked -> "Visited" to Icons.Default.LockOpen
        planned -> "Enrolled" to Icons.Default.EventAvailable
        else -> "Locked" to Icons.Default.Lock
    }

    Surface(
        shape = CircleShape,
        color = when {
            planned -> MaterialTheme.colorScheme.primaryContainer
            isLocked -> Color.Black.copy(alpha = 0.65f)
            else -> Color.Blue.copy(alpha = 0.65f)
        },
        contentColor = if (planned) MaterialTheme.colorScheme.onPrimaryContainer else Color.White,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}
