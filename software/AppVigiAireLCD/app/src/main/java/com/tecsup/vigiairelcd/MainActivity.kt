package com.tecsup.vigiairelcd

import android.os.Bundle
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.pm.PackageManager
import android.os.Build
import android.view.View
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.eclipse.paho.client.mqttv3.*
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.net.HttpURLConnection
import java.net.URL
import java.util.Date
import java.util.Locale
import java.util.UUID

private val Fondo = Color(0xFF041612)
private val Panel = Color(0xFF0A2823)
private val Texto = Color(0xFFF2FFF8)
private val Muted = Color(0xFFACCDC1)
private val Celeste = Color(0xFF85E6E4)
private val Verde = Color(0xFF85F3AE)

private val Aspas by lazy {
    ImageVector.Builder("Extractor", 24.dp, 2.dp, 24f, 24f).apply {
        for (angulo in listOf(0f, 120f, 240f)) {
            group(rotate = angulo, pivotX = 12f, pivotY = 12f) {
                path(fill = SolidColor(Color.White)) {
                    moveTo(10.1f, 10.1f)
                    curveTo(7.3f, 7.9f, 8.2f, 3.1f, 11.5f, 2.5f)
                    curveTo(15f, 1.9f, 17f, 3.8f, 16.6f, 5.6f)
                    curveTo(16.2f, 7.7f, 13.4f, 7.2f, 12.6f, 9.4f)
                    curveTo(11.6f, 9.2f, 10.8f, 9.5f, 10.1f, 10.1f)
                    close()
                }
            }
        }
        path(fill = SolidColor(Color.White)) {
            moveTo(14f, 12f)
            arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
            arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
            close()
        }
    }.build()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setProductDisplayMode()
        LcdConnectionService.start(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Celeste, background = Fondo, surface = Panel, onSurface = Texto)) {
                PantallaLcd()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) setProductDisplayMode()
    }

    @Suppress("DEPRECATION")
    private fun setProductDisplayMode() {
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
    }
}

