package com.example.balaghat_app.ui.map

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.ui.theme.BalaghatTheme
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File
import java.util.Locale

object OsmdroidSupport {
    private const val DEFAULT_LAT = 24.7136
    private const val DEFAULT_LON = 46.6753

    fun ensureInitialized(context: Context) {
        val config = Configuration.getInstance()
        config.userAgentValue = context.packageName
        val baseDir = File(context.filesDir, "osmdroid").apply { mkdirs() }
        val tileCache = File(context.cacheDir, "osmdroid_tiles").apply { mkdirs() }
        config.osmdroidBasePath = baseDir
        config.osmdroidTileCache = tileCache
    }

    fun defaultGeoPoint(): GeoPoint = GeoPoint(DEFAULT_LAT, DEFAULT_LON)

    fun createPinDrawable(context: Context, accentColor: Int): Drawable {
        val density = context.resources.displayMetrics.density
        val sizePx = (34 * density).toInt()
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(60, 0, 0, 0)
            style = Paint.Style.FILL
        }
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        canvas.drawCircle(cx, cy + 1f * density, sizePx * 0.42f, shadowPaint)
        canvas.drawCircle(cx, cy, sizePx * 0.40f, outerPaint)
        canvas.drawCircle(cx, cy, sizePx * 0.28f, innerPaint)
        return BitmapDrawable(context.resources, bitmap)
    }

    fun createClusterDrawable(context: Context, count: Int, accentColor: Int): Drawable {
        val density = context.resources.displayMetrics.density
        val sizePx = (44 * density).toInt()
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(70, 0, 0, 0)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        val isWhiteAccent = accentColor == android.graphics.Color.WHITE
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isWhiteAccent) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = 14f * density
            isFakeBoldText = true
        }
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        canvas.drawCircle(cx, cy + 1.5f * density, sizePx * 0.46f, shadowPaint)
        canvas.drawCircle(cx, cy, sizePx * 0.44f, borderPaint)
        canvas.drawCircle(cx, cy, sizePx * 0.36f, fillPaint)
        val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(count.toString(), cx, textY, textPaint)
        return BitmapDrawable(context.resources, bitmap)
    }

    fun formatCoordinates(lat: Double, lon: Double): String =
        String.format(Locale.US, "%.5f, %.5f", lat, lon)

    fun openInExternalMaps(context: Context, location: ReportLocation): Boolean {
        val label = location.name?.takeIf { it.isNotBlank() }
            ?: formatCoordinates(location.latitude, location.longitude)
        val uri = Uri.parse(
            "geo:${location.latitude},${location.longitude}?q=${location.latitude},${location.longitude}(${Uri.encode(label)})"
        )
        val intent = Intent(Intent.ACTION_VIEW, uri)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}

@Composable
fun MapLocationPickerDialog(
    initialCenter: GeoPoint?,
    onRequestMyLocation: ((GeoPoint) -> Unit) -> Unit,
    onConfirm: (latitude: Double, longitude: Double, name: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accentArgb = BalaghatTheme.colors.accent.toArgb()
    var pickedPoint by remember {
        mutableStateOf(initialCenter ?: OsmdroidSupport.defaultGeoPoint())
    }
    var locationName by remember { mutableStateOf("") }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BalaghatTheme.colors.background)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    OsmdroidSupport.ensureInitialized(ctx)
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                        controller.setZoom(14.5)
                        controller.setCenter(pickedPoint)

                        val pinDrawable = OsmdroidSupport.createPinDrawable(ctx, accentArgb)
                        val marker = Marker(this).apply {
                            position = pickedPoint
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = pinDrawable
                        }
                        val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                                pickedPoint = p
                                marker.position = p
                                invalidate()
                                return true
                            }

                            override fun longPressHelper(p: GeoPoint): Boolean = false
                        })
                        overlays.add(eventsOverlay)
                        overlays.add(marker)
                        mapViewRef = this
                    }
                },
                update = { map ->
                    val marker = map.overlays.filterIsInstance<Marker>().firstOrNull()
                    if (marker != null && marker.position != pickedPoint) {
                        marker.position = pickedPoint
                        map.invalidate()
                    }
                }
            )

            DisposableEffect(Unit) {
                onDispose {
                    mapViewRef?.onDetach()
                }
            }

            // Top floating bar
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .fillMaxWidth(),
                shape = CircleShape,
                color = BalaghatTheme.colors.card,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = BalaghatTheme.colors.primaryText
                        )
                    }
                    Text(
                        text = stringResource(R.string.label_tap_map_to_pick),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BalaghatTheme.colors.primaryText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Bottom floating confirmation card + My Location button
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(12.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.End
            ) {
                Surface(
                    shape = CircleShape,
                    color = BalaghatTheme.colors.card,
                    shadowElevation = 2.dp,
                    modifier = Modifier.size(46.dp)
                ) {
                    IconButton(
                        onClick = {
                            onRequestMyLocation { point ->
                                pickedPoint = point
                                mapViewRef?.controller?.animateTo(point)
                                mapViewRef?.controller?.setZoom(16.0)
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

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = BalaghatTheme.colors.card,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = BalaghatTheme.colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = OsmdroidSupport.formatCoordinates(
                                    pickedPoint.latitude,
                                    pickedPoint.longitude
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = BalaghatTheme.colors.secondaryText
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = locationName,
                            onValueChange = { locationName = it },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.hint_location_name),
                                    color = BalaghatTheme.colors.secondaryText
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = BalaghatTheme.colors.accent,
                                unfocusedBorderColor = BalaghatTheme.colors.divider,
                                focusedTextColor = BalaghatTheme.colors.primaryText,
                                unfocusedTextColor = BalaghatTheme.colors.primaryText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onConfirm(
                                    pickedPoint.latitude,
                                    pickedPoint.longitude,
                                    locationName.trim().ifBlank { null }
                                )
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
                            Text(text = stringResource(R.string.label_confirm_location))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SingleLocationMapDialog(
    location: ReportLocation,
    onOpenExternalFailed: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accentArgb = BalaghatTheme.colors.accent.toArgb()
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    val point = remember(location) { GeoPoint(location.latitude, location.longitude) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BalaghatTheme.colors.background)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    OsmdroidSupport.ensureInitialized(ctx)
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                        controller.setZoom(16.0)
                        controller.setCenter(point)

                        val marker = Marker(this).apply {
                            position = point
                            title = location.name
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = OsmdroidSupport.createPinDrawable(ctx, accentArgb)
                        }
                        overlays.add(marker)
                        mapViewRef = this
                    }
                }
            )

            DisposableEffect(Unit) {
                onDispose {
                    mapViewRef?.onDetach()
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .size(46.dp),
                shape = CircleShape,
                color = BalaghatTheme.colors.card,
                shadowElevation = 2.dp
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = BalaghatTheme.colors.primaryText
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(12.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = BalaghatTheme.colors.card,
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = location.name?.takeIf { it.isNotBlank() }
                            ?: OsmdroidSupport.formatCoordinates(location.latitude, location.longitude),
                        style = MaterialTheme.typography.titleMedium,
                        color = BalaghatTheme.colors.primaryText
                    )
                    if (!location.name.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = OsmdroidSupport.formatCoordinates(location.latitude, location.longitude),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BalaghatTheme.colors.secondaryText
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            if (!OsmdroidSupport.openInExternalMaps(context, location)) {
                                onOpenExternalFailed()
                            }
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
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(R.string.label_open_in_maps))
                    }
                }
            }
        }
    }
}
