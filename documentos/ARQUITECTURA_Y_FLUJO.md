# Arquitectura y flujo de VigiAire

## Partes del prototipo

| Parte | Responsabilidad |
| --- | --- |
| Maqueta | Carcasa del producto; aloja el celular que representa la pantalla |
| AppVigiAire 1.1 | App de usuario: consulta ADC, estados, tendencias y control de extracción |
| AppVigiAireLCD 1.2 | Pantalla del producto: medidor, tres tarjetas de estado y botón INICIAR |
| Puente de la laptop | Recibe solicitudes HTTP locales y controla Brave mediante Playwright |
| Wokwi / ESP32 | Ejecuta el firmware, genera muestras sintéticas, actualiza LCD/LEDs y controla el motor |
| Broker MQTT | Distribuye telemetría y órdenes entre el circuito y las apps |

## Flujo completo

```mermaid
flowchart TD
  LCD[AppLCD en el celular] -->|HTTP local:18765 /start| P[Puente en la laptop]
  P -->|Abre Brave y carga firmware local| W[Wokwi / ESP32 simulado]
  W -->|Telemetría cada segundo| B[broker.emqx.io:1883]
  B -->|Misma muestra| LCD
  B -->|Misma muestra| A[App VigiAire]
  A -->|Orden extractor| B
  B -->|Tema command| W
  W --> L[LCD virtual y LEDs]
  W --> M[A4988 y motor virtual]
```

1. La laptop arranca `hardware/Circuito_Simulado_Wokwi/IniciarPuenteWokwi.ps1` y anuncia sus direcciones privadas.
2. AppLCD guarda la IP de la laptop. El puerto 18765 es fijo y no se escribe en el diálogo.
3. INICIAR envía una solicitud al puente. Este abre un perfil propio de Brave y carga el firmware compilado en Wokwi; el navegador se abre en la laptop.
4. El ESP32 simulado se conecta a Wokwi-GUEST y al broker público MQTT. Aproximadamente cada segundo genera una muestra, determina su estado, actualiza LCD/LEDs y publica un mensaje.
5. Las dos apps se suscriben al mismo tema; ninguna necesita que la otra retransmita datos. El puente inicia el navegador, pero no transporta las lecturas.
6. La app principal envía órdenes de extracción. El ESP32 habilita o deshabilita el A4988 y genera los pasos del motor. La siguiente telemetría incluye el estado del extractor, que AppLCD representa.

## Datos y umbrales

La función `readGas()` genera valores sintéticos de 0 a 4095; el sensor MQ-2 visible solo aporta su entrada analógica a la semilla inicial. Mover el control del sensor no determina la lectura publicada en este modo. Se seleccionan objetivos bajos (78 %), intermedios (19 %) y altos (3 %), con transiciones graduales; esos porcentajes no equivalen al tiempo exacto de cada estado.

| ADC | Estado | LED |
| --- | --- | --- |
| 0–2100 | VENTILE | Verde |
| 2101–3099 | ESPERE | Amarillo |
| 3100–4095 | ALERTA | Rojo |

Son umbrales demostrativos, no límites regulatorios. No se mide PM2.5, PM10, temperatura ni humedad. El giro virtual del motor no demuestra extracción física ni caudal.

## Contrato MQTT

Broker: `tcp://broker.emqx.io:1883`. Sesiones limpias y mensajes sin retención; QoS 0 implica que no se garantiza la entrega de cada mensaje. Ambas apps validan el dispositivo, sensor, rango ADC y estado recibido.

Telemetría: `vigiaire/c24d/grupo4/9f3c7d8b/telemetry`.

```json
{"device":"VigiAire-ESP32","sensor":"MQ-2","simulated":true,"gasAdc":1200,"status":"VENTILE","extractorEnabled":false,"seq":1,"uptimeMs":1000}
```

`seq` numera publicaciones; `uptimeMs` mide el tiempo desde el arranque del circuito, no la hora del día. Las apps registran la hora local de recepción. VigiAire identifica reinicios por descenso de secuencia/tiempo y resume la sesión anterior. El historial de pruebas no es un registro ambiental continuo.

Órdenes: `vigiaire/c24d/grupo4/9f3c7d8b/command`.

```json
{"device":"VigiAire-App","command":"extractor","enabled":true}
```

`enabled:false` solicita detener. El firmware actual interpreta el texto del comando; no implementa un protocolo de confirmación con identificadores. VigiAire cambia el control de forma optimista y lo reconcilia con la siguiente telemetría. Confirmar la publicación al broker no equivale a confirmar movimiento del motor.

## API local del puente

Implementación usada por el lanzador: `hardware/Circuito_Simulado_Wokwi/visual/puente.cjs`. El archivo `wokwi-bridge.cjs` de la raíz no es su punto de entrada.

| Método | Ruta | Resultado |
| --- | --- | --- |
| GET | `/status` | Estado del puente y de la interfaz Wokwi |
| POST | `/start` | Solicita iniciar; responde mientras el arranque puede seguir en curso |
| POST | `/stop` | Solicita detener si no está iniciando |

La respuesta contiene `running`, `starting`, `message` y `addresses`. `running` detecta el botón de detener de Wokwi: no confirma por sí solo recepción MQTT. AppLCD considera una muestra en vivo cuando está conectada y su antigüedad es menor de 10 segundos.

El servicio escucha en loopback y direcciones IPv4 privadas detectadas al arrancar; rechaza solicitudes con Origin y hosts ajenos a su lista. Es un puente para una red local de confianza, sin autenticación de usuarios. No se debe exponer a Internet. El broker de demostración es público y sin cifrado: no enviar información privada.

## Código que explica cada parte

| Ruta relativa al repositorio | Contenido |
| --- | --- |
| `hardware/Circuito_Simulado_Wokwi/sketch.ino` | Muestras, umbrales, LCD, LEDs, MQTT y motor |
| `hardware/Circuito_Simulado_Wokwi/src/main.cpp` | Incluye el mismo sketch para PlatformIO |
| `hardware/Circuito_Simulado_Wokwi/visual/puente.cjs` | API HTTP y automatización de Brave |
| `software/AppVigiAire/app/src/main/java/com/tecsup/vigiaire/data/network/` | Cliente MQTT y servicio de recepción |
| `software/AppVigiAireLCD/app/src/main/java/com/tecsup/vigiairelcd/MainActivity.kt` | Pantalla, cliente MQTT, servicio y cliente del puente |
| `software/AppVigiAireLCD/app/src/main/java/com/tecsup/vigiairelcd/DialLcd.kt` | Medidor de la pantalla |
| `software/AppVigiAireLCD/app/src/main/java/com/tecsup/vigiairelcd/FondoLcd.kt` | Fondo de la pantalla |

[Guía de ejecución](GUIA_DE_EJECUCION.md) · [Validación y entrega](VALIDACION_Y_ENTREGA.md) · [Inicio](../README.md)