@Composable
private fun PantallaLcd() {
    val context = LocalContext.current
    val link by LcdMqtt.link.collectAsState()
    val ultimaLectura by LcdMqtt.lectura.collectAsState()
    var estadoCircuito by remember { mutableStateOf(EstadoCircuito()) }
    var enviandoOrden by remember { mutableStateOf(false) }
    var avisoInicio by remember { mutableStateOf<String?>(null) }
    var mostrarConfiguracionPuente by remember { mutableStateOf(false) }
    var hostPuente by remember { mutableStateOf(PuenteWokwi.hostGuardado(context)) }
    var errorHostPuente by remember { mutableStateOf<String?>(null) }
    val alcance = rememberCoroutineScope()
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var accesoRedLocal by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 37 ||
                ContextCompat.checkSelfPermission(context, "android.permission.ACCESS_LOCAL_NETWORK") == PackageManager.PERMISSION_GRANTED
        )
    }
    var accionTrasPermiso by remember { mutableStateOf<(() -> Unit)?>(null) }
    val solicitudRedLocal = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        accesoRedLocal = concedido
        if (concedido) accionTrasPermiso?.invoke()
        else avisoInicio = "Permite el acceso a la red local para conectar con la laptop."
        accionTrasPermiso = null
    }
    val conAccesoRedLocal: (() -> Unit) -> Unit = { accion ->
        if (Build.VERSION.SDK_INT >= 37 && !accesoRedLocal) {
            accionTrasPermiso = accion
            solicitudRedLocal.launch("android.permission.ACCESS_LOCAL_NETWORK")
        } else accion()
    }

    suspend fun iniciarSimulacionDesdePuente() {
        avisoInicio = null
        enviandoOrden = true
        val respuesta = runCatching { PuenteWokwi.cambiarEstado(context, iniciar = true) }.getOrNull()
        estadoCircuito = respuesta ?: estadoCircuito.copy(
            mensaje = "No se pudo contactar el puente de la laptop"
        )
        if (respuesta == null) avisoInicio = "No se pudo iniciar. Revisa la IP, la red Wi-Fi y el puente de la laptop."
        enviandoOrden = false
    }

    val iniciarCircuito: () -> Unit = {
        conAccesoRedLocal {
            alcance.launch {
                if (PuenteWokwi.hostGuardado(context).isBlank()) {
                    errorHostPuente = null
                    mostrarConfiguracionPuente = true
                } else {
                    avisoInicio = "Verificando la conexión con la laptop…"
                    val conexion = runCatching { PuenteWokwi.consultarEstado(context) }.getOrNull()
                    estadoCircuito = conexion ?: EstadoCircuito(mensaje = "No responde el puente de la laptop")
                    if (conexion?.disponible == true) {
                        iniciarSimulacionDesdePuente()
                    } else {
                        errorHostPuente = "No se encontró el puente en la IP guardada. Comprueba que laptop y celular estén en la misma Wi-Fi y vuelve a iniciar el puente."
                        mostrarConfiguracionPuente = true
                    }
                }
            }
        }
    }

    LaunchedEffect(accesoRedLocal) {
        while (isActive) {
            ahora = System.currentTimeMillis()
            if (!accesoRedLocal) {
                estadoCircuito = EstadoCircuito(mensaje = "Permite acceso a la red local")
            } else if (!enviandoOrden) {
                val respuesta = runCatching { PuenteWokwi.consultarEstado(context) }.getOrNull()
                estadoCircuito = respuesta ?: EstadoCircuito(mensaje = "Puente Wi-Fi de la laptop desconectado")
            }
            delay(1_000)
        }
    }

    val enVivo = link == EstadoLink.OK &&
        ultimaLectura != null &&
        ahora - ultimaLectura!!.hora < 10_000L
    val lectura = ultimaLectura.takeIf { enVivo }
    if (mostrarConfiguracionPuente) {
        AlertDialog(
            onDismissRequest = { mostrarConfiguracionPuente = false },
            title = { Text("Conectar con la laptop") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Conecta el celular y la laptop a la misma red Wi-Fi. No necesitas cable USB. Inicia el puente Wokwi en la laptop y escribe aquí la dirección IP que aparece en su terminal.")
                    OutlinedTextField(
                        value = hostPuente,
                        onValueChange = { hostPuente = it.filter { character -> character.isDigit() || character == '.' }.take(15) },
                        label = { Text("IP de la laptop") },
                        placeholder = { Text("Ejemplo: 192.168.1.48") },
                        singleLine = true,
                        isError = errorHostPuente != null,
                        supportingText = { errorHostPuente?.let { mensaje -> Text(mensaje) } }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (PuenteWokwi.guardarHost(context, hostPuente)) {
                        hostPuente = PuenteWokwi.hostGuardado(context)
                        errorHostPuente = null
                        mostrarConfiguracionPuente = false
                        avisoInicio = "Conectando con el puente Wi-Fi de la laptop…"
                        alcance.launch {
                            val conexion = runCatching { PuenteWokwi.consultarEstado(context) }.getOrNull()
                            estadoCircuito = conexion ?: EstadoCircuito(mensaje = "No responde la IP configurada")
                            if (conexion?.disponible == true) {
                                iniciarSimulacionDesdePuente()
                            } else {
                                avisoInicio = "No se detecta el puente. Revisa la misma red Wi-Fi y vuelve a iniciar el puente en la laptop."
                            }
                        }
                    } else {
                        errorHostPuente = "Escribe una dirección IPv4 privada válida, por ejemplo 192.168.1.48."
                    }
                }) { Text("GUARDAR") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarConfiguracionPuente = false }) { Text("CANCELAR") }
            }
        )
    }
    Box(Modifier.fillMaxSize().background(Fondo)) {
        FondoLcd(enVivo)
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val horizontal = maxWidth > maxHeight
            val margen = (maxWidth * 0.04f).coerceIn(10.dp, 24.dp)
            val separacion = (maxHeight * 0.01f).coerceIn(5.dp, 12.dp)
            val altoTarjeta = (maxHeight * (if (horizontal) 0.18f else 0.092f)).coerceIn(52.dp, 112.dp)
            val fuenteGrande = LocalDensity.current.fontScale > 1.45f
            val altoDialAccesible = maxWidth + 68.dp
            val panelMedidor: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Calidad del aire", color = Texto,
                        fontSize = if (horizontal) 23.sp else 30.sp,
                        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.7).sp
                    )
                    BoxWithConstraints(
                        Modifier.fillMaxWidth().weight(1f).padding(vertical = separacion),
                        contentAlignment = Alignment.Center
                    ) {
                        DialLcd(lectura?.adc, lectura?.estado, Modifier.size(minOf(maxWidth, maxHeight)), guia = when {
                            estadoCircuito.activo || enviandoOrden -> "Esperando lectura"
                            !estadoCircuito.disponible -> "Conecta el puente"
                            else -> "Pulsa INICIAR"
                        })
                    }
                }
            }
            Column(
                Modifier.fillMaxSize()
                    .padding(horizontal = margen, vertical = separacion),
                verticalArrangement = Arrangement.spacedBy(separacion)
            ) {
                EncabezadoLcd()
                if (horizontal) {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(margen)) {
                        panelMedidor(Modifier.weight(1f).fillMaxHeight())
                        Column(
                            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(separacion, Alignment.CenterVertically)
                        ) {
                            BotonCircuitoWokwi(estadoCircuito, enviandoOrden, enVivo, avisoInicio, iniciarCircuito)
                            TarjetasLcd(lectura, link, altoTarjeta)
                        }
                    }
                } else {
                    // Con letra ampliada, conserva el tamaño del dial y permite leer las tarjetas completas.
                    val contenido = if (fuenteGrande) Modifier.verticalScroll(rememberScrollState()) else Modifier
                    Column(
                        Modifier.fillMaxSize().then(contenido),
                        verticalArrangement = Arrangement.spacedBy(separacion)
                    ) {
                        panelMedidor(
                            Modifier.fillMaxWidth().then(
                                if (fuenteGrande) Modifier.height(altoDialAccesible) else Modifier.weight(1f)
                            )
                        )
                        BotonCircuitoWokwi(estadoCircuito, enviandoOrden, enVivo, avisoInicio, iniciarCircuito)
                        TarjetasLcd(lectura, link, altoTarjeta)
                    }
                }
            }
        }
    }
}

