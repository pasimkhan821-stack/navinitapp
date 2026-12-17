package com.example.naviniti

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.maps.android.compose.*

// ─── Paper boat ───────────────────────────────────────────────────

fun createPaperBoatBitmap(
    color:  Int = Color(0xFF4285F4).toArgb(),
    sizePx: Int = 120
): BitmapDescriptor {
    val textLabel = "Live Location"
    val textSize  = sizePx * 0.28f
    val padding   = sizePx * 0.15f

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.textSize = textSize
        typeface      = Typeface.DEFAULT_BOLD
        this.color    = android.graphics.Color.WHITE
    }
    val textWidth = textPaint.measureText(textLabel)
    val labelH    = textSize + padding * 1.4f
    val canvasW   = (textWidth + padding * 2).coerceAtLeast(sizePx.toFloat())
    val canvasH   = labelH + sizePx.toFloat()

    val bmp    = Bitmap.createBitmap(canvasW.toInt(), canvasH.toInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx     = canvasW / 2f

    val pillLeft   = cx - textWidth / 2f - padding
    val pillRight  = cx + textWidth / 2f + padding
    val pillRadius = labelH / 2f

    canvas.drawRoundRect(
        pillLeft, 0f, pillRight, labelH, pillRadius, pillRadius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style      = Paint.Style.FILL
        }
    )
    canvas.drawRoundRect(
        pillLeft, 0f, pillRight, labelH, pillRadius, pillRadius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color  = android.graphics.Color.WHITE
            style       = Paint.Style.STROKE
            strokeWidth = sizePx * 0.03f
        }
    )
    canvas.drawText(textLabel, cx - textWidth / 2f, labelH - padding * 0.6f, textPaint)

    val arrowOffsetY = labelH
    val r   = sizePx * 0.44f
    val acx = cx
    val acy = arrowOffsetY + sizePx / 2f

    val arrowPath = Path().apply {
        moveTo(acx,              acy - r)
        lineTo(acx + r * 0.75f, acy + r * 0.68f)
        lineTo(acx,              acy + r * 0.22f)
        lineTo(acx - r * 0.75f, acy + r * 0.68f)
        close()
    }

    canvas.save()
    canvas.translate(sizePx * 0.03f, sizePx * 0.05f)
    canvas.drawPath(arrowPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.argb(70, 0, 0, 0)
        maskFilter = BlurMaskFilter(sizePx * 0.1f, BlurMaskFilter.Blur.NORMAL)
    })
    canvas.restore()

    canvas.drawPath(arrowPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color  = android.graphics.Color.WHITE
        style       = Paint.Style.STROKE
        strokeWidth = sizePx * 0.06f
        strokeJoin  = Paint.Join.ROUND
    })
    canvas.drawPath(arrowPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style      = Paint.Style.FILL
    })
    canvas.drawLine(
        acx, acy - r * 0.9f, acx, acy + r * 0.18f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color  = android.graphics.Color.argb(150, 255, 255, 255)
            style       = Paint.Style.STROKE
            strokeWidth = sizePx * 0.028f
            pathEffect  = DashPathEffect(
                floatArrayOf(sizePx * 0.09f, sizePx * 0.055f), 0f
            )
            strokeCap = Paint.Cap.ROUND
        }
    )
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color  = android.graphics.Color.argb(70, 255, 255, 255)
        style       = Paint.Style.STROKE
        strokeWidth = sizePx * 0.02f
        strokeCap   = Paint.Cap.ROUND
    }.let { p ->
        canvas.drawLine(acx, acy - r * 0.9f, acx - r * 0.75f, acy + r * 0.68f, p)
        canvas.drawLine(acx, acy - r * 0.9f, acx + r * 0.75f, acy + r * 0.68f, p)
    }
    canvas.drawCircle(
        acx, acy - r * 0.95f, sizePx * 0.045f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.WHITE
            style      = Paint.Style.FILL
        }
    )
    return BitmapDescriptorFactory.fromBitmap(bmp)
}

// ─── Building icon ────────────────────────────────────────────────

