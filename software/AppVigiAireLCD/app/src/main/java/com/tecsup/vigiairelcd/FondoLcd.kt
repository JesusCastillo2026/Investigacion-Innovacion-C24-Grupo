package com.tecsup.vigiairelcd

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.isActive

@Composable
internal fun FondoLcd(enVivo: Boolean, modifier: Modifier = Modifier) {
    val fase = remember { Animatable(0f) }
    LaunchedEffect(enVivo) {
        if (enVivo) {
            while (isActive && coroutineContext[MotionDurationScale]?.scaleFactor != 0f) {
                val duracion = ((1f - fase.value) * 24_000).toInt().coerceAtLeast(1)
                fase.animateTo(1f, tween(duracion, easing = LinearEasing))
                fase.snapTo(0f)
            }
        }
    }

    Spacer(modifier.fillMaxSize().drawWithCache {
        val fondo = Brush.verticalGradient(
            listOf(Color(0xFF071C1E), Color(0xFF092820), Color(0xFF041510))
        )
        // La misma silueta cambia de escala y orientación en cada corriente.
        val gota = Path().apply {
            moveTo(-0.96f, -0.12f)
            cubicTo(-1.03f, -0.65f, -0.47f, -1.08f, 0.05f, -0.87f)
            cubicTo(0.43f, -0.73f, 0.28f, -0.40f, 0.74f, -0.17f)
            cubicTo(1.25f, 0.19f, 0.78f, 0.91f, 0.15f, 0.89f)
            cubicTo(-0.40f, 0.91f, -0.84f, 0.54f, -0.96f, -0.12f)
            close()
        }
        val verde = Brush.radialGradient(
            0f to Color(0xC03B9864), 0.64f to Color(0x8040A274),
            0.88f to Color(0x344FC684), 1f to Color.Transparent,
            center = Offset.Zero, radius = 1.12f
        )
        val jade = Brush.radialGradient(
            0f to Color(0xAE287E73), 0.64f to Color(0x803CA18D),
            0.88f to Color(0x3439B48C), 1f to Color.Transparent,
            center = Offset.Zero, radius = 1.12f
        )
        val paso = 22.dp.toPx()
        val area = size
        val puntos = buildList {
            var y = paso / 2
            while (y < area.height) {
                var x = paso / 2
                while (x < area.width) {
                    add(Offset(x, y))
                    x += paso
                }
                y += paso
            }
        }
        val anchoPunto = 1.dp.toPx()
        onDrawBehind {
            drawRect(fondo)
            val angulo = fase.value * 2 * PI
            val seno = sin(angulo).toFloat()
            val coseno = cos(angulo).toFloat()
            val ancho = size.width
            val alto = size.height
            val radio = size.minDimension
            withTransform({
                translate(ancho * (0.06f + 0.22f * seno), alto * (0.28f - 0.19f * coseno))
                rotate(-22f + 25f * seno, Offset.Zero)
                scale(radio * 0.63f, radio * (0.84f + 0.12f * coseno), Offset.Zero)
            }) { drawPath(gota, verde) }
            withTransform({
                translate(ancho * (0.93f - 0.16f * seno), alto * (0.52f + 0.21f * coseno))
                rotate(16f - 30f * coseno, Offset.Zero)
                scale(radio * 0.60f, radio * (0.88f - 0.14f * seno), Offset.Zero)
            }) { drawPath(gota, jade) }
            drawPoints(puntos, PointMode.Points, Color(0x207BCEB1), anchoPunto, StrokeCap.Round)
        }
    })
}
