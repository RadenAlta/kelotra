package com.kelotra.app.presentation.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.unit.dp
import com.kelotra.app.navigation.KelotraNavIcon
import com.kelotra.app.presentation.theme.KelotraDanger
import com.kelotra.app.presentation.theme.KelotraGreen
import com.kelotra.app.presentation.theme.KelotraInfo
import com.kelotra.app.presentation.theme.KelotraSuccess
import com.kelotra.app.presentation.theme.KelotraWarning

enum class KelotraDialogType {
    INFO,
    SUCCESS,
    WARNING,
    ERROR,
    CONFIRMATION,
}

@Composable
fun KelotraNavigationIcon(
    icon: KelotraNavIcon,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(
            width = w * 0.085f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        fun line(fromX: Float, fromY: Float, toX: Float, toY: Float) {
            drawLine(
                color = tint,
                start = Offset(fromX * w, fromY * h),
                end = Offset(toX * w, toY * h),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round,
            )
        }

        fun rect(x: Float, y: Float, width: Float, height: Float) {
            drawRect(
                color = tint,
                topLeft = Offset(x * w, y * h),
                size = Size(width * w, height * h),
                style = stroke,
            )
        }

        when (icon) {
            KelotraNavIcon.DASHBOARD -> {
                rect(0.18f, 0.18f, 0.24f, 0.24f)
                rect(0.58f, 0.18f, 0.24f, 0.24f)
                rect(0.18f, 0.58f, 0.24f, 0.24f)
                rect(0.58f, 0.58f, 0.24f, 0.24f)
            }
            KelotraNavIcon.INVENTORY -> {
                rect(0.2f, 0.28f, 0.6f, 0.48f)
                line(0.2f, 0.42f, 0.8f, 0.42f)
                line(0.38f, 0.28f, 0.38f, 0.18f)
                line(0.62f, 0.28f, 0.62f, 0.18f)
            }
            KelotraNavIcon.CATEGORY -> {
                rect(0.18f, 0.18f, 0.26f, 0.26f)
                rect(0.56f, 0.18f, 0.26f, 0.26f)
                rect(0.18f, 0.56f, 0.26f, 0.26f)
                rect(0.56f, 0.56f, 0.26f, 0.26f)
            }
            KelotraNavIcon.ASSIGNMENT -> {
                rect(0.24f, 0.18f, 0.52f, 0.66f)
                line(0.38f, 0.34f, 0.62f, 0.34f)
                line(0.34f, 0.5f, 0.66f, 0.5f)
                line(0.34f, 0.64f, 0.56f, 0.64f)
            }
            KelotraNavIcon.RETURN -> {
                line(0.72f, 0.28f, 0.32f, 0.28f)
                line(0.32f, 0.28f, 0.44f, 0.16f)
                line(0.32f, 0.28f, 0.44f, 0.4f)
                line(0.32f, 0.28f, 0.32f, 0.62f)
                line(0.32f, 0.62f, 0.74f, 0.62f)
            }
            KelotraNavIcon.HISTORY -> {
                drawCircle(
                    color = tint,
                    radius = w * 0.32f,
                    center = Offset(w * 0.5f, h * 0.52f),
                    style = stroke,
                )
                line(0.5f, 0.52f, 0.5f, 0.34f)
                line(0.5f, 0.52f, 0.64f, 0.6f)
                line(0.22f, 0.34f, 0.18f, 0.18f)
            }
            KelotraNavIcon.REPORT -> {
                line(0.24f, 0.76f, 0.76f, 0.76f)
                line(0.32f, 0.76f, 0.32f, 0.52f)
                line(0.5f, 0.76f, 0.5f, 0.32f)
                line(0.68f, 0.76f, 0.68f, 0.42f)
            }
            KelotraNavIcon.USERS -> {
                drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.38f, h * 0.36f), style = stroke)
                drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.64f, h * 0.4f), style = stroke)
                drawArc(tint, 205f, 130f, false, topLeft = Offset(w * 0.22f, h * 0.48f), size = Size(w * 0.32f, h * 0.32f), style = stroke)
                drawArc(tint, 205f, 130f, false, topLeft = Offset(w * 0.5f, h * 0.52f), size = Size(w * 0.28f, h * 0.28f), style = stroke)
            }
            KelotraNavIcon.SETTINGS -> {
                drawCircle(tint, radius = w * 0.18f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                line(0.5f, 0.16f, 0.5f, 0.26f)
                line(0.5f, 0.74f, 0.5f, 0.84f)
                line(0.16f, 0.5f, 0.26f, 0.5f)
                line(0.74f, 0.5f, 0.84f, 0.5f)
                line(0.26f, 0.26f, 0.34f, 0.34f)
                line(0.66f, 0.66f, 0.74f, 0.74f)
                line(0.74f, 0.26f, 0.66f, 0.34f)
                line(0.34f, 0.66f, 0.26f, 0.74f)
            }
            KelotraNavIcon.HOME -> {
                val path = Path().apply {
                    moveTo(w * 0.18f, h * 0.48f)
                    lineTo(w * 0.5f, h * 0.2f)
                    lineTo(w * 0.82f, h * 0.48f)
                    moveTo(w * 0.28f, h * 0.44f)
                    lineTo(w * 0.28f, h * 0.78f)
                    lineTo(w * 0.72f, h * 0.78f)
                    lineTo(w * 0.72f, h * 0.44f)
                }
                drawPath(path, tint, style = stroke)
            }
            KelotraNavIcon.SEARCH -> {
                drawCircle(tint, radius = w * 0.22f, center = Offset(w * 0.42f, h * 0.42f), style = stroke)
                line(0.58f, 0.58f, 0.78f, 0.78f)
            }
            KelotraNavIcon.NOTIFICATIONS -> {
                drawArc(tint, 200f, 140f, false, topLeft = Offset(w * 0.26f, h * 0.22f), size = Size(w * 0.48f, h * 0.48f), style = stroke)
                line(0.3f, 0.58f, 0.7f, 0.58f)
                line(0.36f, 0.58f, 0.3f, 0.7f)
                line(0.64f, 0.58f, 0.7f, 0.7f)
                line(0.44f, 0.78f, 0.56f, 0.78f)
            }
            KelotraNavIcon.PROFILE -> {
                drawCircle(tint, radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.36f), style = stroke)
                drawArc(tint, 200f, 140f, false, topLeft = Offset(w * 0.24f, h * 0.48f), size = Size(w * 0.52f, h * 0.34f), style = stroke)
            }
            KelotraNavIcon.LOGOUT -> {
                rect(0.18f, 0.22f, 0.34f, 0.56f)
                line(0.48f, 0.5f, 0.82f, 0.5f)
                line(0.68f, 0.34f, 0.82f, 0.5f)
                line(0.68f, 0.66f, 0.82f, 0.5f)
            }
        }
    }
}

