package com.example.balaghat_app.ui.components

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.util.CoordinateFormatKind
import com.example.balaghat_app.domain.util.CoordinatesUtils
import com.example.balaghat_app.domain.util.GridCoordinateConverter
import com.example.balaghat_app.ui.screens.lock.LocalAppLockManager
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.roundToLong

private val SECONDARY_FORMATS = listOf(
    CoordinateFormatKind.DDM,
    CoordinateFormatKind.DMS,
    CoordinateFormatKind.UTM,
    CoordinateFormatKind.MGRS
)

@Composable
fun CoordinatesEntryDialog(
    initialLocation: ReportLocation? = null,
    onConfirm: (
        latitude: Double,
        longitude: Double,
        name: String?,
        formatKind: CoordinateFormatKind,
        formattedText: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appLockManager = LocalAppLockManager.current

    val initialKind = when (initialLocation?.formatKind) {
        CoordinateFormatKind.DDM,
        CoordinateFormatKind.DMS,
        CoordinateFormatKind.UTM,
        CoordinateFormatKind.MGRS -> initialLocation.formatKind
        else -> CoordinateFormatKind.DD
    }

    var activeFormat by remember(initialLocation) { mutableStateOf(initialKind) }
    var secondaryFormat by remember(initialLocation) {
        mutableStateOf(
            if (initialKind != CoordinateFormatKind.DD) initialKind else CoordinateFormatKind.DDM
        )
    }
    var useSingleField by remember { mutableStateOf(false) }

    // Direction hemispheres
    var latHemi by remember(initialLocation) {
        mutableStateOf(if ((initialLocation?.latitude ?: 1.0) >= 0) 'N' else 'S')
    }
    var lonHemi by remember(initialLocation) {
        mutableStateOf(if ((initialLocation?.longitude ?: 1.0) >= 0) 'E' else 'W')
    }

    // DD fields
    var ddLat by remember(initialLocation) {
        mutableStateOf(
            initialLocation?.let { String.format(Locale.US, "%.6f", abs(it.latitude)) }.orEmpty()
        )
    }
    var ddLon by remember(initialLocation) {
        mutableStateOf(
            initialLocation?.let { String.format(Locale.US, "%.6f", abs(it.longitude)) }.orEmpty()
        )
    }

    // DDM fields
    val initLatDdm = remember(initialLocation) {
        initialLocation?.let { CoordinatesUtils.toDdmParts(it.latitude, isLatitude = true) }
    }
    val initLonDdm = remember(initialLocation) {
        initialLocation?.let { CoordinatesUtils.toDdmParts(it.longitude, isLatitude = false) }
    }
    var ddmLatDeg by remember(initialLocation) {
        mutableStateOf(initLatDdm?.degrees?.toString().orEmpty())
    }
    var ddmLatMin by remember(initialLocation) {
        mutableStateOf(initLatDdm?.let { String.format(Locale.US, "%.4f", it.minutes) }.orEmpty())
    }
    var ddmLonDeg by remember(initialLocation) {
        mutableStateOf(initLonDdm?.degrees?.toString().orEmpty())
    }
    var ddmLonMin by remember(initialLocation) {
        mutableStateOf(initLonDdm?.let { String.format(Locale.US, "%.4f", it.minutes) }.orEmpty())
    }

    // DMS fields
    val initLatDms = remember(initialLocation) {
        initialLocation?.let { CoordinatesUtils.toDmsParts(it.latitude, isLatitude = true) }
    }
    val initLonDms = remember(initialLocation) {
        initialLocation?.let { CoordinatesUtils.toDmsParts(it.longitude, isLatitude = false) }
    }
    var dmsLatDeg by remember(initialLocation) {
        mutableStateOf(initLatDms?.degrees?.toString().orEmpty())
    }
    var dmsLatMin by remember(initialLocation) {
        mutableStateOf(initLatDms?.minutes?.let { String.format(Locale.US, "%02d", it) }.orEmpty())
    }
    var dmsLatSec by remember(initialLocation) {
        mutableStateOf(initLatDms?.let { String.format(Locale.US, "%.2f", it.seconds) }.orEmpty())
    }
    var dmsLonDeg by remember(initialLocation) {
        mutableStateOf(initLonDms?.degrees?.let { String.format(Locale.US, "%03d", it) }.orEmpty())
    }
    var dmsLonMin by remember(initialLocation) {
        mutableStateOf(initLonDms?.minutes?.let { String.format(Locale.US, "%02d", it) }.orEmpty())
    }
    var dmsLonSec by remember(initialLocation) {
        mutableStateOf(initLonDms?.let { String.format(Locale.US, "%.2f", it.seconds) }.orEmpty())
    }

    // UTM fields
    val initUtm = remember(initialLocation) {
        initialLocation?.let { GridCoordinateConverter.toUtm(it.latitude, it.longitude) }
    }
    var utmZone by remember(initialLocation) {
        mutableStateOf(initUtm?.zone?.toString().orEmpty())
    }
    var utmBand by remember(initialLocation) {
        mutableStateOf(initUtm?.band ?: 'P')
    }
    var utmEasting by remember(initialLocation) {
        mutableStateOf(initUtm?.easting?.roundToLong()?.toString().orEmpty())
    }
    var utmNorthing by remember(initialLocation) {
        mutableStateOf(initUtm?.northing?.roundToLong()?.toString().orEmpty())
    }

    // MGRS fields
    val initMgrs = remember(initialLocation) {
        initialLocation?.let { GridCoordinateConverter.toMgrs(it.latitude, it.longitude) }
    }
    var mgrsZone by remember(initialLocation) {
        mutableStateOf(initMgrs?.zone?.toString().orEmpty())
    }
    var mgrsBand by remember(initialLocation) {
        mutableStateOf(initMgrs?.band ?: 'P')
    }
    var mgrsSquare by remember(initialLocation) {
        mutableStateOf(initMgrs?.square100k.orEmpty())
    }
    var mgrsEasting by remember(initialLocation) {
        mutableStateOf(
            initMgrs?.let { String.format(Locale.US, "%0${it.precision}d", it.easting) }.orEmpty()
        )
    }
    var mgrsNorthing by remember(initialLocation) {
        mutableStateOf(
            initMgrs?.let { String.format(Locale.US, "%0${it.precision}d", it.northing) }.orEmpty()
        )
    }

    // Single field text
    var singleText by remember(initialLocation) {
        mutableStateOf(
            initialLocation?.let { loc ->
                loc.formattedText?.takeIf { it.isNotBlank() }
                    ?: CoordinatesUtils.formatByKind(loc.latitude, loc.longitude, initialKind)
            }.orEmpty()
        )
    }

    var locationName by remember(initialLocation) {
        mutableStateOf(initialLocation?.name.orEmpty())
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showSecondaryMenu by remember { mutableStateOf(false) }
    var showLatHemiPicker by remember { mutableStateOf(false) }
    var showLonHemiPicker by remember { mutableStateOf(false) }
    var showBandPicker by remember { mutableStateOf(false) }

    val invalidCoordinatesMsg = stringResource(R.string.error_invalid_coordinates_generic)
    val noMapsAppMsg = stringResource(R.string.error_no_maps_app)

    fun populateFromLatLon(lat: Double, lon: Double) {
        latHemi = if (lat >= 0) 'N' else 'S'
        lonHemi = if (lon >= 0) 'E' else 'W'

        ddLat = String.format(Locale.US, "%.6f", abs(lat))
        ddLon = String.format(Locale.US, "%.6f", abs(lon))

        val latDdm = CoordinatesUtils.toDdmParts(lat, isLatitude = true)
        val lonDdm = CoordinatesUtils.toDdmParts(lon, isLatitude = false)
        ddmLatDeg = latDdm.degrees.toString()
        ddmLatMin = String.format(Locale.US, "%.4f", latDdm.minutes)
        ddmLonDeg = String.format(Locale.US, "%03d", lonDdm.degrees)
        ddmLonMin = String.format(Locale.US, "%.4f", lonDdm.minutes)

        val latDms = CoordinatesUtils.toDmsParts(lat, isLatitude = true)
        val lonDms = CoordinatesUtils.toDmsParts(lon, isLatitude = false)
        dmsLatDeg = latDms.degrees.toString()
        dmsLatMin = String.format(Locale.US, "%02d", latDms.minutes)
        dmsLatSec = String.format(Locale.US, "%.2f", latDms.seconds)
        dmsLonDeg = String.format(Locale.US, "%03d", lonDms.degrees)
        dmsLonMin = String.format(Locale.US, "%02d", lonDms.minutes)
        dmsLonSec = String.format(Locale.US, "%.2f", lonDms.seconds)

        GridCoordinateConverter.toUtm(lat, lon)?.let { utm ->
            utmZone = utm.zone.toString()
            utmBand = utm.band
            utmEasting = utm.easting.roundToLong().toString()
            utmNorthing = utm.northing.roundToLong().toString()
        }
        GridCoordinateConverter.toMgrs(lat, lon)?.let { mgrs ->
            mgrsZone = mgrs.zone.toString()
            mgrsBand = mgrs.band
            mgrsSquare = mgrs.square100k
            mgrsEasting = String.format(Locale.US, "%0${mgrs.precision}d", mgrs.easting)
            mgrsNorthing = String.format(Locale.US, "%0${mgrs.precision}d", mgrs.northing)
        }
    }

    fun parseSplitFields(format: CoordinateFormatKind): Pair<Double, Double>? {
        return when (format) {
            CoordinateFormatKind.DD, CoordinateFormatKind.LINK -> {
                if (ddLon.isBlank()) {
                    val pair = CoordinatesUtils.parsePair(ddLat)
                    if (pair != null) return pair
                }
                val rawLat = CoordinatesUtils.parseNumber(ddLat) ?: return null
                val rawLon = CoordinatesUtils.parseNumber(ddLon) ?: return null
                val signedLat = if (rawLat < 0) rawLat else if (latHemi == 'S') -abs(rawLat) else abs(rawLat)
                val signedLon = if (rawLon < 0) rawLon else if (lonHemi == 'W') -abs(rawLon) else abs(rawLon)
                if (CoordinatesUtils.isValidLatitude(signedLat) && CoordinatesUtils.isValidLongitude(signedLon)) {
                    signedLat to signedLon
                } else null
            }

            CoordinateFormatKind.DDM -> {
                val latD = CoordinatesUtils.parseNumber(ddmLatDeg)?.toInt() ?: return null
                val latM = CoordinatesUtils.parseNumber(ddmLatMin) ?: return null
                val lonD = CoordinatesUtils.parseNumber(ddmLonDeg)?.toInt() ?: return null
                val lonM = CoordinatesUtils.parseNumber(ddmLonMin) ?: return null
                val lat = CoordinatesUtils.ddmToDecimal(latD, latM, latHemi) ?: return null
                val lon = CoordinatesUtils.ddmToDecimal(lonD, lonM, lonHemi) ?: return null
                if (CoordinatesUtils.isValidLatitude(lat) && CoordinatesUtils.isValidLongitude(lon)) {
                    lat to lon
                } else null
            }

            CoordinateFormatKind.DMS -> {
                val latD = CoordinatesUtils.parseNumber(dmsLatDeg)?.toInt() ?: return null
                val latM = CoordinatesUtils.parseNumber(dmsLatMin)?.toInt() ?: return null
                val latS = CoordinatesUtils.parseNumber(dmsLatSec) ?: return null
                val lonD = CoordinatesUtils.parseNumber(dmsLonDeg)?.toInt() ?: return null
                val lonM = CoordinatesUtils.parseNumber(dmsLonMin)?.toInt() ?: return null
                val lonS = CoordinatesUtils.parseNumber(dmsLonSec) ?: return null
                val lat = CoordinatesUtils.dmsToDecimal(latD, latM, latS, latHemi) ?: return null
                val lon = CoordinatesUtils.dmsToDecimal(lonD, lonM, lonS, lonHemi) ?: return null
                if (CoordinatesUtils.isValidLatitude(lat) && CoordinatesUtils.isValidLongitude(lon)) {
                    lat to lon
                } else null
            }

            CoordinateFormatKind.UTM -> {
                val zone = CoordinatesUtils.parseNumber(utmZone)?.toInt() ?: return null
                val easting = CoordinatesUtils.parseNumber(utmEasting) ?: return null
                val northing = CoordinatesUtils.parseNumber(utmNorthing) ?: return null
                GridCoordinateConverter.utmToLatLon(zone, utmBand, easting, northing)
            }

            CoordinateFormatKind.MGRS -> {
                val zone = CoordinatesUtils.parseNumber(mgrsZone)?.toInt() ?: return null
                GridCoordinateConverter.mgrsToLatLon(
                    zone = zone,
                    band = mgrsBand,
                    square100k = mgrsSquare,
                    eastingDigits = mgrsEasting,
                    northingDigits = mgrsNorthing
                )
            }
        }
    }

    fun parseCurrent(): Pair<Double, Double>? {
        return if (useSingleField) {
            CoordinatesUtils.parseAny(singleText)?.let { it.latitude to it.longitude }
        } else {
            parseSplitFields(activeFormat)
        }
    }

    fun switchFormat(newFormat: CoordinateFormatKind) {
        val current = parseCurrent()
        activeFormat = newFormat
        if (newFormat != CoordinateFormatKind.DD) {
            secondaryFormat = newFormat
        }
        if (current != null) {
            populateFromLatLon(current.first, current.second)
            singleText = CoordinatesUtils.formatByKind(current.first, current.second, newFormat)
        }
        errorMessage = null
    }

    fun toggleSingleField(checked: Boolean) {
        if (checked) {
            val parsed = parseSplitFields(activeFormat)
            if (parsed != null) {
                singleText = CoordinatesUtils.formatByKind(parsed.first, parsed.second, activeFormat)
            }
        } else {
            val parsed = CoordinatesUtils.parseAny(singleText)
            if (parsed != null) {
                populateFromLatLon(parsed.latitude, parsed.longitude)
            }
        }
        useSingleField = checked
        errorMessage = null
    }

    fun pasteFromClipboard() {
        val clipManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clipText = clipManager?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
        if (clipText.isBlank()) return
        val extracted = CoordinatesUtils.parseAny(clipText)
        if (extracted != null) {
            val targetKind = when (extracted.formatKind) {
                CoordinateFormatKind.LINK -> CoordinateFormatKind.DD
                else -> extracted.formatKind
            }
            activeFormat = targetKind
            if (targetKind != CoordinateFormatKind.DD) {
                secondaryFormat = targetKind
            }
            populateFromLatLon(extracted.latitude, extracted.longitude)
            singleText = CoordinatesUtils.formatByKind(extracted.latitude, extracted.longitude, targetKind)
            errorMessage = null
        } else {
            useSingleField = true
            singleText = clipText
            errorMessage = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(BalaghatDimens.DialogCornerRadius),
            color = BalaghatTheme.colors.card,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .widthIn(max = 400.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                // Header: Title + Map preview button opposite the title
                val canOpenMap = parseCurrent() != null
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.coordinates_dialog_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = BalaghatTheme.colors.primaryText
                    )
                    IconButton(
                        onClick = {
                            val parsed = parseCurrent()
                            if (parsed != null) {
                                val (lat, lon) = parsed
                                val label = locationName.trim().ifBlank { null }
                                if (!openCoordinatesInMaps(context, appLockManager, lat, lon, label)) {
                                    errorMessage = noMapsAppMsg
                                }
                            } else {
                                errorMessage = invalidCoordinatesMsg
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = stringResource(R.string.label_open_in_maps),
                            tint = if (canOpenMap) {
                                BalaghatTheme.colors.accent
                            } else {
                                BalaghatTheme.colors.secondaryText.copy(alpha = 0.45f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Location format label
                Text(
                    text = stringResource(R.string.coordinates_location_format),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = BalaghatTheme.colors.accent
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Option 1: Lat/Lon (Deg)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { switchFormat(CoordinateFormatKind.DD) }
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.coord_option_deg),
                        style = MaterialTheme.typography.bodyLarge,
                        color = BalaghatTheme.colors.primaryText,
                        modifier = Modifier.weight(1f)
                    )
                    RadioButton(
                        selected = activeFormat == CoordinateFormatKind.DD,
                        onClick = { switchFormat(CoordinateFormatKind.DD) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = BalaghatTheme.colors.accent,
                            unselectedColor = BalaghatTheme.colors.secondaryText
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Option 2: Secondary Format Selector (DEG MIN / DEG MIN SEC / UTM / MGRS)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BalaghatTheme.colors.tabContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showSecondaryMenu = true }
                        ) {
                            Text(
                                text = formatOptionLabel(secondaryFormat),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = BalaghatTheme.colors.primaryText,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showSecondaryMenu,
                            onDismissRequest = { showSecondaryMenu = false },
                            containerColor = BalaghatTheme.colors.card,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            SECONDARY_FORMATS.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = formatOptionLabel(option),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (option == secondaryFormat) FontWeight.Bold else FontWeight.Normal,
                                            color = BalaghatTheme.colors.primaryText
                                        )
                                    },
                                    onClick = {
                                        showSecondaryMenu = false
                                        switchFormat(option)
                                    }
                                )
                            }
                        }
                    }

                    RadioButton(
                        selected = activeFormat != CoordinateFormatKind.DD,
                        onClick = { switchFormat(secondaryFormat) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = BalaghatTheme.colors.accent,
                            unselectedColor = BalaghatTheme.colors.secondaryText
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Coordinate Input Fields (Strictly LTR just like the reference screenshots)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    if (useSingleField) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            IconButton(
                                onClick = {
                                    singleText = ""
                                    errorMessage = null
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = null,
                                    tint = BalaghatTheme.colors.primaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            CoordUnderlineField(
                                value = singleText,
                                onValueChange = {
                                    singleText = it
                                    errorMessage = null
                                },
                                placeholder = singleFieldPlaceholder(activeFormat),
                                keyboardType = KeyboardType.Text,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        when (activeFormat) {
                            CoordinateFormatKind.DD, CoordinateFormatKind.LINK -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        CoordUnderlineField(
                                            value = ddLat,
                                            onValueChange = { input ->
                                                val pasted = CoordinatesUtils.parsePair(input)
                                                if (pasted != null) {
                                                    populateFromLatLon(pasted.first, pasted.second)
                                                } else {
                                                    ddLat = input
                                                }
                                                errorMessage = null
                                            },
                                            placeholder = "13.626084",
                                            keyboardType = KeyboardType.Decimal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        UnitSymbolText("°")
                                        HemiButton(
                                            label = latHemi.toString(),
                                            onClick = { showLatHemiPicker = true }
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        CoordUnderlineField(
                                            value = ddLon,
                                            onValueChange = {
                                                ddLon = it
                                                errorMessage = null
                                            },
                                            placeholder = "44.094411",
                                            keyboardType = KeyboardType.Decimal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        UnitSymbolText("°")
                                        HemiButton(
                                            label = lonHemi.toString(),
                                            onClick = { showLonHemiPicker = true }
                                        )
                                    }
                                }
                            }

                            CoordinateFormatKind.DDM -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        CoordUnderlineField(
                                            value = ddmLatDeg,
                                            onValueChange = { ddmLatDeg = it; errorMessage = null },
                                            placeholder = "13",
                                            keyboardType = KeyboardType.Number,
                                            modifier = Modifier.weight(0.32f)
                                        )
                                        UnitSymbolText("°")
                                        CoordUnderlineField(
                                            value = ddmLatMin,
                                            onValueChange = { ddmLatMin = it; errorMessage = null },
                                            placeholder = "37.5650",
                                            keyboardType = KeyboardType.Decimal,
                                            modifier = Modifier.weight(0.68f)
                                        )
                                        UnitSymbolText("'")
                                        HemiButton(
                                            label = latHemi.toString(),
                                            onClick = { showLatHemiPicker = true }
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        CoordUnderlineField(
                                            value = ddmLonDeg,
                                            onValueChange = { ddmLonDeg = it; errorMessage = null },
                                            placeholder = "044",
                                            keyboardType = KeyboardType.Number,
                                            modifier = Modifier.weight(0.32f)
                                        )
                                        UnitSymbolText("°")
                                        CoordUnderlineField(
                                            value = ddmLonMin,
                                            onValueChange = { ddmLonMin = it; errorMessage = null },
                                            placeholder = "05.6647",
                                            keyboardType = KeyboardType.Decimal,
                                            modifier = Modifier.weight(0.68f)
                                        )
                                        UnitSymbolText("'")
                                        HemiButton(
                                            label = lonHemi.toString(),
                                            onClick = { showLonHemiPicker = true }
                                        )
                                    }
                                }
                            }

                            CoordinateFormatKind.DMS -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        CoordUnderlineField(
                                            value = dmsLatDeg,
                                            onValueChange = { dmsLatDeg = it; errorMessage = null },
                                            placeholder = "13",
                                            keyboardType = KeyboardType.Number,
                                            modifier = Modifier.weight(0.24f)
                                        )
                                        UnitSymbolText("°")
                                        CoordUnderlineField(
                                            value = dmsLatMin,
                                            onValueChange = { dmsLatMin = it; errorMessage = null },
                                            placeholder = "37",
                                            keyboardType = KeyboardType.Number,
                                            modifier = Modifier.weight(0.24f)
                                        )
                                        UnitSymbolText("'")
                                        CoordUnderlineField(
                                            value = dmsLatSec,
                                            onValueChange = { dmsLatSec = it; errorMessage = null },
                                            placeholder = "33.90",
                                            keyboardType = KeyboardType.Decimal,
                                            modifier = Modifier.weight(0.52f)
                                        )
                                        UnitSymbolText("\"")
                                        HemiButton(
                                            label = latHemi.toString(),
                                            onClick = { showLatHemiPicker = true }
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        CoordUnderlineField(
                                            value = dmsLonDeg,
                                            onValueChange = { dmsLonDeg = it; errorMessage = null },
                                            placeholder = "044",
                                            keyboardType = KeyboardType.Number,
                                            modifier = Modifier.weight(0.24f)
                                        )
                                        UnitSymbolText("°")
                                        CoordUnderlineField(
                                            value = dmsLonMin,
                                            onValueChange = { dmsLonMin = it; errorMessage = null },
                                            placeholder = "05",
                                            keyboardType = KeyboardType.Number,
                                            modifier = Modifier.weight(0.24f)
                                        )
                                        UnitSymbolText("'")
                                        CoordUnderlineField(
                                            value = dmsLonSec,
                                            onValueChange = { dmsLonSec = it; errorMessage = null },
                                            placeholder = "39.88",
                                            keyboardType = KeyboardType.Decimal,
                                            modifier = Modifier.weight(0.52f)
                                        )
                                        UnitSymbolText("\"")
                                        HemiButton(
                                            label = lonHemi.toString(),
                                            onClick = { showLonHemiPicker = true }
                                        )
                                    }
                                }
                            }

                            CoordinateFormatKind.UTM -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    CoordUnderlineField(
                                        value = utmZone,
                                        onValueChange = { input ->
                                            utmZone = input.filter { it.isDigit() }.take(2)
                                            errorMessage = null
                                        },
                                        placeholder = "38",
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(0.18f)
                                    )
                                    HemiButton(
                                        label = utmBand.toString(),
                                        onClick = { showBandPicker = true }
                                    )
                                    CoordUnderlineField(
                                        value = utmEasting,
                                        onValueChange = { utmEasting = it; errorMessage = null },
                                        placeholder = "402045",
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(0.38f)
                                    )
                                    CoordUnderlineField(
                                        value = utmNorthing,
                                        onValueChange = { utmNorthing = it; errorMessage = null },
                                        placeholder = "1506556",
                                        keyboardType = KeyboardType.Decimal,
                                        modifier = Modifier.weight(0.44f)
                                    )
                                }
                            }

                            CoordinateFormatKind.MGRS -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    CoordUnderlineField(
                                        value = mgrsZone,
                                        onValueChange = { input ->
                                            mgrsZone = input.filter { it.isDigit() }.take(2)
                                            errorMessage = null
                                        },
                                        placeholder = "38",
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(0.16f)
                                    )
                                    HemiButton(
                                        label = mgrsBand.toString(),
                                        onClick = { showBandPicker = true }
                                    )
                                    CoordUnderlineField(
                                        value = mgrsSquare,
                                        onValueChange = { input ->
                                            mgrsSquare = input.filter { it.isLetter() }
                                                .uppercase(Locale.US)
                                                .take(2)
                                            errorMessage = null
                                        },
                                        placeholder = "MA",
                                        keyboardType = KeyboardType.Ascii,
                                        capitalization = KeyboardCapitalization.Characters,
                                        modifier = Modifier.weight(0.20f)
                                    )
                                    CoordUnderlineField(
                                        value = mgrsEasting,
                                        onValueChange = { input ->
                                            mgrsEasting = input.filter { it.isDigit() }.take(5)
                                            errorMessage = null
                                        },
                                        placeholder = "02045",
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(0.32f)
                                    )
                                    CoordUnderlineField(
                                        value = mgrsNorthing,
                                        onValueChange = { input ->
                                            mgrsNorthing = input.filter { it.isDigit() }.take(5)
                                            errorMessage = null
                                        },
                                        placeholder = "06556",
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(0.32f)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Checkbox: Use single field (copy/paste)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { toggleSingleField(!useSingleField) }
                ) {
                    Text(
                        text = stringResource(R.string.coord_use_single_field),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BalaghatTheme.colors.primaryText,
                        modifier = Modifier.weight(1f)
                    )
                    Checkbox(
                        checked = useSingleField,
                        onCheckedChange = ::toggleSingleField,
                        colors = CheckboxDefaults.colors(
                            checkedColor = BalaghatTheme.colors.accent,
                            checkmarkColor = BalaghatTheme.colors.onAccent,
                            uncheckedColor = BalaghatTheme.colors.secondaryText
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Optional Coordinate Name
                OutlinedTextField(
                    value = locationName,
                    onValueChange = { locationName = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.hint_location_name),
                            color = BalaghatTheme.colors.secondaryText
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = BalaghatTheme.colors.accent
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Bar: OK + Cancel on start (right in RTL), Paste on end (left in RTL)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                val parsed = parseCurrent()
                                if (parsed != null) {
                                    val (lat, lon) = parsed
                                    val finalFormat = if (useSingleField) {
                                        CoordinatesUtils.parseAny(singleText)?.formatKind
                                            ?.takeIf { it != CoordinateFormatKind.LINK }
                                            ?: activeFormat
                                    } else {
                                        activeFormat
                                    }
                                    val formatted = resolveFormattedTextForConfirm(
                                        lat = lat,
                                        lon = lon,
                                        format = finalFormat,
                                        useSingleField = useSingleField,
                                        singleText = singleText,
                                        mgrsZone = mgrsZone,
                                        mgrsBand = mgrsBand,
                                        mgrsSquare = mgrsSquare,
                                        mgrsEasting = mgrsEasting,
                                        mgrsNorthing = mgrsNorthing,
                                        utmZone = utmZone,
                                        utmBand = utmBand,
                                        utmEasting = utmEasting,
                                        utmNorthing = utmNorthing
                                    )
                                    onConfirm(
                                        lat,
                                        lon,
                                        locationName.trim().ifBlank { null },
                                        finalFormat,
                                        formatted
                                    )
                                } else {
                                    errorMessage = invalidCoordinatesMsg
                                }
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.action_ok),
                                color = BalaghatTheme.colors.accent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        TextButton(onClick = onDismiss) {
                            Text(
                                text = stringResource(R.string.action_cancel),
                                color = BalaghatTheme.colors.secondaryText
                            )
                        }
                    }

                    TextButton(onClick = ::pasteFromClipboard) {
                        Text(
                            text = stringResource(R.string.action_paste),
                            color = BalaghatTheme.colors.accent
                        )
                    }
                }
            }
        }
    }

    if (showLatHemiPicker) {
        SimpleTwoChoiceDialog(
            options = listOf('N', 'S'),
            selected = latHemi,
            onSelect = {
                latHemi = it
                showLatHemiPicker = false
            },
            onDismiss = { showLatHemiPicker = false }
        )
    }

    if (showLonHemiPicker) {
        SimpleTwoChoiceDialog(
            options = listOf('E', 'W'),
            selected = lonHemi,
            onSelect = {
                lonHemi = it
                showLonHemiPicker = false
            },
            onDismiss = { showLonHemiPicker = false }
        )
    }

    if (showBandPicker) {
        val currentBand = if (activeFormat == CoordinateFormatKind.MGRS) mgrsBand else utmBand
        UtmBandPickerDialog(
            selectedBand = currentBand,
            onSelect = { chosen ->
                if (activeFormat == CoordinateFormatKind.MGRS) {
                    mgrsBand = chosen
                } else {
                    utmBand = chosen
                }
                showBandPicker = false
            },
            onDismiss = { showBandPicker = false }
        )
    }
}

private fun resolveFormattedTextForConfirm(
    lat: Double,
    lon: Double,
    format: CoordinateFormatKind,
    useSingleField: Boolean,
    singleText: String,
    mgrsZone: String,
    mgrsBand: Char,
    mgrsSquare: String,
    mgrsEasting: String,
    mgrsNorthing: String,
    utmZone: String,
    utmBand: Char,
    utmEasting: String,
    utmNorthing: String
): String {
    if (useSingleField && singleText.isNotBlank()) {
        return CoordinatesUtils.formatByKind(lat, lon, format)
    }
    return when (format) {
        CoordinateFormatKind.MGRS -> {
            val z = mgrsZone.toIntOrNull()
            if (z != null && mgrsSquare.length == 2 && mgrsEasting.isNotEmpty() && mgrsNorthing.isNotEmpty()) {
                "$z$mgrsBand ${mgrsSquare.uppercase(Locale.US)} $mgrsEasting $mgrsNorthing"
            } else {
                CoordinatesUtils.formatByKind(lat, lon, format)
            }
        }
        CoordinateFormatKind.UTM -> {
            val z = utmZone.toIntOrNull()
            val e = CoordinatesUtils.parseNumber(utmEasting)?.roundToLong()
            val n = CoordinatesUtils.parseNumber(utmNorthing)?.roundToLong()
            if (z != null && e != null && n != null) {
                "$z $utmBand $e $n"
            } else {
                CoordinatesUtils.formatByKind(lat, lon, format)
            }
        }
        else -> CoordinatesUtils.formatByKind(lat, lon, format)
    }
}

@Composable
private fun formatOptionLabel(kind: CoordinateFormatKind): String = when (kind) {
    CoordinateFormatKind.DD, CoordinateFormatKind.LINK -> stringResource(R.string.coord_option_deg)
    CoordinateFormatKind.DDM -> stringResource(R.string.coord_option_ddm)
    CoordinateFormatKind.DMS -> stringResource(R.string.coord_option_dms)
    CoordinateFormatKind.UTM -> stringResource(R.string.coord_option_utm)
    CoordinateFormatKind.MGRS -> stringResource(R.string.coord_option_mgrs)
}

private fun singleFieldPlaceholder(kind: CoordinateFormatKind): String = when (kind) {
    CoordinateFormatKind.DD, CoordinateFormatKind.LINK -> "13.626084° N 44.094411° E"
    CoordinateFormatKind.DDM -> "13°37.5650' N 44°05.6647' E"
    CoordinateFormatKind.DMS -> "13°37'33.90\" N 44°05'39.88\" E"
    CoordinateFormatKind.UTM -> "38 P 402045 1506556"
    CoordinateFormatKind.MGRS -> "38P MA 02045 06556"
}

@Composable
fun CoordinateFormatBadge(
    badge: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = BalaghatTheme.colors.accent.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Text(
            text = badge,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            color = BalaghatTheme.colors.accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        )
    }
}

@Composable
fun CoordUnderlineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next
) {
    var focused by remember { mutableStateOf(false) }
    val lineColor = if (focused) BalaghatTheme.colors.accent else BalaghatTheme.colors.divider
    val lineThickness = if (focused) 1.8.dp else 1.dp

    Column(modifier = modifier) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BalaghatTheme.colors.secondaryText.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 15.sp,
                    color = BalaghatTheme.colors.primaryText,
                    fontWeight = FontWeight.Normal
                ),
                cursorBrush = SolidColor(BalaghatTheme.colors.accent),
                keyboardOptions = KeyboardOptions(
                    keyboardType = keyboardType,
                    capitalization = capitalization,
                    imeAction = imeAction
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
            )
        }
        HorizontalDivider(thickness = lineThickness, color = lineColor)
    }
}