private data class EstadoCircuito(
    val activo: Boolean = false,
    val disponible: Boolean = false,
    val iniciando: Boolean = false,
    val mensaje: String = "Configura la conexión Wi-Fi con la laptop"
)

private object PuenteWokwi {
    private const val PUERTO = 18765
    private const val PREFS = "vigiaire_wokwi_bridge"
    private const val PREF_HOST = "host"

    fun hostGuardado(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(PREF_HOST, "") ?: ""

    fun guardarHost(context: Context, hostSinValidar: String): Boolean {
        val host = hostSinValidar.trim()
        if (!esIpv4Privada(host)) return false
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(PREF_HOST, host).apply()
        return true
    }

    private fun hostActivo(context: Context): String {
        val guardado = hostGuardado(context)
        if (guardado.isNotBlank()) return guardado
        // Android Studio's emulator reaches the host through ADB reverse.
        val esEmulador = Build.FINGERPRINT.startsWith("generic", ignoreCase = true) ||
            Build.MODEL.contains("emulator", ignoreCase = true) ||
            Build.HARDWARE.contains("ranchu", ignoreCase = true)
        return if (esEmulador) "127.0.0.1" else ""
    }

    private fun esIpv4Privada(host: String): Boolean {
        val octetos = host.split('.')
        if (octetos.size != 4 || octetos.any { it.isEmpty() || it.length > 3 || (it.length > 1 && it.startsWith('0')) }) return false
        val valores = octetos.map { it.toIntOrNull() ?: return false }
        if (valores.any { it !in 0..255 }) return false
        return valores[0] == 10 ||
            (valores[0] == 172 && valores[1] in 16..31) ||
            (valores[0] == 192 && valores[1] == 168) ||
            valores[0] == 127
    }

    private fun url(context: Context, path: String): String =
        "http://${hostActivo(context)}:$PUERTO/$path"

    suspend fun consultarEstado(context: Context): EstadoCircuito {
        if (hostActivo(context).isBlank()) return EstadoCircuito(mensaje = "Pulsa INICIAR para configurar la IP de la laptop")
        return consultar(context, "status")
    }

    suspend fun cambiarEstado(context: Context, iniciar: Boolean): EstadoCircuito =
        consultar(context, if (iniciar) "start" else "stop", post = true)

    private suspend fun consultar(context: Context, path: String, post: Boolean = false): EstadoCircuito = withContext(Dispatchers.IO) {
        val connection = (URL(url(context, path)).openConnection() as HttpURLConnection).apply {
            requestMethod = if (post) "POST" else "GET"
            connectTimeout = 1_500
            readTimeout = 2_500
            if (post) doOutput = true
        }
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val json = org.json.JSONObject(stream.bufferedReader().use { it.readText() })
            EstadoCircuito(
                activo = json.optBoolean("running"),
                disponible = true,
                iniciando = json.optBoolean("starting"),
                mensaje = json.optString("message", "")
            )
        } finally {
            connection.disconnect()
        }
    }
}

