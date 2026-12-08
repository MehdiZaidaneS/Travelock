package com.example.travelock.ui.screens.map

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.AsyncImage
import com.example.travelock.data.location.DeviceLocationResult
import com.example.travelock.data.model.DestinationMapItem
import com.example.travelock.data.model.DestinationMapStatus
import com.example.travelock.data.model.Location
import com.example.travelock.data.model.RoutePoint
import com.example.travelock.data.repository.DestinationMapRepository
import com.example.travelock.data.repository.LocationRepository
import com.example.travelock.data.route.RoutePlanner
import com.example.travelock.ui.components.NextDestinationCard
import com.example.travelock.ui.viewmodel.LocationViewModel
import com.example.travelock.ui.visit.VisitFlowActions
import java.util.Locale
import kotlinx.coroutines.CancellationException
import androidx.compose.material.icons.filled.Straighten

@Composable
fun MapScreen(
    userId: String,
    visitActions: VisitFlowActions,
    locationViewModel: LocationViewModel,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val locationRepository = remember { LocationRepository() }

    var locations by remember(userId) {
        mutableStateOf<List<Location>>(emptyList())
    }
    var loadingLocations by remember(userId) { mutableStateOf(true) }
    var selectedLocationId by rememberSaveable(userId) {
        mutableStateOf<String?>(null)
    }
    var showLocations by rememberSaveable(userId) {
        mutableStateOf(false)
    }
    val mapRepository = remember { DestinationMapRepository() }
    val location by locationViewModel.currentLocation.collectAsState()
    val locating by locationViewModel.isLocating.collectAsState()
    var destinations by remember(userId) { mutableStateOf<List<DestinationMapItem>?>(null) }
    var loadingDestinations by remember(userId) { mutableStateOf(true) }
    var destinationError by remember(userId) { mutableStateOf(false) }
    var refreshDestinations by remember { mutableIntStateOf(0) }
    var permissionDenied by rememberSaveable { mutableStateOf(false) }
    var locationPermissionRevision by remember { mutableIntStateOf(0) }
    var centerOnFix by remember { mutableStateOf(false) }
    var centerRequest by remember { mutableIntStateOf(0) }
    var camera by rememberSaveable(userId) { mutableStateOf<DoubleArray?>(null) }
    var mapAttempt by remember { mutableIntStateOf(0) }
    var showDestinations by rememberSaveable(userId) { mutableStateOf(false) }
    var routeIds by rememberSaveable(
        userId,
        stateSaver = listSaver<List<String>, String>(
            save = { it },
            restore = { it },
        ),
    ) { mutableStateOf(emptyList()) }

    val locationPermissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    )

    fun hasLocationPermission() = locationPermissions.any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionDenied = !hasLocationPermission()
        centerOnFix = !permissionDenied
        locationPermissionRevision++
        locationViewModel.refreshLocation()
    }

    LaunchedEffect(lifecycle, locationViewModel, locationPermissionRevision) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            locationViewModel.trackMapLocation()
        }
    }

    DisposableEffect(lifecycle, locationViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                locationViewModel.refreshLocation()
                refreshDestinations++
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(userId) {
        loadingLocations = true
        try {
            locations = locationRepository.getLocations()
        } finally {
            loadingLocations = false
        }
    }

    LaunchedEffect(
        userId,
        visitActions.revision,
        refreshDestinations,
        selectedLocationId,
    ) {
        loadingDestinations = true
        destinationError = false

        try {
            val result = mapRepository.getMapData(selectedLocationId)
            check(result.userId == userId)
            destinations = result.destinations
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            destinationError = true
        } finally {
            loadingDestinations = false
        }
    }

    LaunchedEffect(location, locating, centerOnFix) {
        if (location is DeviceLocationResult.Available) {
            permissionDenied = false
            if (centerOnFix) centerRequest++
        }
        if (location is DeviceLocationResult.Available || !locating) {
            centerOnFix = false
        }
    }

    val mapItems = destinations.orEmpty()
    val fix = location as? DeviceLocationResult.Available

    // Destinations in the planned route, preserving route order.
    val routeStops = remember(mapItems, routeIds) {
        val itemsById = mapItems.associateBy {
            it.destination.destinationId
        }
        routeIds.mapNotNull { itemsById[it] }
    }

    // First destination in the route that hasn't been unlocked.
    val nextDestination = routeStops.firstOrNull {
        it.status != DestinationMapStatus.UNLOCKED
    }

    // Check whether every destination in the route is unlocked.
    val routeCompleted =
        routeIds.isNotEmpty() &&
                routeStops.size == routeIds.size &&
                routeStops.all {
                    it.status == DestinationMapStatus.UNLOCKED
                }

    val route = remember(mapItems, routeIds, fix) {
        val itemsById = mapItems.associateBy { it.destination.destinationId }
        val stops = routeIds.mapNotNull { itemsById[it]?.destination }
        if (stops.isEmpty()) null else RoutePlanner.createRoute(
            stops,
            fix?.let { RoutePoint(it.latitude, it.longitude) },
        )
    }

    // Keep last-known pins visible during a refresh. Only open details once
    // their personal status has been fetched successfully.
    val canOpenDestination = !loadingDestinations && !destinationError
    val openDestination: (DestinationMapItem) -> Unit = { item ->
        showDestinations = false
        visitActions.onOpenDestination(
            item.destination,
            item.status == DestinationMapStatus.UNLOCKED,
        )
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            DestinationMap(
                items = mapItems,
                route = route,
                location = fix,
                centerRequest = centerRequest,
                savedCamera = camera,
                onCameraChanged = { camera = it },
                attempt = mapAttempt,
                onRetry = { mapAttempt++ },
                onSelect = { if (canOpenDestination) openDestination(it) },
                modifier = Modifier.fillMaxSize(),
            )
        }
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    MapStatus(DestinationMapStatus.LOCKED)
                    MapStatus(DestinationMapStatus.ENROLLED)
                    MapStatus(DestinationMapStatus.UNLOCKED)
                }
                when {
                    destinationError -> TextButton(onClick = { refreshDestinations++ }) {
                        Text("Retry loading destinations")
                    }
                    loadingDestinations -> MapMessage("Loading destinations…")
                    mapItems.isEmpty() -> MapMessage("No destinations available")
                }
                when {
                    locating && fix == null -> MapMessage("Finding your location…")
                    location == DeviceLocationResult.ServicesDisabled -> TextButton(
                        onClick = { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
                    ) { Text("Turn on device location") }
                    permissionDenied && location == DeviceLocationResult.PermissionRequired -> TextButton(
                        onClick = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    "package:${context.packageName}".toUri(),
                                )
                            )
                        },
                    ) { Text("Allow location in settings") }
                    location == DeviceLocationResult.Unavailable -> MapMessage("Location unavailable. Try again.")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        enabled = !locating || fix != null,
                        onClick = {
                            if (hasLocationPermission()) {
                                if (fix != null) centerRequest++ else centerOnFix = true
                                locationViewModel.refreshLocation(forceRefresh = true)
                            } else {
                                permission.launch(locationPermissions)
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            Icons.Default.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text("My location", Modifier.padding(start = 6.dp))
                    }
                    Button(
                        modifier = Modifier.weight(1f),
                        enabled = !loadingLocations && locations.isNotEmpty(),
                        onClick = { showLocations = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                    ) {
                        Text("Locations")
                    }
                }
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = selectedLocationId != null &&
                            mapItems.isNotEmpty() &&
                            !loadingDestinations &&
                            !destinationError,
                    onClick = {
                        showDestinations = true
                    },
                ) {
                    Text("Choose destinations")
                }

                // Next destination information
                when {
                    routeIds.isEmpty() -> {
                        MapMessage("Plan a route to see your next destination.")
                    }

                    loadingDestinations -> {
                        MapMessage("Updating your route...")
                    }

                    routeCompleted -> {
                        // All destinations are unlocked.
                        // Keep the route visible, but hide the next destination card.
                    }

                    nextDestination == null -> {
                        MapMessage("Unable to determine the next destination.")
                    }

                    nextDestination.status == DestinationMapStatus.SIGN_IN_REQUIRED -> {
                        MapMessage("Sign in to check your destination unlock status.")
                    }

                    else -> {
                        val destination = nextDestination.destination

                        val distance = fix?.let {
                            distanceMeters(
                                fromLatitude = it.latitude,
                                fromLongitude = it.longitude,
                                toLatitude = destination.latitude,
                                toLongitude = destination.longitude,
                            )
                        } ?: 0.0

                        NextDestinationCard(
                            destinationName = destination.name,
                            distanceMeters = distance,
                            remainingStops = routeStops.count {
                                it.status != DestinationMapStatus.UNLOCKED
                            },
                            onClose = {
                                routeIds = emptyList()
                            },
                        )
                    }
                }
            }
        }
    }

    if (showLocations) {
        MapLocationsSheet(
            locations = locations,
            selectedLocationId = selectedLocationId,
            loading = loadingLocations,
            onSelect = { locationId ->
                selectedLocationId = locationId
                showLocations = false
                routeIds = emptyList()
                showDestinations = true
            },
            onDismiss = {
                showLocations = false
            },
        )
    }

    if (showDestinations) {
        MapDestinationsSheet(
            items = mapItems,
            routeIds = routeIds,
            routeDistance = null,
            destinationError = destinationError,
            canOpenDestination = canOpenDestination,
            onRefresh = {
                refreshDestinations++
            },
            onOpen = { item ->
                openDestination(item)
            },
            onToggleStop = { destinationId ->
                routeIds = if (destinationId in routeIds) {
                    routeIds - destinationId
                } else {
                    routeIds + destinationId
                }
            },
            onClearRoute = {
                routeIds = emptyList()
            },
            onCreateRoute = {
                val selectedItems = mapItems.filter {
                    it.destination.destinationId in routeIds
                }

                routeIds = createNearestStopOrder(
                    items = selectedItems,
                    startLatitude = fix?.latitude,
                    startLongitude = fix?.longitude,
                )

                showDestinations = false
            },
            onDismiss = {
                showDestinations = false
            },
        )
    }
}

