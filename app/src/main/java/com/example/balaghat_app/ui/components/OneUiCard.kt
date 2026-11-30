package com.example.balaghat_app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme

/**
 * Samsung One UI grouped card: 28dp corners, flat zero-shadow surface, no border,
 * 12dp default horizontal screen margins.
 */
@Composable
fun OneUiCard(
    modifier: Modifier = Modifier,
    horizontalMargin: Dp = BalaghatDimens.CardHorizontalMargin,
    contentPaddingVertical: Dp = 4.dp,
    containerColor: Color = BalaghatTheme.colors.card,
    cornerRadius: Dp = BalaghatDimens.CardCornerRadius,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardShape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalMargin)
            .clip(cardShape),
        shape = cardShape,
        color = containerColor,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = contentPaddingVertical),
            content = content
        )
    }
}

/**
 * Hairline divider inset 16dp from both edges so it does not touch card borders.
 */
@Composable
fun OneUiDivider(
    modifier: Modifier = Modifier,
    inset: Dp = BalaghatDimens.DividerInset
) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = inset),
        thickness = 0.8.dp,
        color = BalaghatTheme.colors.divider
    )
}
