package com.example.travelock.ui.visit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.travelock.data.model.Destination
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.CancellationException

@Composable
internal fun CompletedVisitCard(destination: Destination, unlockedAt: Instant, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (destination.image.isNotBlank()) {
                Surface(shape = MaterialTheme.shapes.medium) {
                    AsyncImage(
                        model = destination.image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp),
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(destination.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Unlocked ${visitDate(unlockedAt)}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary)
                    Text("Visited", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private data class VisitDetails(
    val completedAt: Instant? = null,
    val photo: ByteArray? = null,
    val loading: Boolean = true,
    val failed: Boolean = false,
)

@Composable
internal fun CompletedVisitDetails(destination: Destination, controller: VisitFlowController, justUnlocked: Boolean) {
    key(controller, destination.destinationId) {
        var retry by remember { mutableIntStateOf(0) }
        val details by produceState(VisitDetails(), retry) {
            value = value.copy(loading = true, failed = false)
            try {
                val visit = controller.getCompletedVisit(destination.destinationId)
                value = value.copy(completedAt = visit?.completedAt)
                value = value.copy(photo = visit?.let { controller.getCompletedPhoto(it) }, loading = false)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                value = value.copy(loading = false, failed = true)
            }
        }

        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(if (justUnlocked) "Destination unlocked!" else "Visit saved", style = MaterialTheme.typography.titleMedium)
                    details.completedAt?.let {
                        Text("Verified ${visitDate(it, includeTime = true)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        when {
            details.loading -> {
                Text("Loading your visit photo…", style = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            details.failed -> Column {
                Text("Could not load your visit details.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { retry++ }) { Text("Retry visit details") }
            }
            details.photo != null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your visit photo", style = MaterialTheme.typography.titleSmall)
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    AsyncImage(
                        model = details.photo,
                        contentDescription = "Visit photo from ${destination.name}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(192.dp),
                    )
                }
            }
            else -> Text("No visit photo available.", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AboutCompletedDestination(destination, controller)
    }
}

@Composable
private fun AboutCompletedDestination(destination: Destination, controller: VisitFlowController) {
    val location by produceState<String?>(null, controller, destination.locationId) {
        value = try {
            controller.getLocationName(destination.locationId)?.trim()?.takeIf { it.isNotEmpty() }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }
    val description = destination.description.trim()
        .takeIf { it.isNotEmpty() && !it.equals(destination.name.trim(), ignoreCase = true) }
    if (location == null && description == null) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("About this destination", style = MaterialTheme.typography.titleMedium)
        location?.let { name ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary)
                Text(name, style = MaterialTheme.typography.labelLarge)
            }
        }
        description?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun visitDate(instant: Instant, includeTime: Boolean = false): String {
    val formatter = if (includeTime) DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        else DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    return formatter.withZone(ZoneId.systemDefault()).format(instant)
}
