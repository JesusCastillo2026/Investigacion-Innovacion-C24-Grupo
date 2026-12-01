# Guía de ejecución y demostración

## Requisitos

Laptop Windows con Brave, Node.js/npm, PlatformIO para compilar el firmware y Android Studio para instalar las apps. Teléfono Android con Internet. Para el arranque remoto, celular y laptop deben poder comunicarse por red local y acceder a Internet.

El puente espera Brave en `%ProgramFiles%/BraveSoftware/Brave-Browser/Application/brave.exe`. Si está instalado en otra ubicación hay que ajustar `executablePath` en `visual/puente.cjs`. Usa un perfil independiente en `%LOCALAPPDATA%/Wokwi/Brave-VigiAire`.

## Preparar la laptop

Abre PowerShell en `hardware/Circuito_Simulado_Wokwi` dentro de tu clon:

```powershell
pio run -e esp32dev
.\IniciarPuenteWokwi.ps1
```

Si `pio` no se reconoce, habilita PlatformIO en ese entorno. `src/main.cpp` incluye `sketch.ino`; el resultado debe existir en `.pio/build/esp32dev/firmware.bin`. El puente carga ese binario y evita depender de la compilación web de Wokwi. Si cambias el firmware, compílalo de nuevo antes de la siguiente demostración.

El lanzador prepara las dependencias de `visual` con `npm ci --ignore-scripts`, configura el reenvío ADB cuando hay un dispositivo conectado y arranca el puente en segundo plano. Puede solicitar autorización de Windows para la regla de firewall del puerto TCP 18765, limitada a la subred local y al programa Node. `PermitirPuenteWokwi.ps1` sirve para preparar esa regla si no quedó habilitada.

El mensaje final muestra una dirección como `http://192.168.1.48:18765`. Es solo un ejemplo; utiliza la IP que aparezca en tu red actual. Si hay varias interfaces (VPN, adaptadores virtuales), elige la IP del Wi-Fi que comparte red con el teléfono.

No ejecutes `cd IniciarPuenteWokwi.ps1`: `cd` entra a carpetas. Ejecuta el archivo desde su carpeta, o invócalo por ruta completa con `& "RUTA_COMPLETA\IniciarPuenteWokwi.ps1"`.

## Instalar las dos aplicaciones

1. Abre `software/AppVigiAire` como proyecto independiente en Android Studio. Sincroniza Gradle, selecciona el dispositivo y ejecuta `app`.
2. Abre `software/AppVigiAireLCD` como otro proyecto y repite el proceso. Son paquetes distintos y pueden coexistir.
3. La versión declarada de VigiAire es 1.1 (código 2), y la de AppLCD 1.2 (código 3).

Desde cada carpeta Android, `./gradlew.bat assembleDebug` genera `app/build/outputs/apk/debug/app-debug.apk`. Estas salidas se generan localmente; no son enlaces a APK publicados. Si compartes el APK, verifica que sea el de la app y versión correctas.

En un celular físico, concede a AppLCD acceso a la red local cuando Android lo solicite. Las apps usan servicios en primer plano para recepción; revisa las restricciones de batería si Android las detiene.

## Iniciar desde el celular sin USB

1. Prepara el puente en la laptop y mantén Internet disponible.
2. Abre AppLCD y pulsa INICIAR. En su configuración escribe **solo la IP de la laptop**, sin `http://`, sin puerto y sin espacios. El puerto **18765** ya está incorporado.
3. Guarda la dirección. Se conserva entre aperturas mientras no borres los datos de la app.
4. Pulsa INICIAR con el puente disponible. Brave se abre en la laptop y carga la simulación. Espera la recepción de una muestra reciente en el medidor.
5. Abre VigiAire: bienvenida, ingreso con `demo@vigiaire.com` / `123456` y sección Equipo para conectar y controlar la extracción. Es un acceso local de demostración, no un sistema de registro remoto.
6. Compara el ADC y el estado de ambas apps con la LCD virtual; puede existir un pequeño desfase de entrega o dibujo. Activa y detén el extractor y comprueba el motor virtual y la telemetría.

