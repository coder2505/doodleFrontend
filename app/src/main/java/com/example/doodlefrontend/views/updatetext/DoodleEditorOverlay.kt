package com.example.doodlefrontend.views.updatetext

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.doodlefrontend.R
import com.example.doodlefrontend.model.DoodleBrushSize
import com.example.doodlefrontend.model.DoodlePoint
import com.example.doodlefrontend.model.DoodleStroke
import com.example.doodlefrontend.ui.theme.DoodleFrontendTheme
import com.example.doodlefrontend.ui.theme.notcursiveFont
import com.example.doodlefrontend.ui.theme.peach
import com.example.doodlefrontend.utils.DoodleColorUtils
import com.example.doodlefrontend.utils.HapticUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DoodleEditorOverlay(
    elementId: String,
    strokes: List<DoodleStroke>,
    backgroundColorHex: String,
    onAddStroke: (DoodleStroke) -> Unit,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    onFinishEditing: () -> Unit,
    modifier: Modifier = Modifier,
    previewBoundsInOverlay: Rect? = null
) {
    BackHandler { onFinishEditing() }

    val density = LocalDensity.current
    val previewBackgroundColor = DoodleColorUtils.parseColor(backgroundColorHex, Color.White)
    val defaultBrushHex = if (previewBackgroundColor.luminance() < 0.35f) "#FFFFFF" else "#000000"
    val padBorderColor = Color.Black

    var brushColorHex by remember(elementId) { mutableStateOf(defaultBrushHex) }
    var selectedBrushSize by remember(elementId) { mutableStateOf(DoodleBrushSize.M) }
    val activePoints = remember(elementId) { mutableStateListOf<DoodlePoint>() }
    var padSizePx by remember { mutableIntStateOf(0) }

    val latestPadSizePx by rememberUpdatedState(padSizePx)
    val latestBrushColorHex by rememberUpdatedState(brushColorHex)
    val latestBrushSize by rememberUpdatedState(selectedBrushSize)
    val latestOnAddStroke by rememberUpdatedState(onAddStroke)

    val hasStrokes = strokes.isNotEmpty()
    val padCornerRadius = 16.dp
    val padShape = RoundedCornerShape(padCornerRadius)
    val canvasBounds = previewBoundsInOverlay?.takeIf { it.width > 0f && it.height > 0f }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val canvasCutout = Path().apply {
                    canvasBounds?.let { addRoundRect(RoundRect(it, CornerRadius(padCornerRadius.toPx()))) }
                }
                clipPath(canvasCutout, clipOp = ClipOp.Difference) {
                    drawRect(Color.Black.copy(alpha = 0.6f))
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onFinishEditing() }
    ) {
        val padPlacementModifier = if (canvasBounds != null) {
            Modifier
                .offset {
                    IntOffset(
                        canvasBounds.left.roundToInt(),
                        canvasBounds.top.roundToInt()
                    )
                }
                .size(
                    width = with(density) { canvasBounds.width.toDp() },
                    height = with(density) { canvasBounds.height.toDp() }
                )
        } else {
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
        }

        Box(
            modifier = padPlacementModifier
                .clip(padShape)
                .background(
                    if (canvasBounds != null) Color.Transparent else previewBackgroundColor,
                    padShape
                )
                .border(2.dp, padBorderColor, padShape)
                .onSizeChanged { padSizePx = it.width }
                .pointerInput(elementId) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val side = latestPadSizePx.toFloat()
                        if (side <= 0f) return@awaitEachGesture

                        activePoints.clear()
                        activePoints.add(
                            DoodlePoint(
                                x = (down.position.x / side).coerceIn(0f, 1f),
                                y = (down.position.y / side).coerceIn(0f, 1f)
                            )
                        )

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            change.consume()
                            if (!change.pressed) break
                            val nx = (change.position.x / side).coerceIn(0f, 1f)
                            val ny = (change.position.y / side).coerceIn(0f, 1f)
                            val last = activePoints.lastOrNull()
                            if (last == null || hypot(nx - last.x, ny - last.y) > 0.003f) {
                                activePoints.add(DoodlePoint(nx, ny))
                            }
                        }

                        if (activePoints.isNotEmpty()) {
                            latestOnAddStroke(
                                DoodleStroke(
                                    points = activePoints.toList(),
                                    colorHex = latestBrushColorHex,
                                    strokeWidthFraction = latestBrushSize.widthFraction
                                )
                            )
                            activePoints.clear()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (!hasStrokes && activePoints.isEmpty()) {
                DrawHereHint(color = DoodleColorUtils.parseColor(defaultBrushHex, Color.Black))
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawDoodleStrokes(strokes)
                if (activePoints.isNotEmpty()) {
                    drawDoodleStrokes(
                        listOf(
                            DoodleStroke(
                                points = activePoints.toList(),
                                colorHex = brushColorHex,
                                strokeWidthFraction = selectedBrushSize.widthFraction
                            )
                        )
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onUndoStroke,
                    enabled = hasStrokes,
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = peach,
                        disabledContentColor = peach.copy(alpha = 0.35f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo"
                    )
                }
                IconButton(
                    onClick = onClearStrokes,
                    enabled = hasStrokes,
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = peach,
                        disabledContentColor = peach.copy(alpha = 0.35f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear"
                    )
                }
            }

            Button(
                onClick = onFinishEditing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                )
            ) {
                Text(
                    text = "Done",
                    fontFamily = notcursiveFont,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                .background(Color(0xFFFFFBEC))
                .border(
                    width = 1.dp,
                    color = Color(0x66000000),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextColorRow(
                selectedColorHex = brushColorHex,
                onColorSelected = { brushColorHex = it }
            )
            DoodleBrushSizeRow(
                selectedSize = selectedBrushSize,
                onSizeSelected = { selectedBrushSize = it }
            )
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

@Composable
private fun DrawHereHint(color: Color) {
    val penPainter = painterResource(R.drawable.edittext)
    val transition = rememberInfiniteTransition(label = "drawHint")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 2800
                0f at 0 using FastOutSlowInEasing
                1f at 1900
            }
        ),
        label = "drawHintProgress"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val side = size.minDimension
            val squiggle = Path().apply {
                for (i in 0..SQUIGGLE_STEPS) {
                    val t = i / SQUIGGLE_STEPS.toFloat()
                    val angle = t * 3f * 2f * PI.toFloat()
                    val x = side * (0.28f + 0.42f * t - 0.05f * sin(angle))
                    val y = side * (0.46f - 0.07f * (1f - cos(angle)))
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
            val measure = PathMeasure().apply { setPath(squiggle, forceClosed = false) }
            val drawnLength = measure.length * progress
            val drawn = Path()
            measure.getSegment(0f, drawnLength, drawn)
            drawPath(
                path = drawn,
                color = color.copy(alpha = 0.45f),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val tip = measure.getPosition(drawnLength)
            val penSize = 44.dp.toPx()
            translate(left = tip.x - penSize * PEN_TIP_X, top = tip.y - penSize * PEN_TIP_Y) {
                with(penPainter) { draw(Size(penSize, penSize)) }
            }
        }
        Text(
            text = "draw here",
            modifier = Modifier.align(BiasAlignment(0f, 0.2f)),
            fontFamily = notcursiveFont,
            fontSize = 24.sp,
            color = color.copy(alpha = 0.6f)
        )
    }
}

private const val SQUIGGLE_STEPS = 90

private const val PEN_TIP_X = 0.22f
private const val PEN_TIP_Y = 0.84f

@Composable
private fun DoodleBrushSizeRow(
    selectedSize: DoodleBrushSize,
    onSizeSelected: (DoodleBrushSize) -> Unit
) {
    val currentView = LocalView.current
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        DoodleBrushSize.entries.forEach { preset ->
            val isSelected = preset == selectedSize
            val dotDp = when (preset) {
                DoodleBrushSize.S -> 6.dp
                DoodleBrushSize.M -> 10.dp
                DoodleBrushSize.L -> 15.dp
                DoodleBrushSize.XL -> 21.dp
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .border(2.dp, Color.Black, CircleShape)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.Black else Color.White)
                    .clickable {
                        HapticUtils.performButtonHaptic(currentView)
                        onSizeSelected(preset)
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(dotDp)
                        .clip(CircleShape)
                        .background(if (isSelected) Color.White else Color.Black)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DoodleEditorOverlayPreview() {
    DoodleFrontendTheme {
        DoodleEditorOverlay(
            elementId = "1",
            strokes = emptyList(),
            backgroundColorHex = "#F2E199",
            onAddStroke = {},
            onUndoStroke = {},
            onClearStrokes = {},
            onFinishEditing = {}
        )
    }
}
