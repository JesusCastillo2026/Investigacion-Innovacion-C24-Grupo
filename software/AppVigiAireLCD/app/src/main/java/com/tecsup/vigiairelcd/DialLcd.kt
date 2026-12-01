package com.tecsup.vigiairelcd

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

private val MentaDial = Color(0xFF66F0A0)
private val AmbarDial = Color(0xFFFFCA64)
private val CoralDial = Color(0xFFFF7469)
private val TintaDial = Color(0xFF071D1B)
private val RotuloDial = Color(0xFFB2D5CA)
private const val MaxAdc = 4095
private const val FinVerde = 2100f / MaxAdc
private const val InicioRojo = 3100f / MaxAdc
private const val Mezcla = 0.035f
private const val InicioArco = 135f
private const val Barrido = 270f

private fun colorPuntero(fraccion: Float): Color = when {
    fraccion < FinVerde + Mezcla ->
        lerp(MentaDial, AmbarDial, ((fraccion - FinVerde + Mezcla) / (2 * Mezcla)).coerceIn(0f, 1f))
    else ->
        lerp(AmbarDial, CoralDial, ((fraccion - InicioRojo + Mezcla) / (2 * Mezcla)).coerceIn(0f, 1f))
}

@Composable
internal fun DialLcd(adc: Int?, estado: String?, modifier: Modifier = Modifier, guia: String = "Pulsa INICIAR") {
    val valor = adc?.coerceIn(0, MaxAdc)
    val progreso by animateFloatAsState(
        targetValue = (valor ?: 0) / MaxAdc.toFloat(),
        animationSpec = tween(550),
        label = "Movimiento del indicador ADC"
    )
    val etiqueta = if (valor == null) guia else estado?.takeIf { it.isNotBlank() } ?: "EN LÍNEA"
    val tono = when {
        valor == null -> RotuloDial
        valor <= 2100 -> MentaDial
        valor < 3100 -> AmbarDial
        else -> CoralDial
    }
    val gradiente = remember {
        // El arco recorre tres cuartos de vuelta. Los dos cambios de color siguen al ESP32.
        Brush.sweepGradient(
            0f to MentaDial,
            (FinVerde - Mezcla) * 0.75f to MentaDial,
            (FinVerde + Mezcla) * 0.75f to AmbarDial,
            (InicioRojo - Mezcla) * 0.75f to AmbarDial,
            (InicioRojo + Mezcla) * 0.75f to CoralDial,
            0.75f to CoralDial,
            1f to MentaDial
        )
    }
    BoxWithConstraints(
        modifier.clearAndSetSemantics {
            contentDescription = if (valor == null) guia else "Sensor MQ-2, $valor ADC, $etiqueta"
        },
        contentAlignment = Alignment.Center
    ) {
        val diametro = minOf(maxWidth, maxHeight)
        val cifra = (diametro.value * 0.205f).coerceAtMost(112f).sp
        val rotulo = (diametro.value * 0.045f).coerceIn(8f, 18f).sp
        Canvas(Modifier.fillMaxSize()) {
            val d = size.minDimension
            val radio = d * 0.428f
            val grueso = d * 0.032f
            drawCircle(TintaDial, d * 0.491f)
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF153A31), TintaDial), center, d * 0.47f),
                radius = d * 0.48f
            )
            drawCircle(RotuloDial.copy(alpha = 0.28f), d * 0.49f, style = Stroke(d * 0.0025f))
            drawCircle(MentaDial.copy(alpha = 0.10f), d * 0.375f, style = Stroke(d * 0.002f))
            val esquina = center - Offset(radio, radio)
            val caja = Size(2 * radio, 2 * radio)
            val trazo = Stroke(grueso, cap = StrokeCap.Butt)
            rotate(InicioArco) {
                drawArc(gradiente, 0f, Barrido, false, esquina, caja, alpha = 0.46f, style = trazo)
                if (valor != null) {
                    drawArc(gradiente, 0f, Barrido * progreso, false, esquina, caja, style = trazo)
                }
            }
            fun direccion(fraccion: Float): Offset {
                val radianes = Math.toRadians((InicioArco + Barrido * fraccion).toDouble())
                return Offset(cos(radianes).toFloat(), sin(radianes).toFloat())
            }
            for (i in 0..48) {
                val mayor = i % 6 == 0
                val eje = direccion(i / 48f)
                drawLine(
                    color = RotuloDial.copy(alpha = if (mayor) 0.84f else 0.40f),
                    start = center + eje * (d * 0.452f),
                    end = center + eje * (d * if (mayor) 0.476f else 0.462f),
                    strokeWidth = d * if (mayor) 0.004f else 0.0024f
                )
            }
            if (valor != null) {
                val punta = center + direccion(progreso) * radio
                val luz = colorPuntero(progreso)
                drawCircle(luz.copy(alpha = 0.25f), d * 0.031f, punta)
                drawCircle(TintaDial, d * 0.018f, punta)
                drawCircle(Color.White, d * 0.011f, punta)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (valor == null) "MONITOR AMBIENTAL" else "LECTURA ADC", color = RotuloDial, fontSize = rotulo, lineHeight = rotulo * 1.15f,
                letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(valor?.toString() ?: "VigiAire", color = Color.White, fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold, fontSize = if (valor == null) cifra * 0.46f else cifra, lineHeight = if (valor == null) cifra * 0.65f else cifra * 1.04f, maxLines = 1)
            Box(
                Modifier.background(tono.copy(alpha = 0.1f), CircleShape)
                    .border(1.dp, tono.copy(alpha = 0.40f), CircleShape)
                    .padding(horizontal = diametro * 0.04f, vertical = diametro * 0.009f)
            ) {
                Text(etiqueta, color = tono, fontSize = rotulo, lineHeight = rotulo * 1.15f,
                    fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        if (diametro >= 170.dp) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = diametro * 0.138f)
                    .fillMaxWidth(0.58f),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (extremo in listOf("0", "4095")) {
                    Text(extremo, color = RotuloDial, fontFamily = FontFamily.Monospace,
                        fontSize = rotulo * 0.86f, lineHeight = rotulo, maxLines = 1)
                }
            }
        }
    }
}
