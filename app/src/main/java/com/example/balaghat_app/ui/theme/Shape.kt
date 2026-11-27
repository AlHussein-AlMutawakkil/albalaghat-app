package com.example.balaghat_app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object BalaghatDimens {
    val CardCornerRadius = 28.dp
    val CardHorizontalMargin = 12.dp
    val CardSpacing = 12.dp
    val ListRowMinHeight = 58.dp
    val DividerInset = 16.dp
    val BottomSheetCornerRadius = 28.dp
}

val BalaghatShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(BalaghatDimens.CardCornerRadius),
    extraLarge = RoundedCornerShape(BalaghatDimens.CardCornerRadius)
)
