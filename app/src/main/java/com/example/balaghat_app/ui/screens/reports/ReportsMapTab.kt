package com.example.balaghat_app.ui.screens.reports

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.util.DateTimeUtils
import com.example.balaghat_app.ui.components.OneUiDivider
import com.example.balaghat_app.ui.map.MapCluster
import com.example.balaghat_app.ui.map.MapClusterer
import com.example.balaghat_app.ui.map.MapPinItem
import com.example.balaghat_app.ui.map.OsmdroidSupport
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import kotlinx.coroutines.launch
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsMapTab(
    reportsWithLocations: List<ReportWithDetails>,
    reportsWithoutLocationCount: Int,
    searchQuery: String,
    hasActiveFilter: Boolean,
    hasLocationPermission: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onOpenFilterSheet: () -> Unit,
    onRequestMyLocation: ((GeoPoint?) -> Unit) -> Unit,
    onOpenReport: (Long) -> Unit,
    onViewReportsWithoutLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accentArgb = BalaghatTheme.colors.accent.toArgb()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val pins = remember(reportsWithLocations) {
        reportsWithLocations.flatMap { report ->
            report.locations.map { loc ->
                MapPinItem(reportDetails = report, location = loc)
            }
        }
    }

    var currentZoom by remember { mutableDoubleStateOf(12.0) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var selectedPin by remember { mutableStateOf<MapPinItem?>(null) }
    var selectedCluster by remember { mutableStateOf<MapCluster?>(null) }
    var showLocationRationale by remember { mutableStateOf(false) }
    var hasCenteredInitialPins by remember { mutableStateOf(false) }

    val locationDeniedMsg = stringResource(R.string.error_location_denied)
    val locationUnavailableMsg = stringResource(R.string.error_location_unavailable)

    val centerOnMyLocation = {
        onRequestMyLocation { point ->
            if (point == null) {
                scope.launch { snackbarHostState.showSnackbar(locationUnavailableMsg) }
            } else {
                mapViewRef?.controller?.animateTo(point)
                mapViewRef?.controller?.setZoom(15.5)
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            centerOnMyLocation()
        } else {
            scope.launch { snackbarHostState.showSnackbar(locationDeniedMsg) }
        }
    }

    val clusters = remember(pins, currentZoom) {
        MapClusterer.clusterPins(pins = pins, zoomLevel = currentZoom)
    }

    LaunchedEffect(pins, mapViewRef) {
        val map = mapViewRef ?: return@LaunchedEffect
        if (!hasCenteredInitialPins && pins.isNotEmpty()) {
            val firstLoc = pins.first().location
            map.controller.setZoom(13.0)
            map.controller.setCenter(GeoPoint(firstLoc.latitude, firstLoc.longitude))
            hasCenteredInitialPins = true
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                OsmdroidSupport.ensureInitialized(ctx)
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    controller.setZoom(12.0)
                    controller.setCenter(OsmdroidSupport.defaultGeoPoint())
                    addMapListener(object : MapListener {
                        override fun onScroll(event: ScrollEvent?): Boolean = false

                        override fun onZoom(event: ZoomEvent?): Boolean {
                            currentZoom = zoomLevelDouble
                            return false
                        }
                    })
                    mapViewRef = this
                }
            },
            update = { map ->
                map.overlays.clear()
                clusters.forEach { cluster ->
                    val marker = Marker(map).apply {
                        position = GeoPoint(cluster.centerLat, cluster.centerLon)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        infoWindow = null
                        if (cluster.isCluster) {
                            icon = OsmdroidSupport.createClusterDrawable(
                                context = context,
                                count = cluster.items.size,
                                accentColor = accentArgb
                            )
                            setOnMarkerClickListener { _, _ ->
                                if (MapClusterer.hasDistinctCoordinates(cluster) && map.zoomLevelDouble < 17.5) {
                                    map.controller.animateTo(GeoPoint(cluster.centerLat, cluster.centerLon))
                                    map.controller.setZoom((map.zoomLevelDouble + 2.0).coerceAtMost(18.0))
                                } else {
                                    selectedCluster = cluster
                                }
                                true
                            }
                        } else {
                            val pin = cluster.items.first()
                            icon = OsmdroidSupport.createPinDrawable(context, accentArgb)
                            setOnMarkerClickListener { _, _ ->
                                selectedPin = pin
                                true
                            }
                        }
                    }
                    map.overlays.add(marker)
                }
                map.invalidate()
            }
        )

        DisposableEffect(Unit) {
            onDispose {
                mapViewRef?.onDetach()
            }
        }

        // Floating white capsule search bar at top
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .fillMaxWidth()
                .height(48.dp),
            shape = CircleShape,
            color = BalaghatTheme.colors.card,
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = BalaghatTheme.colors.secondaryText,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.hint_search_reports),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BalaghatTheme.colors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = BalaghatTheme.colors.primaryText
                        ),
                        cursorBrush = SolidColor(BalaghatTheme.colors.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            tint = BalaghatTheme.colors.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onOpenFilterSheet,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.action_filter),
                            tint = BalaghatTheme.colors.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                        if (hasActiveFilter) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(BalaghatTheme.colors.accent)
                            )
                        }
                    }
                }
            }
        }

        // Bottom-start controls (opposite bottom-end FAB): My Location white circle + "N reports without location" note
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Surface(
                shape = CircleShape,
                color = BalaghatTheme.colors.card,
                shadowElevation = 3.dp,
                modifier = Modifier.size(44.dp)
            ) {
                IconButton(
                    onClick = {
                        if (hasLocationPermission) {
                            centerOnMyLocation()
                        } else {
                            showLocationRationale = true
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MyLocation,
                        contentDescription = stringResource(R.string.label_my_location),
                        tint = BalaghatTheme.colors.primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (reportsWithoutLocationCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = BalaghatTheme.colors.card,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onViewReportsWithoutLocation)
                ) {
                    Text(
                        text = stringResource(
                            R.string.reports_without_location_note,
                            reportsWithoutLocationCount
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = BalaghatTheme.colors.secondaryText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 80.dp)
        )
    }

    selectedPin?.let { pin ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedPin = null },
            sheetState = sheetState,
            shape = RoundedCornerShape(
                topStart = BalaghatDimens.BottomSheetCornerRadius,
                topEnd = BalaghatDimens.BottomSheetCornerRadius
            ),
            containerColor = BalaghatTheme.colors.card
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BalaghatTheme.colors.tabContainer
                    ) {
                        Text(
                            text = pin.reportDetails.type.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = BalaghatTheme.colors.primaryText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Text(
                        text = "${DateTimeUtils.formatDate(pin.reportDetails.report.reportDate)} · ${DateTimeUtils.formatTime(pin.reportDetails.report.reportDate)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BalaghatTheme.colors.secondaryText
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = pin.reportDetails.report.title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = BalaghatTheme.colors.primaryText
                )

                val locLabel = pin.location.name?.takeIf { it.isNotBlank() }
                    ?: OsmdroidSupport.formatCoordinates(pin.location.latitude, pin.location.longitude)
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = BalaghatTheme.colors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = locLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BalaghatTheme.colors.secondaryText
                    )
                }

                if (pin.reportDetails.report.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = pin.reportDetails.report.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BalaghatTheme.colors.secondaryText,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        val id = pin.reportDetails.report.id
                        selectedPin = null
                        onOpenReport(id)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BalaghatTheme.colors.accent,
                        contentColor = BalaghatTheme.colors.onAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text(text = stringResource(R.string.action_open))
                }
            }
        }
    }

    selectedCluster?.let { cluster ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedCluster = null },
            sheetState = sheetState,
            shape = RoundedCornerShape(
                topStart = BalaghatDimens.BottomSheetCornerRadius,
                topEnd = BalaghatDimens.BottomSheetCornerRadius
            ),
            containerColor = BalaghatTheme.colors.card
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = stringResource(R.string.cluster_reports_title, cluster.items.size),
                    style = MaterialTheme.typography.titleMedium,
                    color = BalaghatTheme.colors.primaryText,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                cluster.items.forEachIndexed { index, item ->
                    DailyNoteReportItem(
                        item = item.reportDetails,
                        showFullDate = true,
                        onClick = {
                            val id = item.reportDetails.report.id
                            selectedCluster = null
                            onOpenReport(id)
                        }
                    )
                    if (index < cluster.items.lastIndex) {
                        OneUiDivider()
                    }
                }
            }
        }
    }

    if (showLocationRationale) {
        AlertDialog(
            onDismissRequest = { showLocationRationale = false },
            containerColor = BalaghatTheme.colors.card,
            title = { Text(text = stringResource(R.string.permission_location_title)) },
            text = { Text(text = stringResource(R.string.permission_location_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLocationRationale = false
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_allow),
                        color = BalaghatTheme.colors.accent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationRationale = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = BalaghatTheme.colors.secondaryText
                    )
                }
            }
        )
    }
}
