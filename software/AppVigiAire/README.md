# VigiAire — app de usuario

Aplicación Android independiente en Kotlin y Jetpack Compose. Versión 1.1 (código 2), paquete `com.tecsup.vigiaire`.

## Funciones actuales

- Bienvenida e ingreso local de demostración: `demo@vigiaire.com` / `123456`.
- Inicio, detalle ADC, recomendaciones demostrativas, tendencias de sesión y sección Equipo.
- Activación y detención de la extracción simulada mediante MQTT.
- Información/ayuda, notificaciones y perfil.
- Servicio en primer plano para recepción, sujeto a las restricciones de Android.
- Reintento progresivo tras fallo de conexión inicial (2, 4, 8, 16 y hasta 30 segundos) y reconexión automática del cliente MQTT.

La autenticación no es un servicio remoto de cuentas. Los resúmenes y tendencias corresponden a sesiones de prueba con valores sintéticos; no son un historial ambiental validado.

## Instalación

Abre esta carpeta como proyecto en Android Studio, sincroniza Gradle, selecciona el dispositivo y ejecuta `app`. AppLCD se instala desde su propio proyecto y puede coexistir con esta aplicación.

Desde PowerShell en esta carpeta, `./gradlew.bat assembleDebug` genera `app/build/outputs/apk/debug/app-debug.apk`. Es una salida de compilación local, no un APK publicado en el repositorio.

## Comunicación y control

Broker: `tcp://broker.emqx.io:1883`. Recibe `vigiaire/c24d/grupo4/9f3c7d8b/telemetry` y envía órdenes a `vigiaire/c24d/grupo4/9f3c7d8b/command`. Para recibir lecturas necesita Internet, sin configurar la IP del puente de la laptop.

El control de extracción cambia visualmente al pulsar y se reconcilia con la siguiente telemetría. Confirmar el envío al broker no confirma por sí solo la ejecución del motor: verifica el campo `extractorEnabled`, AppLCD y Wokwi.

[Arquitectura y contrato MQTT](../../documentos/ARQUITECTURA_Y_FLUJO.md) · [Guía de ejecución](../../documentos/GUIA_DE_EJECUCION.md) · [Estado de validación](../../documentos/VALIDACION_Y_ENTREGA.md).