private fun createNearestStopOrder(
    items: List<DestinationMapItem>,
    startLatitude: Double?,
    startLongitude: Double?,
): List<String> {
    if (items.isEmpty()) return emptyList()

    val remaining = items.toMutableList()
    val orderedIds = mutableListOf<String>()

    var currentLatitude = startLatitude
    var currentLongitude = startLongitude

    if (currentLatitude == null || currentLongitude == null) {
        val first = remaining.removeAt(0)
        orderedIds += first.destination.destinationId
        currentLatitude = first.destination.latitude
        currentLongitude = first.destination.longitude
    }

    while (remaining.isNotEmpty()) {
        val nearest = remaining.minByOrNull { item ->
            distanceMeters(
                fromLatitude = currentLatitude!!,
                fromLongitude = currentLongitude!!,
                toLatitude = item.destination.latitude,
                toLongitude = item.destination.longitude,
            )
        } ?: break

        remaining.remove(nearest)
        orderedIds += nearest.destination.destinationId

        currentLatitude = nearest.destination.latitude
        currentLongitude = nearest.destination.longitude
    }

    return orderedIds
}

private fun distanceMeters(
    fromLatitude: Double,
    fromLongitude: Double,
    toLatitude: Double,
    toLongitude: Double,
): Double {
    val earthRadiusMeters = 6_371_000.0

    val lat1 = Math.toRadians(fromLatitude)
    val lat2 = Math.toRadians(toLatitude)
    val deltaLat = Math.toRadians(toLatitude - fromLatitude)
    val deltaLon = Math.toRadians(toLongitude - fromLongitude)

    val a = kotlin.math.sin(deltaLat / 2) * kotlin.math.sin(deltaLat / 2) +
            kotlin.math.cos(lat1) * kotlin.math.cos(lat2) *
            kotlin.math.sin(deltaLon / 2) * kotlin.math.sin(deltaLon / 2)

    return 2 * earthRadiusMeters * kotlin.math.asin(
        kotlin.math.sqrt(a.coerceIn(0.0, 1.0))
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MapLocationsSheet(
    locations: List<Location>,
    selectedLocationId: String?,
    loading: Boolean,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                bottom = 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    "Locations",
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            item {
                TextButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSelect(null) },
                ) {
                    Text(
                        if (selectedLocationId == null) {
                            "✓ All locations"
                        } else {
                            "All locations"
                        },
                    )
                }
            }

            if (loading) {
                item {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                items(
                    items = locations,
                    key = { it.locationId },
                ) { location ->
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onSelect(location.locationId) },
                    ) {
                        Text(
                            if (selectedLocationId == location.locationId) {
                                "✓ ${location.name}"
                            } else {
                                location.name
                            },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapDestinationsSheet(
    items: List<DestinationMapItem>,
    routeIds: List<String>,
    routeDistance: Double?,
    destinationError: Boolean,
    canOpenDestination: Boolean,
    onRefresh: () -> Unit,
    onOpen: (DestinationMapItem) -> Unit,
    onToggleStop: (String) -> Unit,
    onClearRoute: () -> Unit,
    onCreateRoute: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val configuration = LocalConfiguration.current

    val locale = ConfigurationCompat
        .getLocales(configuration)[0] ?: Locale.ROOT

    val distanceText = routeDistance?.let {
        if (it < 1000) {
            "${it.toInt()} m"
        } else {
            String.format(locale, "%.1f km", it / 1000)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = colors.onSurfaceVariant.copy(alpha = 0.35f)
            )
        },
        shape = RoundedCornerShape(
            topStart = 28.dp,
            topEnd = 28.dp,
        ),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // HEADER
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "YOUR NEXT ADVENTURE",
                            style = typography.labelSmall,
                            color = colors.primary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                        )

                        Text(
                            text = "Explore Helsinki",
                            style = typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )

                        Text(
                            text = "${items.size} places waiting to be discovered",
                            style = typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceVariant,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(onClick = onDismiss),
                        ) {
                            Text(
                                text = "✕",
                                style = typography.titleMedium,
                            )
                        }
                    }
                }
            }

            // ROUTE BUILDER
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = colors.primaryContainer,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Route,
                                        contentDescription = null,
                                        tint = colors.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "CREATE TRAVEL PLAN",
                                        style = typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onPrimaryContainer,
                                    )
                                }

                                Spacer(Modifier.height(6.dp))

                                Text(
                                    text = if (routeIds.isEmpty()) {
                                        "Where to go next?"
                                    } else {
                                        "${routeIds.size} stops selected"
                                    },
                                    style = typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onPrimaryContainer,
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                RouteInfoChip(
                                    //emoji = "📍",
                                    icon = Icons.Default.Place,
                                    text = "${routeIds.size} stops",
                                )

                                if (distanceText != null) {
                                    RouteInfoChip(
                                        icon = Icons.Default.Straighten,
                                        text = distanceText,
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onCreateRoute,
                            enabled = routeIds.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary,
                            ),
                        ) {
                            Text(
                                text = if (routeIds.isEmpty()) {
                                    "Create my route plan"
                                } else {
                                    "Create my route ->"
                                },
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        if (routeIds.isNotEmpty()) {
                            TextButton(
                                onClick = onClearRoute,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            ) {
                                Text("Start a new route")
                            }
                        }
                    }
                }
            }

            // SECTION TITLE
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "Discover places",
                            style = typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )

                        Text(
                            text = "Pick your next hidden gem",
                            style = typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }

                    Surface(
                        color = colors.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = "${items.size} places",
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = 8.dp,
                            ),
                            style = typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSecondaryContainer,
                        )
                    }
                }
            }

            // ERROR STATE
            if (destinationError) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = colors.errorContainer,
                        ),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("😵", style = typography.headlineLarge)

                            Text(
                                text = "We lost our way!",
                                style = typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )

                            Text(
                                text = "Couldn't load the destinations. Let's try again.",
                                style = typography.bodyMedium,
                            )

                            Button(onClick = onRefresh) {
                                Text("Try again ↻")
                            }
                        }
                    }
                }
            } else if (!canOpenDestination) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 3.dp,
                        )

                        Spacer(Modifier.width(12.dp))

                        Text(
                            text = "Finding cool places for you...",
                            style = typography.bodyMedium,
                        )
                    }
                }
            }

            // DESTINATION CARDS
            items(
                items = items,
                key = { it.destination.destinationId },
            ) { item ->
                val destination = item.destination
                val isSelected = destination.destinationId in routeIds
                val isUnlocked = item.status.toString()
                    .contains("unlocked", ignoreCase = true) ||
                        item.status.toString()
                            .contains("visited", ignoreCase = true)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) {
                            colors.primaryContainer.copy(alpha = 0.5f)
                        } else {
                            colors.surfaceContainerLow
                        },
                    ),
                    border = if (isSelected) {
                        BorderStroke(
                            width = 1.5.dp,
                            color = colors.primary.copy(alpha = 0.6f),
                        )
                    } else {
                        null
                    },
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Surface(
                                modifier = Modifier.size(56.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = colors.secondaryContainer,
                            ) {
                                if (destination.image.isNotBlank()) {
                                    AsyncImage(
                                        model = destination.image,
                                        contentDescription = destination.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isUnlocked) {
                                                Icons.Default.CheckCircle
                                            } else {
                                                Icons.Default.Place
                                            },
                                            contentDescription = null,
                                            tint = colors.onSecondaryContainer,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = destination.name,
                                    style = typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )

                                Spacer(Modifier.height(4.dp))

                                MapStatus(item.status)
                            }

                            if (isSelected) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.primary,
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "✓",
                                            color = colors.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }

                        if (destination.description.isNotBlank()) {
                            Text(
                                text = destination.description,
                                style = typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        HorizontalDivider(
                            color = colors.outlineVariant.copy(alpha = 0.5f),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { onOpen(item) },
                                enabled = canOpenDestination,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text("Learn More")
                            }

                            Button(
                                onClick = {
                                    onToggleStop(destination.destinationId)
                                },
                                modifier = Modifier.weight(1.3f),
                                shape = RoundedCornerShape(14.dp),
                                colors = if (isSelected) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = colors.secondaryContainer,
                                        contentColor = colors.onSecondaryContainer,
                                    )
                                } else {
                                    ButtonDefaults.buttonColors()
                                },
                            ) {
                                Text(
                                    text = if (isSelected) {
                                        "✓ Added"
                                    } else {
                                        "+ Add to trip"
                                    },
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // EMPTY STATE
            if (items.isEmpty() && !destinationError) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "🏝️",
                            style = typography.displayMedium,
                        )

                        Text(
                            text = "Adventure awaits!",
                            style = typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )

                        Text(
                            text = "No destinations here yet. Try refreshing the map.",
                            style = typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )

                        OutlinedButton(onClick = onRefresh) {
                            Text("Refresh destinations ↻")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteInfoChip(
    icon: ImageVector,
    text: String,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 8.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun MapStatus(status: DestinationMapStatus) {
    val colors = MaterialTheme.colorScheme
    val (icon, label, tint) = when (status) {
        DestinationMapStatus.UNLOCKED -> Triple(Icons.Default.CheckCircle, "Unlocked", colors.primary)
        DestinationMapStatus.ENROLLED -> Triple(Icons.Default.EventAvailable, "Enrolled", colors.tertiary)
        DestinationMapStatus.LOCKED -> Triple(Icons.Default.Lock, "Locked", colors.onSurfaceVariant)
        DestinationMapStatus.SIGN_IN_REQUIRED -> Triple(Icons.Default.Lock, "Sign in to see status", colors.onSurfaceVariant)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = tint,
        )
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun MapMessage(message: String) {
    Text(
        message,
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
    )
}