@Composable
private fun BotonCircuitoWokwi(
    estado: EstadoCircuito,
    enviando: Boolean,
    enVivo: Boolean,
    avisoInicio: String?,
    onClick: () -> Unit
) {
    val forma = RoundedCornerShape(18.dp)
    val pulso = rememberInfiniteTransition(label = "Resalte de inicio").animateFloat(
        initialValue = 0.58f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1250, easing = LinearEasing), RepeatMode.Reverse),
        label = "Pulso del botón"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().height(62.dp)
                .shadow(12.dp, forma, ambientColor = Verde.copy(alpha = pulso.value * 0.32f))
                .clip(forma)
                .background(Brush.horizontalGradient(listOf(Color(0xFF168B68), Color(0xFF087D83), Color(0xFF073D4A))))
                .border(1.5.dp, Brush.horizontalGradient(
                    listOf(Verde.copy(alpha = pulso.value), Celeste.copy(alpha = pulso.value * 0.88f))
                ), forma)
                .clickable(enabled = !enVivo && !enviando && !estado.iniciando && !estado.activo, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.align(Alignment.CenterStart).size(38.dp)
                        .background(Color.White.copy(alpha = 0.13f), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (enVivo) Icons.Outlined.Sensors else Icons.Outlined.PlayArrow, contentDescription = null, tint = Verde, modifier = Modifier.size(27.dp))
                }
                Text(
                    when {
                        enVivo -> "LECTURAS EN VIVO"
                        enviando || estado.iniciando -> "ABRIENDO WOKWI…"
                        estado.activo -> "WOKWI EN EJECUCIÓN"
                        else -> "INICIAR"
                    }, Modifier.align(Alignment.Center), color = Texto,
                    fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp
                )
            }
        }
        val ayuda = avisoInicio ?: when {
            !estado.disponible -> "Pulsa INICIAR para conectar la laptop por Wi-Fi"
            estado.iniciando -> "Abriendo la simulación en la laptop…"
            estado.activo -> "La simulación de Wokwi está activa en la laptop"
            estado.mensaje.contains("no se pudo", ignoreCase = true) ||
                estado.mensaje.contains("error", ignoreCase = true) -> estado.mensaje
            else -> null
        }
        if (ayuda != null && !enVivo) {
            Text(
                ayuda,
                Modifier.fillMaxWidth().padding(top = 5.dp),
                color = if (!estado.disponible || avisoInicio != null) Celeste else Muted,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun EncabezadoLcd() {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Air, null, Modifier.size(31.dp), tint = Verde)
        Spacer(Modifier.width(7.dp))
        Text("VigiAire", color = Texto, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(14.dp))
        HorizontalDivider(Modifier.weight(1f), color = Verde.copy(alpha = 0.32f))
        Spacer(Modifier.width(14.dp))
        Text("SIMULACIÓN", color = Muted, fontSize = 11.sp,
            fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, letterSpacing = 1.sp)
    }
}

