<div align="center">

# 🌿 VigiAire
### Monitoreo ambiental simulado

**Aire más claro, decisiones mejor informadas**  
*Prototipo virtual para orientar cuándo conviene ventilar.*

![Proyecto simulado](https://img.shields.io/badge/Proyecto-prototipo%20simulado-16866a?style=for-the-badge)
![ESP32 en Wokwi](https://img.shields.io/badge/ESP32-Wokwi-34495e?style=for-the-badge)
![Aplicación Android](https://img.shields.io/badge/App-Android-3ddc84?style=for-the-badge&logo=android&logoColor=white)

</div>

> 🌬️ VigiAire conecta una simulación electrónica con una aplicación móvil para mostrar lecturas y estados del sensor.
**Reto:** Visualización de datos ambientales<br>
**Curso:** Investigación e Innovación Tecnológica (sección C24)<br>
**Carrera:** Diseño y Desarrollo de Software

<table>
  <thead>
    <tr><th colspan="3">Docente: Mejia León, Maria Ángela</th></tr>
    <tr><th>Integrante</th><th>Carrera</th><th>Rol</th></tr>
  </thead>
  <tbody>
    <tr><td>Vasquez Flores Luis Antonio</td><td>Diseño y Desarrollo de Software</td><td>Gestor de Proyecto y Documentación</td></tr>
    <tr><td>Franklin Gonzales Palomino</td><td>Electricidad Industrial</td><td>Analista de Calidad y Optimización</td></tr>
    <tr><td>Jesus Castillo Sumire</td><td>Diseño y Desarrollo de Software</td><td>Diseñador de Prototipos 3D</td></tr>
    <tr><td>Marko Osorio</td><td>Diseño y Desarrollo de Software</td><td>Desarrollador de Integración Digital</td></tr>
  </tbody>
</table>

## 🧭 Contenido

- [Acerca del proyecto](#acerca-del-proyecto)
- [Alcance y límites de las lecturas](#lecturas-alcance)
- [Características del prototipo simulado](#prototipo-simulado)
- [Componentes del circuito en Wokwi](#componentes-del-circuito-en-wokwi)
- [Aplicación y archivos del proyecto](#aplicacion-archivos)
- [Estructura del repositorio](#estructura-del-repositorio)
- [Uso de herramientas de IA](#uso-de-herramientas-de-ia)
- [Nota sobre la versión actual](#version-actual)

---

## Acerca del proyecto

VigiAire explora cómo ayudar a una persona a decidir cuándo ventilar una habitación cercana a una avenida con tráfico. El concepto inicial contemplaba un dispositivo físico para medir partículas y orientar esa decisión. Desde la semana 8, el alcance del equipo cambió: el prototipo electrónico y su comunicación con la aplicación se desarrollan y prueban de manera virtual.

El circuito funcional está simulado en Wokwi con un ESP32, una señal de gas/humo, una pantalla LCD, tres LEDs y un motor paso a paso con controlador A4988. La aplicación Android recibe por MQTT la lectura analógica simulada, el estado del circuito y la activación de la extracción. También se desarrolló una aplicación separada que representa la pantalla que tendría el producto, con un medidor circular y el estado del extractor. La maqueta física de cartón presentada en el material representa la carcasa; no contiene un circuito electrónico funcional.

<a id="lecturas-alcance"></a>
## Alcance y límites de las lecturas

En Wokwi usamos el componente **Gas Sensor**, tratado en el programa como MQ-2. El firmware actual genera una secuencia ADC sintética; la entrada del componente visible aporta la semilla inicial, no una medición publicada. **No es un sensor de aire ni de PM2.5**, no mide partículas finas y sus valores no se pueden interpretar como una concentración ambiental real. Por eso, el prototipo sirve para probar el flujo de datos, los estados, las alertas, la pantalla y la comunicación con la app; no sirve para evaluar la calidad del aire ni dar recomendaciones sanitarias.

Para medir PM2.5 en un proyecto real se necesitaría un sensor óptico de partículas dedicado, además de calibración y validación. El MQ-2 no es equivalente ni reemplaza ese sensor.

<a id="prototipo-simulado"></a>
## Características del prototipo simulado

- Genera en el firmware una secuencia ADC sintética de 0 a 4095 para demostrar el flujo completo; el sensor visible aporta la semilla inicial.
- Clasifica la señal con umbrales de demostración y presenta `VENTILE`, `ESPERE` o `ALERTA`.
- Muestra la lectura y el estado en la LCD 16×2 y comunica el estado con LEDs verde, amarillo y rojo.
- Publica los datos por MQTT desde Wokwi; la app Android se suscribe al mismo tema para reflejar la lectura recibida.
- Permite activar o detener desde la sección Equipo de la app el giro simulado del motor paso a paso, controlado por el ESP32 mediante el A4988.
- Presenta el estado de extracción activada o desactivada en los mensajes MQTT para sincronizarlo con la pantalla simulada del producto.
- Incluye una interfaz Android independiente que representa el LCD del prototipo: medidor circular de ADC, estado ambiental, conexión y extracción de aire.
- Presenta en la app inicio, detalle de lectura, consejo, equipo/dispositivo, tendencias de la sesión y un dato informativo del día. El dato del día es contenido informativo, no una medición adicional.
- Actualiza la tendencia con los mensajes recibidos durante la sesión de simulación. Los resúmenes describen la sesión de prueba y no un historial ambiental real.

Los umbrales son parámetros demostrativos del programa; los estados no representan límites regulatorios de PM2.5.

## Componentes del circuito en Wokwi

| Componente | Función en la simulación |
| --- | --- |
| ESP32 DevKit v1 | Genera muestras ADC sintéticas, determina el estado y gestiona LCD, LEDs, motor y Wi-Fi/MQTT. |
| Wokwi Gas Sensor (señal tipo MQ-2) | Representa gas/humo; en el modo automático aporta una semilla, no la lectura publicada. No mide PM2.5. |
| LCD 16×2 con interfaz I²C | Muestra el valor ADC y el estado actual. |
| LED verde, amarillo y rojo | Representan visualmente los estados del prototipo. |
| Resistencias de 220 Ω | Limitan la corriente de los LEDs en el esquema simulado. |
| Motor paso a paso bipolar NEMA 17 | Gira continuamente en un sentido cuando se activa la extracción desde la app; es una representación visual y no produce succión ni mueve aire. |
| Controlador A4988 | Recibe del ESP32 las señales STEP, DIR y ENABLE necesarias para controlar el motor paso a paso. |
| Cables virtuales | Representan alimentación, tierra y conexiones de señal entre componentes. |

El detalle de pines, tema MQTT, formato de mensaje y pasos de ejecución está en [la guía del circuito simulado](hardware/Circuito_Simulado_Wokwi/README.md).

### Pantalla LCD simulada del producto

La interfaz [AppVigiAireLCD](software/AppVigiAireLCD/) es un proyecto Android separado de la app de usuario. Simula lo que se visualizaría en la pantalla integrada del prototipo: presenta el medidor circular con la lectura ADC, el estado `VENTILE`, `ESPERE` o `ALERTA`, el enlace con el circuito y el estado de extracción activada o desactivada. Recibe los datos publicados por el ESP32 mediante el mismo tema MQTT. Esta pantalla es una representación del LCD del producto y no incorpora sensores adicionales.

<a id="aplicacion-archivos"></a>
## Aplicación y archivos del proyecto

La app principal está en [`software/AppVigiAire`](software/AppVigiAire/) y se desarrolló con Kotlin y Jetpack Compose. La pantalla LCD simulada es el proyecto independiente [`software/AppVigiAireLCD`](software/AppVigiAireLCD/). El circuito está organizado en [`hardware/Circuito_Simulado_Wokwi`](hardware/Circuito_Simulado_Wokwi/); los modelos de la carcasa están en [`hardware/Modelo_3D_Tinkercad`](hardware/Modelo_3D_Tinkercad/).

- [Abrir circuito simulado en Wokwi](https://wokwi.com/projects/478264195609475073)
- [Abrir modelo 3D en Tinkercad](https://www.tinkercad.com/things/gqtccSMzAcV-swanky-turing)
- [Ver archivos STL de referencia](hardware/Modelo_3D_Tinkercad/)

Para ver lecturas en la app, inicia la simulación y luego conecta la app al broker MQTT y al tema configurado en la guía. El broker de demostración es público y usa una conexión sin cifrado; los mensajes pueden no llegar si la red bloquea MQTT por TCP en el puerto 1883.

## Conexión de la versión actual

| Parte | Propósito | Versión |
| --- | --- | --- |
| [VigiAire](software/AppVigiAire/README.md) | Consulta de usuario, tendencias y control de extracción | 1.1 |
| [AppLCD](software/AppVigiAireLCD/README.md) | Pantalla del producto y botón INICIAR | 1.2 |
| [Circuito y puente](hardware/Circuito_Simulado_Wokwi/README.md) | Firmware del ESP32 simulado y arranque de Brave desde la red local | Wokwi |

El inicio usa **AppLCD → puente HTTP de la laptop → Brave/Wokwi**. Las lecturas usan **ESP32 simulado → broker MQTT → ambas apps**. VigiAire envía la orden del extractor por MQTT y el circuito devuelve su estado en la telemetría. El puente no retransmite las lecturas y las apps se instalan como proyectos separados.

- [Arquitectura y flujo completo](documentos/ARQUITECTURA_Y_FLUJO.md).
- [Instalación, uso sin USB, Wi-Fi/hotspot y solución de problemas](documentos/GUIA_DE_EJECUCION.md).
- [Estado de validación y comprobaciones para la entrega](documentos/VALIDACION_Y_ENTREGA.md).

El puerto local es 18765 y el broker actual es `broker.emqx.io:1883`. En AppLCD se guarda solo la IP de la laptop. Al cambiar de red hay que reiniciar el puente y revisar esa dirección. El funcionamiento mediante hotspot requiere una prueba específica antes de exponer.

## Estructura del repositorio

- [`documentos/`](documentos/): avances, planificación y documentación del proyecto.
- [`hardware/Circuito_Simulado_Wokwi/`](hardware/Circuito_Simulado_Wokwi/): firmware y diagrama del circuito virtual.
- [`hardware/Modelo_3D_Tinkercad/`](hardware/Modelo_3D_Tinkercad/): referencia Tinkercad y modelos STL.
- [`software/AppVigiAire/`](software/AppVigiAire/): aplicación Android.
- [`software/AppVigiAireLCD/`](software/AppVigiAireLCD/): simulador Android de la pantalla LCD integrada del prototipo.

## Uso de herramientas de IA

Durante el trabajo se usaron ChatGPT/Codex y Gemini Pro Avanzado como apoyo para organizar y revisar documentación, contrastar los requisitos y avanzar en materiales del proyecto. El equipo revisó las propuestas y definió el contenido final. Las herramientas de IA no sustituyen mediciones reales ni validan el circuito físico.

<a id="version-actual"></a>
## Nota sobre la versión actual

La versión del repositorio documenta un prototipo electrónico simulado. Las lecturas de gas ADC son datos de prueba generados por Wokwi y no deben presentarse como datos de PM2.5, PM10 o calidad real del aire.


---

<div align="center">

### 🌎 Pequeñas decisiones también ayudan a cuidar el aire

**VigiAire · Investigación e Innovación Tecnológica · Sección C24**

</div>
