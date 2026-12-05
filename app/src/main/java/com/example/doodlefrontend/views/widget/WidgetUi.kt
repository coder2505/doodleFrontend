package com.example.doodlefrontend.views.widget

import android.content.ComponentName
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import com.example.doodlefrontend.model.CanvasElement
import com.example.doodlefrontend.model.ElementType
import com.example.doodlefrontend.renderer.DoodleSceneRenderer
import com.example.doodlefrontend.utils.DoodleColorUtils
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun WidgetContent(
    componentName: ComponentName,
    backgroundColorHex: String,
    elements: List<CanvasElement>,
    renderVersion: Long = 0L,
    sceneRenderer: DoodleSceneRenderer? = null
) {
    val context = LocalContext.current
    val widgetSize = LocalSize.current
    val metrics = context.resources.displayMetrics
    val resolvedRenderer = sceneRenderer ?: remember(context) { DoodleSceneRenderer(context) }

    val rawWidthDp = widgetSize.width.value.takeIf { it.isFinite() && it > 32f } ?: 220f
    val rawHeightDp = widgetSize.height.value.takeIf { it.isFinite() && it > 32f } ?: 220f
    val sidePx = (min(rawWidthDp, rawHeightDp) * metrics.density)
        .roundToInt()
        .coerceIn(DoodleSceneRenderer.MIN_SIDE_PX, DoodleSceneRenderer.MAX_SIDE_PX)

    val backgroundColor = DoodleColorUtils.parseColor(backgroundColorHex, Color(0xFF800522))
    val textElements = remember(elements) {
        elements.filter { it.type == ElementType.TEXT }
    }
    val sceneBitmap = remember(textElements, sidePx, renderVersion) {
        if (textElements.isEmpty()) null else resolvedRenderer.renderToBitmap(textElements, sidePx)
    }
    val contentDescription = textElements
        .mapNotNull { it.text?.content?.takeIf { text -> text.isNotBlank() } }
        .joinToString(separator = " ")
        .ifBlank { "Doodle widget" }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(16.dp)
            .background(backgroundColor)
            .clickable(actionStartActivity(componentName = componentName)),
        contentAlignment = Alignment.Center
    ) {
        sceneBitmap?.let { bitmap ->
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = contentDescription,
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }
    }
}