@Composable
private fun TarjetasLcd(lectura: Lectura?, link: EstadoLink, alto: Dp) {
    val formatoHora = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val detalleEquipo = remember(lectura?.hora) {
        lectura?.let { "Última señal ${formatoHora.format(Date(it.hora))}" } ?: "ESP32 · MQTT"
    }
    TarjetaLcd(
        "Lectura del sensor", lectura?.adc?.let { "$it ADC" } ?: "—",
        "MQ-2  /  0–4095 ADC", Icons.Outlined.Sensors, Celeste, alto
    )
    TarjetaLcd(
        "Extracción de aire",
        when (lectura?.extractorEnabled) { true -> "Activada"; false -> "Desactivada"; null -> "En espera" },
        "Motor paso a paso", Aspas, Verde, alto, girar = lectura?.extractorEnabled == true
    )
    TarjetaLcd(
        "Dispositivo", when {
            lectura != null -> "Conectado"
            link == EstadoLink.CONECTANDO -> "Conectando"
            link == EstadoLink.ERROR || link == EstadoLink.DESCONECTADO -> "Sin conexión"
            else -> "En espera"
        },
        detalleEquipo, Icons.Outlined.Memory, if (lectura != null) Verde else Celeste, alto
    )
}

@Composable
private fun TarjetaLcd(
    titulo: String, valor: String, detalle: String, icono: ImageVector,
    acento: Color, alto: Dp, girar: Boolean = false
) {
    val forma = RoundedCornerShape(17.dp)
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(alto).clip(forma)
            .background(Brush.horizontalGradient(listOf(Color(0xF2193D34), Color(0xF009231E))))
            .border(1.dp, acento.copy(alpha = 0.28f), forma)
            .padding(horizontal = 13.dp, vertical = 8.dp).semantics(mergeDescendants = true) {},
        contentAlignment = Alignment.CenterStart
    ) {
        val apilado = maxWidth < 300.dp * LocalDensity.current.fontScale
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).background(acento.copy(alpha = 0.09f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                val rotacion = if (girar) {
                    rememberInfiniteTransition(label = "Extractor").animateFloat(
                        0f, 360f,
                        infiniteRepeatable(tween(2300, easing = LinearEasing), RepeatMode.Restart),
                        label = "Giro del extractor"
                    )
                } else null
                Icon(icono, null, Modifier.size(24.dp).graphicsLayer { rotationZ = rotacion?.value ?: 0f }, tint = acento)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titulo, color = Texto, fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                Text(detalle, color = Muted, fontSize = 12.sp, lineHeight = 15.sp)
                if (apilado) ValorTarjeta(valor, acento)
            }
            if (!apilado) {
                Spacer(Modifier.width(6.dp))
                ValorTarjeta(valor, acento)
            }
        }
    }
}

