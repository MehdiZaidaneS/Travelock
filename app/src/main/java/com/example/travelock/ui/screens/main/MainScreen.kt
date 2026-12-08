
package com.example.travelock.ui.screens.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp

import com.example.travelock.data.model.Location
import com.example.travelock.data.model.Destination
import com.example.travelock.data.model.UserUnlock
import com.example.travelock.data.repository.LocationRepository
import com.example.travelock.data.repository.UserUnlockRepository
import com.example.travelock.data.repository.UserEnrolmentRepository
import com.example.travelock.data.location.DeviceLocationResult
import com.example.travelock.data.repository.DestinationRepository
import com.example.travelock.ui.components.DiscountCard
import com.example.travelock.ui.components.DestinationCard

import com.example.travelock.ui.components.ExtendedLocationCard
import com.example.travelock.ui.components.LocationCard
import com.example.travelock.ui.components.TravelockSearchBar
import com.example.travelock.ui.visit.VisitFlowActions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch


@Composable
fun MainScreen(
    locationRepository: LocationRepository = remember { LocationRepository() },
    unlockRepository: UserUnlockRepository = remember { UserUnlockRepository() },
    destinationRepository: DestinationRepository = remember { DestinationRepository() },
    enrolmentRepository: UserEnrolmentRepository = remember { UserEnrolmentRepository() },
    visitActions: VisitFlowActions? = null,
    modifier: Modifier = Modifier,
    currentLocation: DeviceLocationResult?
) {
    val unlockRevision = visitActions?.revision ?: 0
    var searchQuery by remember { mutableStateOf("") }
    var showAllLocations by rememberSaveable { mutableStateOf(false) }
    val searchTerm = searchQuery.trim()
    val isSearching = !showAllLocations && searchTerm.isNotEmpty()
    val listState = rememberLazyListState()
    val allLocationsListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var locations by remember {
        mutableStateOf<List<Location>>(emptyList())
    }
    var isLoadingCatalogue by remember { mutableStateOf(true) }
    var catalogueFailed by remember { mutableStateOf(false) }
    var catalogueRetry by remember { mutableIntStateOf(0) }

    var discounts by remember {
        mutableStateOf<List<Destination>>(emptyList())
    }

    var selectedLocation by remember {
        mutableStateOf<Location?>(null)
    }

    var unlockedDestinationIds by remember {
        mutableStateOf<Set<String>>(emptySet())
    }

    var isLoadingUnlocks by remember {
        mutableStateOf(true)
    }

    var unlockError by remember {
        mutableStateOf<String?>(null)
    }
    var completedVisits by remember { mutableStateOf<List<UserUnlock>>(emptyList()) }
    var selectedVisitTab by rememberSaveable { mutableStateOf(VisitListTab.PLANNED) }
    var unlockRetry by remember { mutableStateOf(0) }
    var enrolledDestinations by remember { mutableStateOf<List<Destination>>(emptyList()) }
    val enrolledDestinationIds = remember(enrolledDestinations) {
        enrolledDestinations.map { it.destinationId }.toSet()
    }
    var isLoadingEnrolments by remember { mutableStateOf(true) }
    var enrolmentError by remember { mutableStateOf<String?>(null) }
    var enrolmentRetry by remember { mutableStateOf(0) }
    LaunchedEffect(enrolmentRepository, unlockRevision, enrolmentRetry) {
        try {
            isLoadingEnrolments = true
            enrolmentError = null
            enrolledDestinations = enrolmentRepository.getMyEnrolmentsWithDestinations().mapNotNull { it.destination }
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (_: Exception) {
            enrolmentError = "Could not load your enrolled destinations."
        } finally {
            isLoadingEnrolments = false
        }
    }

    // CURRENT DEVICE LOCATION
    val availableLocation =
        currentLocation as? DeviceLocationResult.Available

    // GET USER UNLOCKS
    LaunchedEffect(unlockRepository, unlockRevision, unlockRetry) {
        try {
            isLoadingUnlocks = true
            unlockError = null

            val unlocks = unlockRepository.getMyUnlocksWithDestinations()

            unlockedDestinationIds = unlocks
                .map { it.destinationId }
                .toSet()
            completedVisits = unlocks.filter { it.destination != null }
                .sortedByDescending { it.unlockedAt }.distinctBy { it.destinationId }

        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (_: Exception) {
            unlockError = "Could not load your completed destinations."
        } finally {
            isLoadingUnlocks = false
        }
    }

    LaunchedEffect(destinationRepository) {
        discounts = try {
            destinationRepository.getDestinationsWithDiscounts()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            emptyList()
        }
    }

    LaunchedEffect(locationRepository, availableLocation?.latitude, availableLocation?.longitude, catalogueRetry) {
        isLoadingCatalogue = true
        catalogueFailed = false
        try {
            locations = locationRepository.searchLocations(
                query = "",
                userLatitude = availableLocation?.latitude,
                userLongitude = availableLocation?.longitude,
            )
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            catalogueFailed = true
        } finally {
            isLoadingCatalogue = false
        }
    }

    val nearbyLocations = remember(locations, unlockedDestinationIds) {
        locations.filter { location ->
            location.destinations.any { it.destinationId !in unlockedDestinationIds }
        }.take(3)
    }
    val displayedLocations = when {
        showAllLocations -> locations
        isSearching -> locations.filter { it.name.contains(searchTerm, ignoreCase = true) }
        else -> nearbyLocations
    }
    val matchingDestinations = if (isSearching) {
        locations.flatMap { it.destinations }.filter { it.name.contains(searchTerm, ignoreCase = true) }
    } else {
        emptyList()
    }
    val availableDiscounts = discounts.filter { it.destinationId !in unlockedDestinationIds }

    // CHECK IF DESTINATION IS UNLOCKED
    fun isUnlocked(destinationId: String): Boolean {
        return destinationId in unlockedDestinationIds
    }

    BackHandler(enabled = showAllLocations) {
        if (selectedLocation != null) selectedLocation = null else showAllLocations = false
    }

    // EXTENDED LOCATION SCREEN
    if (selectedLocation != null) {
        val location = selectedLocation!!

        val unlockedCount = location.destinations.count { destination ->
            destination.destinationId in unlockedDestinationIds
        }

        val isCompleted = unlockedCount == location.destinations.size

        ExtendedLocationCard(
            location = location,
            unlockedDestinationIds = unlockedDestinationIds,
            enrolledDestinationIds = enrolledDestinationIds,
            isLocked = !isCompleted,
            onBack = {
                selectedLocation = null
            },
            onDestinationSelected = { destination ->
                visitActions?.onOpenDestination?.invoke(destination, isUnlocked(destination.destinationId))
            },
            modifier = modifier
        )

        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = if (showAllLocations) allLocationsListState else listState,
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (!showAllLocations) {
            item(key = "explore_search") {
                TravelockSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholderText = "Search locations or destinations",
                )
            }
        }

        if (!showAllLocations && !isSearching) {
            yourVisitsSection(
                selectedTab = selectedVisitTab,
                onTabSelected = { selectedVisitTab = it },
                planned = enrolledDestinations.filter { it.destinationId !in unlockedDestinationIds },
                completed = completedVisits,
                loading = isLoadingUnlocks || (selectedVisitTab == VisitListTab.PLANNED && isLoadingEnrolments),
                error = unlockError ?: enrolmentError.takeIf { selectedVisitTab == VisitListTab.PLANNED },
                onRetry = { unlockRetry++; enrolmentRetry++ },
                onOpenDestination = { destination, unlocked ->
                    visitActions?.onOpenDestination?.invoke(destination, unlocked)
                },
                onBrowseDestinations = {
                    focusManager.clearFocus()
                    // Search, visit tabs, and the empty Planned state precede the locations heading.
                    scope.launch { listState.animateScrollToItem(3) }
                },
            )
        }

        item(key = "explore_locations_heading") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (showAllLocations) {
                    IconButton(onClick = { showAllLocations = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Explore")
                    }
                }
                Text(
                    text = when {
                        showAllLocations -> "All locations"
                        isSearching && !isLoadingCatalogue && !catalogueFailed ->
                            "Search results (${displayedLocations.size + matchingDestinations.size})"
                        isSearching -> "Search results"
                        availableLocation != null -> "Nearby locations"
                        else -> "Discover locations"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                if (!showAllLocations && !isSearching && !catalogueFailed && locations.isNotEmpty()) {
                    TextButton(onClick = {
                        focusManager.clearFocus()
                        showAllLocations = true
                    }) {
                        Text("See all locations")
                    }
                }
            }
        }

        when {
            isLoadingUnlocks || isLoadingCatalogue -> item {
                CircularProgressIndicator()
            }
            catalogueFailed -> item {
                Column {
                    Text("Could not load destinations.", color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { catalogueRetry++ }) { Text("Retry") }
                }
            }
            displayedLocations.isEmpty() && matchingDestinations.isEmpty() -> item {
                Text(
                    text = when {
                        isSearching -> "No locations or destinations found."
                        showAllLocations -> "No locations to explore."
                        else -> "No new locations to explore."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> {
                items(displayedLocations, key = { it.locationId }) { location ->
                    LocationCard(
                        location = location,
                        unlockedDestinationIds = unlockedDestinationIds,
                        isLocked = location.destinations.any { !isUnlocked(it.destinationId) },
                        userLatitude = availableLocation?.latitude,
                        userLongitude = availableLocation?.longitude,
                        onViewDetails = { selectedLocation = location },
                    )
                }
                items(matchingDestinations, key = { "search_destination_${it.destinationId}" }) { destination ->
                    DestinationCard(
                        destination = destination,
                        isLocked = !isUnlocked(destination.destinationId),
                        isEnrolled = destination.destinationId in enrolledDestinationIds,
                        onClick = {
                            focusManager.clearFocus()
                            visitActions?.onOpenDestination?.invoke(destination, isUnlocked(destination.destinationId))
                        },
                    )
                }
            }
        }

        if (!showAllLocations && !isSearching && !isLoadingUnlocks && availableDiscounts.isNotEmpty()) {
            item(key = "promotions_heading") {
                Text("Promotions", style = MaterialTheme.typography.titleLarge)
            }
            item(key = "promotions_cards") {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                ) {
                    items(availableDiscounts, key = { it.destinationId }) { destination ->
                        DiscountCard(
                            destination = destination,
                            isLocked = true,
                            isEnrolled = destination.destinationId in enrolledDestinationIds,
                            onClick = { visitActions?.onOpenDestination?.invoke(destination, isUnlocked(destination.destinationId)) },
                            modifier = Modifier.width(280.dp),
                        )
                    }
                }
            }
        }
    }
}
