package com.example.doodlefrontend.views.widget

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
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
import androidx.glance.layout.padding
import androidx.glance.layout.size
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.model.getFontSize
import com.example.doodlefrontend.utils.SharedPrefManager

@Composable
fun WidgetContent(
    componentName: ComponentName,
    text: String,
    color: String,
    font: String,
    size: String
) {
    val context = LocalContext.current
    val widgetSize = LocalSize.current
    val metrics = context.resources.displayMetrics
    val rawWidthDp = widgetSize.width.value.takeIf { it.isFinite() && it > 32f } ?: 220f
    val rawHeightDp = widgetSize.height.value.takeIf { it.isFinite() && it > 32f } ?: 220f
    val contentWidthDp = (rawWidthDp - 32f).coerceAtLeast(1f)
    val contentHeightDp = (rawHeightDp - 32f).coerceAtLeast(1f)
    val backgroundColor = SharedPrefManager.parseColor(color, Color(0xFF800522))
    val doodleFont = DoodleFont.fromKey(font)
    val textBitmap = renderTextBitmap(
        context = context,
        text = text,
        doodleFont = doodleFont,
        size = size,
        backgroundColor = backgroundColor,
        contentWidthDp = contentWidthDp,
        contentHeightDp = contentHeightDp
    )
    val bitmapWidthDp = (textBitmap.width / metrics.density).dp
    val bitmapHeightDp = (textBitmap.height / metrics.density).dp

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(16.dp)
            .padding(16.dp)
            .background(backgroundColor)
            .clickable(
                actionStartActivity(
                    componentName = componentName
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(textBitmap),
            contentDescription = text,
            modifier = GlanceModifier.size(bitmapWidthDp, bitmapHeightDp),
            contentScale = ContentScale.Fit
        )
    }
}

private fun renderTextBitmap(
    context: Context,
    text: String,
    doodleFont: DoodleFont,
    size: String,
    backgroundColor: Color,
    contentWidthDp: Float,
    contentHeightDp: Float
): Bitmap {
    val metrics = context.resources.displayMetrics
    val textColor = if (ColorUtils.calculateLuminance(backgroundColor.toArgb()) > 0.5) {
        android.graphics.Color.WHITE
    } else {
        android.graphics.Color.BLACK
    }
    val maxWidthPx = (contentWidthDp * metrics.density).toInt().coerceAtLeast(1)
    val maxHeightPx = (contentHeightDp * metrics.density).toInt().coerceAtLeast(1)
    val typeface = ResourcesCompat.getFont(context, doodleFont.fontRes) ?: Typeface.DEFAULT
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        color = textColor
    }

    var currentSp = getFontSize(size).value
    var layout: StaticLayout
    while (true) {
        paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, currentSp, metrics)
        layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidthPx)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        val fitsHeight = layout.height <= maxHeightPx
        val fitsWidth = (0 until layout.lineCount).all { line ->
            layout.getLineWidth(line) <= maxWidthPx
        }
        if ((fitsHeight && fitsWidth) || currentSp <= 12f) {
            break
        }
        currentSp = (currentSp - 2f).coerceAtLeast(12f)
    }

    val heightPx = layout.height.coerceIn(1, maxHeightPx)
    return createBitmap(maxWidthPx, heightPx).apply {
        layout.draw(Canvas(this))
    }
}