@Composable
private fun UnitSymbolText(symbol: String) {
    Text(
        text = symbol,
        style = MaterialTheme.typography.titleMedium,
        color = BalaghatTheme.colors.secondaryText
    )
}

@Composable
private fun HemiButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = BalaghatTheme.colors.tabContainer,
        modifier = Modifier
            .defaultMinSize(minWidth = 36.dp, minHeight = 34.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = BalaghatTheme.colors.primaryText
            )
        }
    }
}

@Composable
private fun SimpleTwoChoiceDialog(
    options: List<Char>,
    selected: Char,
    onSelect: (Char) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = BalaghatTheme.colors.card,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                options.forEach { ch ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(ch) }
                            .padding(horizontal = 24.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = ch.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (ch == selected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (ch == selected) BalaghatTheme.colors.accent else BalaghatTheme.colors.primaryText
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = BalaghatTheme.colors.accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UtmBandPickerDialog(
    selectedBand: Char,
    onSelect: (Char) -> Unit,
    onDismiss: () -> Unit
) {
    val northLabel = stringResource(R.string.coord_band_north)
    val southLabel = stringResource(R.string.coord_band_south)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(BalaghatDimens.DialogCornerRadius),
            color = BalaghatTheme.colors.card,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                Text(
                    text = stringResource(R.string.coord_utm_zone_band),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = BalaghatTheme.colors.primaryText,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
                HorizontalDivider(color = BalaghatTheme.colors.divider)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    GridCoordinateConverter.BAND_LETTERS.reversed().forEach { band ->
                        val bounds = GridCoordinateConverter.bandLatitudeBounds(band)
                        val isSouth = GridCoordinateConverter.isSouthernBand(band)
                        val hemiText = if (isSouth) southLabel else northLabel
                        val rangeText = bounds?.let { (minLat, maxLat) ->
                            "${abs(minLat).toInt()}°–${abs(maxLat).toInt()}° $hemiText"
                        }.orEmpty()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(band) }
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = band.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = if (band == selectedBand) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (band == selectedBand) BalaghatTheme.colors.accent else BalaghatTheme.colors.primaryText
                            )
                            Text(
                                text = rangeText,
                                style = MaterialTheme.typography.bodySmall,
                                color = BalaghatTheme.colors.secondaryText
                            )
                        }
                    }
                }
                HorizontalDivider(color = BalaghatTheme.colors.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = BalaghatTheme.colors.accent
                        )
                    }
                }
            }
        }
    }
}