fun createBuildingBitmap(
    name:   String,
    sizePx: Int = 100
): BitmapDescriptor {
    val textSize = sizePx * 0.22f
    val padding  = sizePx * 0.15f

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.textSize = textSize
        typeface      = Typeface.DEFAULT_BOLD
        this.color    = android.graphics.Color.argb(255, 40, 40, 40)
    }
    val textWidth = textPaint.measureText(name)
    val labelH    = textSize + padding * 1.2f
    val canvasW   = (textWidth + padding * 2).coerceAtLeast(sizePx.toFloat())
    val canvasH   = labelH + sizePx * 1.1f

    val bmp    = Bitmap.createBitmap(canvasW.toInt(), canvasH.toInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx     = canvasW / 2f

    // Label pill
    val pillLeft   = cx - textWidth / 2f - padding
    val pillRight  = cx + textWidth / 2f + padding
    val pillRadius = labelH / 2f
    canvas.drawRoundRect(
        pillLeft, 0f, pillRight, labelH, pillRadius, pillRadius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.WHITE
            style      = Paint.Style.FILL
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(60, 0, 0, 0))
        }
    )
    canvas.drawText(name, cx - textWidth / 2f, labelH - padding * 0.4f, textPaint)

    // Building body
    val iconTop  = labelH + sizePx * 0.05f
    val iconSize = sizePx * 0.9f
    val left     = cx - iconSize / 2f
    val right    = cx + iconSize / 2f
    val bottom   = iconTop + iconSize
    val bColor   = android.graphics.Color.argb(255, 66, 133, 244)

    // Shadow
    canvas.drawRoundRect(
        left + 4f, iconTop + 6f, right + 4f, bottom + 4f, 8f, 8f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.argb(50, 0, 0, 0)
            maskFilter = BlurMaskFilter(8f, BlurMaskFilter.Blur.NORMAL)
        }
    )

    // Body
    canvas.drawRoundRect(
        left, iconTop, right, bottom, 8f, 8f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = bColor
            style      = Paint.Style.FILL
        }
    )

    // Roof
    val roofPath = Path().apply {
        moveTo(cx,                    iconTop - iconSize * 0.18f)
        lineTo(left  - iconSize * 0.05f, iconTop + iconSize * 0.08f)
        lineTo(right + iconSize * 0.05f, iconTop + iconSize * 0.08f)
        close()
    }
    canvas.drawPath(roofPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.argb(255, 30, 90, 200)
        style      = Paint.Style.FILL
    })

    // Windows
    val winPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.argb(200, 255, 255, 180)
        style      = Paint.Style.FILL
    }
    val winW = iconSize * 0.18f
    val winH = iconSize * 0.16f
    val cols = 3
    val rows = 2
    val hGap = (iconSize - cols * winW) / (cols + 1)
    val vGap = iconSize * 0.12f
    for (row in 0 until rows) {
        for (col in 0 until cols) {
            val wx = left + hGap + col * (winW + hGap)
            val wy = iconTop + vGap + row * (winH + vGap * 1.2f) + iconSize * 0.12f
            canvas.drawRoundRect(wx, wy, wx + winW, wy + winH, 3f, 3f, winPaint)
        }
    }

    // Door
    val doorW = iconSize * 0.22f
    val doorH = iconSize * 0.28f
    val doorX = cx - doorW / 2f
    val doorY = bottom - doorH
    canvas.drawRoundRect(
        doorX, doorY, doorX + doorW, bottom, 4f, 4f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.argb(255, 20, 60, 160)
            style      = Paint.Style.FILL
        }
    )

    // White border
    canvas.drawRoundRect(
        left, iconTop, right, bottom, 8f, 8f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color  = android.graphics.Color.WHITE
            style       = Paint.Style.STROKE
            strokeWidth = sizePx * 0.04f
        }
    )

    return BitmapDescriptorFactory.fromBitmap(bmp)
}

// ─── Red dot with label ───────────────────────────────────────────

