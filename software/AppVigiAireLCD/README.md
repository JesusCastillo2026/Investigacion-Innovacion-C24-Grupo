# VigiAire LCD — pantalla del producto

Proyecto Android independiente de la app de usuario. Versión 1.2 (código 3), paquete `com.tecsup.vigiairelcd`. El teléfono alojado en la maqueta representa la pantalla del producto.

## Interfaz actual

- Medidor circular grande, valor ADC de 0 a 4095 y escala verde, amarilla y roja.
- Título Calidad del aire y estados demostrativos VENTILE, ESPERE y ALERTA.
- Botón INICIAR entre el medidor y las tarjetas Lectura del sensor, Extracción de aire y Dispositivo.
- Fondo verde animado asociado a la actividad de recepción.
- Estado del extractor recibido del circuito y hora de última señal.
- Una lectura se considera en vivo con conexión y antigüedad inferior a 10 segundos.

La pantalla no incorpora temperatura, humedad ni PM2.5. Recibe valores ADC sintéticos generados en el firmware; no mide la calidad real del aire ni controla una extracción física.

## Dos conexiones distintas

**Inicio del circuito:** INICIAR solicita al puente HTTP de la laptop que abra Brave y cargue el firmware local en Wokwi. El navegador se abre en la laptop, no en el teléfono. En la configuración escribe solo la IP de la laptop, sin protocolo ni puerto: **18765** es fijo y la dirección se guarda entre aperturas.

**Recepción de datos:** se suscribe directamente a `tcp://broker.emqx.io:1883`, tema `vigiaire/c24d/grupo4/9f3c7d8b/telemetry`. No depende de que VigiAire retransmita datos. Usa un servicio en primer plano y reconexión automática MQTT; el fallo del primer intento requiere una comprobación independiente.

El celular físico puede usar la red local sin USB. Necesita alcanzar la laptop y disponer de Internet; concede el permiso Android de red local cuando corresponda. Cambiar de Wi-Fi o usar hotspot requiere reiniciar el puente y revisar la IP guardada. Este puente no necesita un token Wokwi CLI.

## Ejecutar en Android Studio

Abre esta carpeta, sincroniza Gradle y ejecuta `app` en el dispositivo. `./gradlew.bat assembleDebug` genera `app/build/outputs/apk/debug/app-debug.apk`, una salida local. El emulador puede usar `adb reverse tcp:18765 tcp:18765`; comprueba el teléfono físico sin depender de ese reenvío.

[Preparación y solución de problemas](../../documentos/GUIA_DE_EJECUCION.md) · [Flujo y mensajes](../../documentos/ARQUITECTURA_Y_FLUJO.md) · [Validación](../../documentos/VALIDACION_Y_ENTREGA.md).