@Composable
fun KelotraDialogIcon(
    type: KelotraDialogType,
    modifier: Modifier = Modifier,
) {
    val color = when (type) {
        KelotraDialogType.INFO -> KelotraInfo
        KelotraDialogType.SUCCESS -> KelotraSuccess
        KelotraDialogType.WARNING -> KelotraWarning
        KelotraDialogType.ERROR -> KelotraDanger
        KelotraDialogType.CONFIRMATION -> KelotraGreen
    }

    Canvas(modifier = modifier.size(36.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(
            width = w * 0.075f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )
        fun line(fromX: Float, fromY: Float, toX: Float, toY: Float) {
            drawLine(
                color = color,
                start = Offset(fromX * w, fromY * h),
                end = Offset(toX * w, toY * h),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round,
            )
        }

        when (type) {
            KelotraDialogType.SUCCESS -> {
                drawCircle(color, radius = w * 0.38f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                line(0.32f, 0.52f, 0.45f, 0.65f)
                line(0.45f, 0.65f, 0.7f, 0.38f)
            }
            KelotraDialogType.WARNING -> {
                val path = Path().apply {
                    moveTo(w * 0.5f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.76f)
                    lineTo(w * 0.18f, h * 0.76f)
                    close()
                }
                drawPath(path, color, style = stroke)
                line(0.5f, 0.38f, 0.5f, 0.56f)
                drawCircle(color, radius = w * 0.025f, center = Offset(w * 0.5f, h * 0.66f))
            }
            KelotraDialogType.ERROR -> {
                drawCircle(color, radius = w * 0.38f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                line(0.36f, 0.36f, 0.64f, 0.64f)
                line(0.64f, 0.36f, 0.36f, 0.64f)
            }
            KelotraDialogType.INFO -> {
                drawCircle(color, radius = w * 0.38f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawCircle(color, radius = w * 0.025f, center = Offset(w * 0.5f, h * 0.34f))
                line(0.5f, 0.46f, 0.5f, 0.66f)
            }
            KelotraDialogType.CONFIRMATION -> {
                drawCircle(color, radius = w * 0.38f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                drawArc(
                    color = color,
                    startAngle = 210f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(w * 0.35f, h * 0.28f),
                    size = Size(w * 0.3f, h * 0.28f),
                    style = stroke,
                )
                line(0.5f, 0.56f, 0.5f, 0.6f)
                drawCircle(color, radius = w * 0.025f, center = Offset(w * 0.5f, h * 0.7f))
            }
        }
    }
}