fun createLabeledDotBitmap(
    name:   String,
    sizePx: Int = 84
): BitmapDescriptor {
    val dotRadius = sizePx * 0.36f
    val textSize  = sizePx * 0.38f
    val padding   = sizePx * 0.18f

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.textSize = textSize
        typeface      = Typeface.DEFAULT_BOLD
        this.color    = android.graphics.Color.argb(255, 50, 50, 50)
    }
    val textWidth  = textPaint.measureText(name)
    val canvasW    = (textWidth + padding * 2).coerceAtLeast(sizePx.toFloat())
    val canvasH    = textSize + padding + sizePx.toFloat()
    val bmp        = Bitmap.createBitmap(canvasW.toInt(), canvasH.toInt(), Bitmap.Config.ARGB_8888)
    val canvas     = Canvas(bmp)
    val cx         = canvasW / 2f
    val dotCy      = canvasH - sizePx / 2f
    val pillBottom = textSize + padding * 1.2f
    val pillRadius = pillBottom / 2f

    canvas.drawRoundRect(
        cx - textWidth / 2f - padding, 0f,
        cx + textWidth / 2f + padding, pillBottom,
        pillRadius, pillRadius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.WHITE
            style      = Paint.Style.FILL
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(60, 0, 0, 0))
        }
    )
    canvas.drawText(name, cx - textWidth / 2f, pillBottom - padding * 0.5f, textPaint)

    canvas.drawCircle(cx + sizePx * 0.06f, dotCy + sizePx * 0.06f, dotRadius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.argb(60, 0, 0, 0)
            maskFilter = BlurMaskFilter(sizePx * 0.15f, BlurMaskFilter.Blur.NORMAL)
        }
    )
    canvas.drawCircle(cx, dotCy, dotRadius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color  = android.graphics.Color.WHITE
            style       = Paint.Style.STROKE
            strokeWidth = sizePx * 0.12f
        }
    )
    canvas.drawCircle(cx, dotCy, dotRadius,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.argb(255, 220, 50, 50)
            style      = Paint.Style.FILL
        }
    )
    canvas.drawCircle(
        cx - dotRadius * 0.25f, dotCy - dotRadius * 0.25f, dotRadius * 0.28f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = android.graphics.Color.argb(100, 255, 255, 255)
            style      = Paint.Style.FILL
        }
    )
    return BitmapDescriptorFactory.fromBitmap(bmp)
}

// ─── Composable ───────────────────────────────────────────────────

@Composable
fun LocationMarkerOverlay(
    state:               LocationState,
    cameraPositionState: CameraPositionState,
    onBuildingClick:     (CampusPlace) -> Unit = {}
) {
    val position = state.position ?: return

    val animatedBearing by animateFloatAsState(
        targetValue   = state.bearing,
        animationSpec = tween(400, easing = LinearEasing),
        label         = "bearing"
    )

    val markerArgb = when (state.positionSource) {
        PositionSource.GPS_EKF     -> Color(0xFF4285F4).toArgb()
        PositionSource.MAP_MATCHED -> Color(0xFF34A853).toArgb()
        PositionSource.WIFI        -> Color(0xFFFF6D00).toArgb()
    }
    val fillColor = when (state.positionSource) {
        PositionSource.GPS_EKF     -> Color(0x224285F4)
        PositionSource.MAP_MATCHED -> Color(0x2234A853)
        PositionSource.WIFI        -> Color(0x22FF6D00)
    }
    val strokeColor = when (state.positionSource) {
        PositionSource.GPS_EKF     -> Color(0x664285F4)
        PositionSource.MAP_MATCHED -> Color(0x6634A853)
        PositionSource.WIFI        -> Color(0x66FF6D00)
    }

    val paperBoatIcon = remember(markerArgb) {
        createPaperBoatBitmap(color = markerArgb, sizePx = 120)
    }

    val markerIcons = remember {
        allCampusPlaces.map { place ->
            if (place.name in buildingPlaceNames)
                createBuildingBitmap(name = place.name, sizePx = 100)
            else
                createLabeledDotBitmap(name = place.name, sizePx = 84)
        }
    }

    Circle(
        center      = position,
        radius      = state.accuracyMeters.toDouble().coerceAtLeast(3.0),
        fillColor   = fillColor,
        strokeColor = strokeColor,
        strokeWidth = 2f
    )

    val markerState = rememberMarkerState(position = position)
    LaunchedEffect(position) { markerState.position = position }

    Marker(
        state    = markerState,
        icon     = paperBoatIcon,
        title    = "Live Location",
        snippet  = when (state.positionSource) {
            PositionSource.GPS_EKF     -> "GPS + EKF"
            PositionSource.MAP_MATCHED -> "Map Matched"
            PositionSource.WIFI        -> "WiFi Indoor"
        },
        rotation = animatedBearing,
        flat     = true,
        zIndex   = 2f
    )

    val campusMarkerStates = remember {
        allCampusPlaces.map { place -> MarkerState(position = place.position) }
    }

    allCampusPlaces.forEachIndexed { index, place ->
        Marker(
            state   = campusMarkerStates[index],
            icon    = markerIcons[index],
            title   = place.name,
            snippet = if (place.name in buildingPlaceNames)
                "Tap for building info"
            else
                "IIITDM Kurnool",
            zIndex  = 1f,
            onClick = {
                if (place.name in buildingPlaceNames) {
                    onBuildingClick(place)
                }
                false
            }
        )
    }
}