La recepción MQTT de ambas apps usa Internet directamente. El puente HTTP solo permite iniciar/controlar el navegador de la laptop. USB se utiliza para instalar o depurar; no es un requisito del flujo por red local. Para el emulador se dispone de `adb reverse tcp:18765 tcp:18765` y loopback; ese mecanismo no demuestra funcionamiento inalámbrico del celular físico.

## Compartir datos desde el celular

1. Activa el hotspot del celular y conecta la laptop a él.
2. Reinicia el puente tras el cambio de red para que detecte la nueva IP. Si el proceso anterior sigue activo, ciérralo antes de volver a lanzarlo; el lanzador no sustituye automáticamente un proceso que aún responde en otra dirección.
3. Actualiza en AppLCD la IP de la laptop mostrada en la terminal. No uses la IP de depuración inalámbrica del teléfono ni su puerto ADB.
4. Comprueba `/status` desde el navegador del teléfono usando la URL completa mostrada por el puente. Esta comprobación debe devolver JSON.
5. Prueba INICIAR, lecturas y motor **sin USB** antes de la exposición.

El hotspot necesita permitir la comunicación del teléfono con el cliente conectado y el acceso MQTT a Internet. No se garantiza para todos los teléfonos, operadores o redes institucionales; este escenario sigue necesitando una prueba en la red elegida. No hace falta un token Wokwi CLI para el puente visual actual.

## Segundo plano y exposición

El puente abre Brave con opciones que reducen la suspensión de pestañas/ventanas en segundo plano. Usa esa instancia para la demostración. No cierres Brave ni suspendas la laptop; cambiar a otra ventana no debe usarse como prueba de continuidad sin comprobar la hora y las lecturas en ambas apps. La red, Android y el navegador aún pueden interrumpir la ejecución.

## Resolver problemas

| Síntoma | Comprobación y acción |
| --- | --- |
| No se encuentra el script | Abre PowerShell en la carpeta del circuito o usa su ruta absoluta |
| Falta firmware | Compila con PlatformIO y revisa `.pio/build/esp32dev/firmware.bin` |
| No abre Brave | Revisa la instalación esperada, dependencias y mensaje de `/status` |
| El puente no responde desde el celular | Revisa IP actual, misma red/hotspot, permiso Android de red local, firewall y aislamiento de clientes |
| No permite escribir el puerto | Es correcto: escribe solo la IP; se usa 18765 automáticamente |
| Wokwi está iniciando durante mucho tiempo | Revisa Internet, carga del binario y el mensaje del puente; espera el resultado antes de repetir |
| Wokwi abierto pero sin lecturas | Abrir la página no equivale a ejecutar. Comprueba que esté simulando, Wi-Fi virtual y MQTT en el monitor serial |
| VigiAire indica error de servidor | Comprueba Internet y salida TCP 1883 a `broker.emqx.io`; la app tiene reintentos de conexión inicial |
| AppLCD falla en su primer intento MQTT | Comprueba Internet y vuelve a abrir la app tras restablecerlo; no confundir reconexión de una sesión previa con reintento inicial |
| Se pierde señal al cambiar de ventana | Usa Brave iniciado por el puente y revisa suspensión, batería y antigüedad de la última muestra |
| El motor no gira | Debe ejecutarse el circuito y estar conectado MQTT; envía la orden desde VigiAire y confirma `extractorEnabled` |
| Cambiar MQ-2 no cambia ADC | Es el modo actual: valores sintéticos generados por firmware |
| Hay saltos o lecturas incoherentes | Mantén una sola simulación publicando en el tema; varias instancias pueden interferir |

[Arquitectura](ARQUITECTURA_Y_FLUJO.md) · [Validación y entrega](VALIDACION_Y_ENTREGA.md)