@Composable
private fun ValorTarjeta(valor: String, color: Color) {
    Text(valor, color = color, fontSize = 18.sp, lineHeight = 21.sp,
        fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
}

private enum class EstadoLink { DESCONECTADO, CONECTANDO, OK, ERROR }
private data class Lectura(
    val adc: Int,
    val estado: String,
    val extractorEnabled: Boolean,
    val hora: Long
)

private object LcdMqtt {
    private const val BROKER = "tcp://broker.emqx.io:1883"
    private const val TOPIC = "vigiaire/c24d/grupo4/9f3c7d8b/telemetry"
    private val _link = MutableStateFlow(EstadoLink.DESCONECTADO)
    val link = _link.asStateFlow()
    private val _lectura = MutableStateFlow<Lectura?>(null)
    val lectura = _lectura.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    @Volatile private var cliente: MqttAsyncClient? = null

    @Synchronized fun connect() {
        if (_link.value == EstadoLink.CONECTANDO || cliente?.isConnected == true) return
        try {
            _error.value = null
            _link.value = EstadoLink.CONECTANDO
            val mqtt = MqttAsyncClient(BROKER, "VigiAireLCD-${UUID.randomUUID()}", MemoryPersistence())
            cliente = mqtt
            mqtt.setCallback(object : MqttCallbackExtended {
                override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                    _link.value = EstadoLink.OK
                    mqtt.subscribe(TOPIC, 0, null, object : IMqttActionListener {
                        override fun onSuccess(asyncActionToken: IMqttToken?) { _error.value = null }
                        override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) { _error.value = exception?.message ?: "No se pudo recibir la telemetría." }
                    })
                }
                override fun connectionLost(cause: Throwable?) { _link.value = EstadoLink.DESCONECTADO; _error.value = cause?.message ?: "Se perdió la conexión MQTT." }
                override fun messageArrived(topic: String?, message: MqttMessage?) {
                    if (topic != TOPIC || message == null) return
                    runCatching {
                        val json = JSONObject(String(message.payload, Charsets.UTF_8))
                        require(json.optString("device") == "VigiAire-ESP32" && json.optString("sensor") == "MQ-2")
                        val adc = json.getInt("gasAdc")
                        val status = json.getString("status").uppercase()
                        require(adc in 0..4095 && status in setOf("VENTILE", "ESPERE", "ALERTA"))
                        Lectura(
                            adc = adc,
                            estado = status,
                            extractorEnabled = json.optBoolean("extractorEnabled", false),
                            hora = System.currentTimeMillis()
                        )
                    }.onSuccess { _lectura.value = it }.onFailure { _error.value = "Se recibió un mensaje con formato inesperado." }
                }
                override fun deliveryComplete(token: IMqttDeliveryToken?) = Unit
            })
            val options = MqttConnectOptions().apply { isCleanSession = true; isAutomaticReconnect = true; connectionTimeout = 10; keepAliveInterval = 30 }
            mqtt.connect(options, null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) { _link.value = EstadoLink.OK }
                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) { _link.value = EstadoLink.ERROR; _error.value = exception?.message ?: "No se pudo conectar al broker MQTT." }
            })
        } catch (e: Exception) {
            _link.value = EstadoLink.ERROR
            _error.value = e.message ?: "No se pudo iniciar MQTT."
        }
    }

    @Synchronized fun disconnect() {
        val active = cliente
        cliente = null
        _link.value = EstadoLink.DESCONECTADO
        if (active != null) runCatching { if (active.isConnected) active.disconnect(); active.close() }
    }
}

/** Keeps the display's MQTT receiver alive while another app is on screen. */
class LcdConnectionService : Service() {
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Conexión de pantalla VigiAire",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Recepción continua de lecturas del circuito" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopService = PendingIntent.getService(
            this,
            1,
            Intent(this, LcdConnectionService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setContentTitle("Pantalla VigiAire activa")
            .setContentText("Recibiendo lecturas del circuito en segundo plano")
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setContentIntent(openApp)
            .addAction(0, "Desconectar", stopService)
            .build()
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            } else {
                0
            }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            LcdMqtt.disconnect()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        LcdMqtt.connect()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        LcdMqtt.disconnect()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "vigiaire_lcd_connection"
        private const val NOTIFICATION_ID = 7102
        private const val ACTION_STOP = "com.tecsup.vigiairelcd.action.STOP_MQTT"

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, LcdConnectionService::class.java))
        }
    }
}
