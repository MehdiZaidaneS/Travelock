package com.example.travelock.ui.screens.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.travelock.ui.components.primaryActionColors
import com.example.travelock.data.model.Destination
import com.example.travelock.data.model.UserUnlock
import com.example.travelock.ui.components.DestinationCard
import com.example.travelock.ui.visit.CompletedVisitCard

enum class VisitListTab { PLANNED, COMPLETED }

/** Uses the home list's scrolling and the shared destination card/sheet. */
fun LazyListScope.yourVisitsSection(
    selectedTab: VisitListTab,
    onTabSelected: (VisitListTab) -> Unit,
    planned: List<Destination>,
    completed: List<UserUnlock>,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onOpenDestination: (Destination, Boolean) -> Unit,
    onBrowseDestinations: () -> Unit,
) {
    val isCompleted = selectedTab == VisitListTab.COMPLETED
    item(key = "your_visits_heading") {
        Column {
            Text("Your visits", style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 12.dp))
            SecondaryTabRow(selectedTabIndex = selectedTab.ordinal) {
                VisitListTab.entries.forEach { tab ->
                    Tab(selected = selectedTab == tab, onClick = { onTabSelected(tab) },
                        text = { Text(if (tab == VisitListTab.PLANNED) "Planned" else "Completed") })
                }
            }
        }
    }
    when {
        loading -> item(key = "visits_loading") {
            Column {
                LinearProgressIndicator()
                Text("Loading your visits…", style = MaterialTheme.typography.bodyMedium)
            }
        }
        error != null -> item(key = "visits_error") {
            Column {
                Text(error, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRetry) { Text("Retry visits") }
            }
        }
        else -> {
            val isEmpty = if (isCompleted) completed.isEmpty() else planned.isEmpty()
            if (isEmpty) item(key = "visits_empty") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isCompleted) "Your completed destinations will appear here after you verify a visit."
                            else "No planned visits yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!isCompleted) {
                        Button(
                            onClick = onBrowseDestinations,
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = primaryActionColors(),
                        ) { Text("Browse destinations") }
                    }
                }
            }
            if (isCompleted) {
                items(completed, key = { "visit_completed_${it.unlockId}" }) { unlock ->
                    val destination = unlock.destination ?: return@items
                    CompletedVisitCard(destination, unlock.unlockedAt) { onOpenDestination(destination, true) }
                }
            } else {
                items(planned, key = { "visit_planned_${it.destinationId}" }) { destination ->
                    DestinationCard(
                        destination = destination,
                        isLocked = true,
                        isEnrolled = true,
                        onClick = { onOpenDestination(destination, false) },
                    )
                }
            }
        }
    }
}
