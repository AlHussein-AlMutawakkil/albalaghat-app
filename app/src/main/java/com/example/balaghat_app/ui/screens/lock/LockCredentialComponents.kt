package com.example.balaghat_app.ui.screens.lock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.balaghat_app.R
import com.example.balaghat_app.domain.security.LockCredentialHelper
import com.example.balaghat_app.ui.theme.BalaghatDimens
import com.example.balaghat_app.ui.theme.BalaghatTheme
import kotlinx.coroutines.delay
import kotlin.math.hypot

private val LockErrorRed = Color(0xFFE53935)
private const val PATTERN_ERROR_DISPLAY_MS = 750L

@Composable
fun LockDialogContainer(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(BalaghatDimens.DialogCornerRadius),
            color = BalaghatTheme.colors.card,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 360.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content
            )
        }
    }
}

/**
 * Flexible PIN entry with no fixed upper length, empty-state horizontal indicator bar,
 * auto-scrolling dots row for arbitrarily long PINs, and LTR numeric keypad.
 */
@Composable
fun PinCodeEntrySection(
    pin: String,
    onPinChange: (String) -> Unit,
    onConfirm: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val dotsScrollState = rememberScrollState()

    LaunchedEffect(pin.length) {
        if (pin.isNotEmpty()) {
            dotsScrollState.animateScrollTo(dotsScrollState.maxValue)
        }
    }

    val isConfirmReady = enabled && LockCredentialHelper.isValidPin(pin)
    val dotColor = if (isError) LockErrorRed else BalaghatTheme.colors.accent

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            if (pin.isEmpty()) {
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(
                            if (isError) LockErrorRed
                            else BalaghatTheme.colors.secondaryText.copy(alpha = 0.55f)
                        )
                )
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(dotsScrollState),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pin.length) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val digitRows = listOf(
                    listOf('1', '2', '3'),
                    listOf('4', '5', '6'),
                    listOf('7', '8', '9')
                )
                digitRows.forEach { rowDigits ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowDigits.forEach { digit ->
                            PinDigitKey(
                                digit = digit,
                                enabled = enabled,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPinChange(pin + digit)
                                }
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Backspace key
                    Surface(
                        shape = CircleShape,
                        color = BalaghatTheme.colors.tabContainer,
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .clickable(enabled = enabled && pin.isNotEmpty()) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (pin.isNotEmpty()) {
                                    onPinChange(pin.dropLast(1))
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                contentDescription = stringResource(R.string.lock_backspace_cd),
                                tint = if (enabled && pin.isNotEmpty()) {
                                    BalaghatTheme.colors.primaryText
                                } else {
                                    BalaghatTheme.colors.secondaryText.copy(alpha = 0.4f)
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // 0 digit
                    PinDigitKey(
                        digit = '0',
                        enabled = enabled,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPinChange(pin + '0')
                        }
                    )

                    // Confirm key (active only when >= 4 digits)
                    Surface(
                        shape = CircleShape,
                        color = if (isConfirmReady) {
                            BalaghatTheme.colors.accent
                        } else {
                            BalaghatTheme.colors.tabContainer
                        },
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .clickable(enabled = isConfirmReady) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onConfirm(pin)
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = stringResource(R.string.action_confirm),
                                tint = if (isConfirmReady) {
                                    BalaghatTheme.colors.onAccent
                                } else {
                                    BalaghatTheme.colors.secondaryText.copy(alpha = 0.4f)
                                },
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinDigitKey(
    digit: Char,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = BalaghatTheme.colors.tabContainer,
        modifier = Modifier
            .size(62.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit.toString(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 22.sp
                ),
                color = if (enabled) {
                    BalaghatTheme.colors.primaryText
                } else {
                    BalaghatTheme.colors.secondaryText.copy(alpha = 0.4f)
                }
            )
        }
    }
}

/**
 * Samsung One UI-inspired 3x3 pattern canvas:
 * - Always LTR layout for consistent 0..8 coordinate indexing
 * - Clean dots without outer rings (3.5.dp unselected, 4.5.dp selected)
 * - 3.dp connecting lines + 2.5.dp trailing finger line (alpha 0.55f)
 * - Auto-inserts collinear midpoint nodes and gives haptic feedback per new node
 * - Displays error state in red for 750ms before auto-clearing
 */
@Composable
fun PatternLockCanvas(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    keepPatternAfterRelease: Boolean = false,
    resetSignal: Int = 0,
    onPatternChanged: (List<Int>) -> Unit = {},
    onPatternCompleted: (List<Int>) -> Unit,
    onErrorFinished: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val currentEnabled by rememberUpdatedState(enabled)
    val currentIsError by rememberUpdatedState(isError)
    val currentKeepAfterRelease by rememberUpdatedState(keepPatternAfterRelease)
    val currentOnChanged by rememberUpdatedState(onPatternChanged)
    val currentOnCompleted by rememberUpdatedState(onPatternCompleted)
    val currentOnErrorFinished by rememberUpdatedState(onErrorFinished)

    var selectedNodes by remember { mutableStateOf<List<Int>>(emptyList()) }
    var activeDragPos by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(resetSignal) {
        selectedNodes = emptyList()
        activeDragPos = null
    }

    LaunchedEffect(isError) {
        if (isError) {
            delay(PATTERN_ERROR_DISPLAY_MS)
            selectedNodes = emptyList()
            activeDragPos = null
            currentOnErrorFinished()
        }
    }

    val lineAndActiveColor = if (isError) LockErrorRed else BalaghatTheme.colors.accent
    val inactiveDotColor = BalaghatTheme.colors.secondaryText.copy(alpha = 0.55f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Canvas(
            modifier = modifier
                .aspectRatio(1f)
                .pointerInput(Unit) {
                    fun nodeCenters(): List<Offset> {
                        val side = minOf(size.width.toFloat(), size.height.toFloat())
                        val offsetX = (size.width - side) / 2f
                        val offsetY = (size.height - side) / 2f
                        val step = side / 3f
                        return (0 until 9).map { index ->
                            val r = index / 3
                            val c = index % 3
                            Offset(
                                x = offsetX + c * step + step / 2f,
                                y = offsetY + r * step + step / 2f
                            )
                        }
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!currentEnabled || currentIsError) {
                            return@awaitEachGesture
                        }

                        val centers = nodeCenters()
                        val hitRadius = minOf(size.width.toFloat(), size.height.toFloat()) / 6f * 0.72f

                        var currentList = emptyList<Int>()
                        val initialHit = centers.indexOfFirst { center ->
                            hypot(down.position.x - center.x, down.position.y - center.y) <= hitRadius
                        }
                        if (initialHit >= 0) {
                            currentList = LockCredentialHelper.appendPatternNode(currentList, initialHit)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }

                        selectedNodes = currentList
                        currentOnChanged(currentList)
                        var prevPos = down.position
                        activeDragPos = down.position
                        down.consume()

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break

                            if (!change.pressed) {
                                activeDragPos = null
                                val finalized = selectedNodes
                                if (finalized.isNotEmpty()) {
                                    currentOnCompleted(finalized)
                                    if (!currentKeepAfterRelease && !currentIsError) {
                                        // Parent may set isError synchronously inside onPatternCompleted;
                                        // wait for recomposition check unless cleared via resetSignal/error.
                                    }
                                }
                                change.consume()
                                break
                            }

                            val curPos = change.position
                            val segDx = curPos.x - prevPos.x
                            val segDy = curPos.y - prevPos.y
                            val segLenSq = segDx * segDx + segDy * segDy

                            // Order hit candidates along travel segment to preserve natural swipe order
                            val hits = (0 until 9).mapNotNull { idx ->
                                if (idx in currentList) return@mapNotNull null
                                val c = centers[idx]
                                val dist = LockCredentialHelper.distanceToSegment(
                                    px = c.x,
                                    py = c.y,
                                    x1 = prevPos.x,
                                    y1 = prevPos.y,
                                    x2 = curPos.x,
                                    y2 = curPos.y
                                )
                                if (dist <= hitRadius) {
                                    val t = if (segLenSq > 0.0001f) {
                                        (((c.x - prevPos.x) * segDx + (c.y - prevPos.y) * segDy) / segLenSq)
                                            .coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    }
                                    idx to t
                                } else {
                                    null
                                }
                            }.sortedBy { it.second }

                            var addedAny = false
                            for ((hitIdx, _) in hits) {
                                val nextList = LockCredentialHelper.appendPatternNode(currentList, hitIdx)
                                if (nextList.size > currentList.size) {
                                    currentList = nextList
                                    addedAny = true
                                }
                            }
                            if (addedAny) {
                                selectedNodes = currentList
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnChanged(currentList)
                            }

                            prevPos = curPos
                            activeDragPos = curPos
                            change.consume()
                        }
                    }
                }
        ) {
            val side = minOf(size.width, size.height)
            val offsetX = (size.width - side) / 2f
            val offsetY = (size.height - side) / 2f
            val step = side / 3f

            val centers = (0 until 9).map { index ->
                val r = index / 3
                val c = index % 3
                Offset(
                    x = offsetX + c * step + step / 2f,
                    y = offsetY + r * step + step / 2f
                )
            }

            // Connecting lines between selected dots (3.dp)
            if (selectedNodes.size >= 2) {
                val strokePx = 3.dp.toPx()
                for (i in 0 until selectedNodes.lastIndex) {
                    val start = centers[selectedNodes[i]]
                    val end = centers[selectedNodes[i + 1]]
                    drawLine(
                        color = lineAndActiveColor,
                        start = start,
                        end = end,
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Trailing finger line (2.5.dp, alpha 0.55f)
            val fingerPos = activeDragPos
            val lastNode = selectedNodes.lastOrNull()
            if (fingerPos != null && lastNode != null) {
                drawLine(
                    color = lineAndActiveColor.copy(alpha = 0.55f),
                    start = centers[lastNode],
                    end = fingerPos,
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Clean small dots without outer rings/halos (3.5.dp unselected, 4.5.dp selected)
            val unselectedRadius = 3.5.dp.toPx()
            val selectedRadius = 4.5.dp.toPx()
            val selectedSet = selectedNodes.toSet()

            centers.forEachIndexed { index, center ->
                val isNodeSelected = index in selectedSet
                drawCircle(
                    color = if (isNodeSelected) lineAndActiveColor else inactiveDotColor,
                    radius = if (isNodeSelected) selectedRadius else unselectedRadius,
                    center = center
                )
            }
        }
    }
}
