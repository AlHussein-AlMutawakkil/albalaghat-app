package com.example.balaghat_app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.balaghat_app.ui.theme.BalaghatTheme

/**
 * Centered floating Samsung One UI pill notification host replacing Material3's
 * edge-to-edge rectangular snackbar banner.
 */
@Composable
fun OneUiSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 28.dp,
    applyNavigationBarsPadding: Boolean = true,
    applyImePadding: Boolean = true
) {
    val isDark = BalaghatTheme.colors.isDark
    val containerColor = if (isDark) {
        Color(0xF038383C)
    } else {
        Color(0xEB5E5E5E)
    }
    val border = if (isDark) {
        BorderStroke(0.8.dp, Color.White.copy(alpha = 0.12f))
    } else {
        null
    }

    val hostModifier = modifier
        .fillMaxWidth()
        .let { if (applyNavigationBarsPadding) it.navigationBarsPadding() else it }
        .let { if (applyImePadding) it.imePadding() else it }
        .padding(horizontal = 24.dp)
        .padding(bottom = bottomPadding)

    SnackbarHost(
        hostState = hostState,
        modifier = hostModifier
    ) { snackbarData ->
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = containerColor,
                contentColor = Color.White,
                border = border,
                shadowElevation = if (isDark) 0.dp else 2.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .wrapContentWidth()
                    .widthIn(max = 360.dp)
            ) {
                val actionLabel = snackbarData.visuals.actionLabel
                Row(
                    modifier = Modifier.padding(
                        horizontal = 20.dp,
                        vertical = if (actionLabel != null) 10.dp else 12.dp
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = snackbarData.visuals.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        textAlign = if (actionLabel != null) TextAlign.Start else TextAlign.Center,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (actionLabel != null) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { snackbarData.performAction() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
