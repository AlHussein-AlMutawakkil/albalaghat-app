package com.example.balaghat_app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.model.AttachmentKind
import com.example.balaghat_app.domain.model.ReportAttachment
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.data.security.AppLockManager
import com.example.balaghat_app.domain.util.CoordinatesUtils
import com.example.balaghat_app.ui.screens.lock.startExternalActivitySafely
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import java.io.File

/**
 * Opens the given latitude and longitude in an external maps application safely through [AppLockManager].
 */
fun openCoordinatesInMaps(
    context: Context,
    appLockManager: AppLockManager?,
    latitude: Double,
    longitude: Double,
    label: String? = null
): Boolean {
    val resolvedLabel = label?.trim()?.takeIf { it.isNotEmpty() }
        ?: CoordinatesUtils.format(latitude, longitude)
    val uri = Uri.parse(
        "geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(resolvedLabel)})"
    )
    val intent = Intent(Intent.ACTION_VIEW, uri)
    return appLockManager.startExternalActivitySafely(context, intent)
}

/**
 * Leading icon stacked neatly above a compact coordinate format badge so no horizontal
 * width is taken away from the coordinate numbers.
 */
@Composable
fun LeadingIconWithFormatBadge(
    icon: ImageVector,
    formatBadge: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.widthIn(min = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = BalaghatTheme.colors.primaryText,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        CoordinateFormatBadge(badge = formatBadge)
    }
}

/**
 * Two-line vertical LTR coordinate stack (top value directly above bottom value) aligned
 * at the container's edge regardless of overall RTL UI direction.
 */
@Composable
fun VerticalCoordinatesBlock(
    line1: String,
    line2: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = line1,
                style = style,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = line2,
                style = style,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Shared One UI location list row displaying an optional name above vertical LTR coordinates
 * with a compact format badge tucked under the leading pin icon.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReportLocationListRow(
    location: ReportLocation,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    trailingContent: @Composable () -> Unit
) {
    val (line1, line2) = CoordinatesUtils.splitVerticalLines(
        rawText = location.resolvedCoordinateText(),
        kind = location.formatKind,
        latitude = location.latitude,
        longitude = location.longitude
    )
    val locName = location.name?.trim()?.takeIf { it.isNotEmpty() }
    val formatBadge = location.formatKind.shortBadge()

    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        )
    } else {
        Modifier.clickable(onClick = onClick)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(clickModifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LeadingIconWithFormatBadge(
            icon = Icons.Outlined.LocationOn,
            formatBadge = formatBadge
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            if (locName != null) {
                Text(
                    text = locName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = BalaghatTheme.colors.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                VerticalCoordinatesBlock(
                    line1 = line1,
                    line2 = line2,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BalaghatTheme.colors.secondaryText
                )
            } else {
                VerticalCoordinatesBlock(
                    line1 = line1,
                    line2 = line2,
                    style = MaterialTheme.typography.bodyLarge,
                    color = BalaghatTheme.colors.primaryText
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        trailingContent()
    }
}

/**
 * Shared One UI 3-column attachment grid card used across report details and report editor.
 */
@Composable
fun ReportAttachmentsGridCard(
    attachments: List<ReportAttachment>,
    formatSize: (Long?) -> String?,
    onItemClick: (Int, ReportAttachment) -> Unit,
    onRemoveItem: ((Int, ReportAttachment) -> Unit)? = null,
    cardContainerColor: Color = BalaghatTheme.colors.card,
    tileContainerColor: Color = BalaghatTheme.colors.tabContainer,
    cardCornerRadius: Dp = BalaghatDimens.CardCornerRadius,
    tileCornerRadius: Dp = 16.dp
) {
    OneUiCard(
        containerColor = cardContainerColor,
        cornerRadius = cardCornerRadius,
        contentPaddingVertical = 12.dp
    ) {
        Text(
            text = stringResource(R.string.label_attachments),
            style = MaterialTheme.typography.labelLarge,
            color = BalaghatTheme.colors.secondaryText,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        val rows = attachments.withIndex().toList().chunked(3)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { indexedAttachment ->
                        val index = indexedAttachment.index
                        val attachment = indexedAttachment.value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(tileCornerRadius),
                                color = tileContainerColor,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(tileCornerRadius))
                                    .clickable { onItemClick(index, attachment) }
                            ) {
                                if (attachment.kind == AttachmentKind.IMAGE) {
                                    AsyncImage(
                                        model = File(attachment.filePath),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Description,
                                            contentDescription = null,
                                            tint = BalaghatTheme.colors.primaryText,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = attachment.resolvedDisplayName(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BalaghatTheme.colors.primaryText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sizeLabel = formatSize(attachment.sizeBytes)
                                        if (sizeLabel != null) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = sizeLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = BalaghatTheme.colors.secondaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            if (onRemoveItem != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = BalaghatTheme.colors.primaryText.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .clickable { onRemoveItem(index, attachment) }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = null,
                                            tint = BalaghatTheme.colors.card,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
