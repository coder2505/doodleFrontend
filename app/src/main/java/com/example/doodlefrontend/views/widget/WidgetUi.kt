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
import com.example.doodlefrontend.model.DoodleFont
import com.example.doodlefrontend.utils.SharedPrefManager

@Composable
fun WidgetContent(
    componentName: ComponentName,
    text: String,
    color: String,
    font: String
) {
    val context = LocalContext.current
    val backgroundColor = SharedPrefManager.parseColor(color, Color(0xFF800522))
    val doodleFont = DoodleFont.fromKey(font)
    val textBitmap = renderTextBitmap(context, text, doodleFont, backgroundColor)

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
            contentScale = ContentScale.Fit
        )
    }
}

private fun renderTextBitmap(
    context: Context,
    text: String,
    doodleFont: DoodleFont,
    backgroundColor: Color
): Bitmap {
    val metrics = context.resources.displayMetrics
    val textColor = if (ColorUtils.calculateLuminance(backgroundColor.toArgb()) > 0.5) {
        android.graphics.Color.WHITE
    } else {
        android.graphics.Color.BLACK
    }
    val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, doodleFont.fontRes) ?: Typeface.DEFAULT
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 48f, metrics)
        color = textColor
    }
    val maxWidthPx = (220f * metrics.density).toInt().coerceIn(1, 700)
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidthPx)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .build()
    val heightPx = layout.height.coerceIn(1, 700)
    return createBitmap(maxWidthPx, heightPx).apply {
        layout.draw(Canvas(this))
    }
}
