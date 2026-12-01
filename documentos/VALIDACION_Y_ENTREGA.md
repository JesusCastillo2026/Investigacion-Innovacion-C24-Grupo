# Validación y preparación de entrega

Revisión documental: 1 de diciembre de 2026. Esta página distingue implementación, pruebas previas y comprobaciones pendientes. Una revisión de documentación no ejecuta automáticamente las apps ni el circuito.

## Evidencia y límites actuales

- En la sesión previa se verificaron en el Xiaomi conexiones al broker y recepción de telemetría mediante el servicio de VigiAire, con una prueba instrumental dirigida satisfactoria.
- Se incorporó el reintento de conexión inicial de VigiAire y se instaló la versión 1.1. Esa prueba dirigida no cubre todos los recorridos de la interfaz ni todas las redes.
- La última comprobación de disponibilidad de ADB y del puente no respondió; no se puede afirmar continuidad de ejecución desde aquella prueba.
- El escenario usando el hotspot del celular queda pendiente de prueba específica sin USB.
- AppLCD tiene reconexión automática de MQTT, pero no el mismo reintento inicial progresivo de VigiAire.
- El control del extractor es optimista y no tiene confirmación por identificador; se debe contrastar con la siguiente telemetría y el motor virtual.
- Una ejecución previa del conjunto de pruebas Android detectó un test de plantilla con identificador de paquete antiguo. Las pruebas MQTT dirigidas pasaron; eso no equivale a declarar toda la suite aprobada.

## Lista para comprobar antes de exponer

- [ ] Instalar las versiones previstas de las dos apps y comprobar los nombres/versiones.
- [ ] Preparar el puente y binario local del firmware.
- [ ] Sin USB, verificar `/status` desde el teléfono y configurar la IP de la laptop.
- [ ] Pulsar INICIAR en AppLCD y observar el arranque de Brave/Wokwi en la laptop.
- [ ] Confirmar muestras recientes en ambas apps, LCD virtual y LEDs.
- [ ] Activar y detener la extracción desde VigiAire; comprobar motor y estado en AppLCD.
- [ ] Cambiar de ventana y comprobar que siguen llegando nuevas muestras.
- [ ] Detener el circuito y comprobar que las apps no presentan datos antiguos como actuales.
- [ ] Reiniciar y comprobar recuperación; probar la pérdida y vuelta de Internet.
- [ ] Repetir la secuencia con el hotspot que se usará en la exposición.
- [ ] Mantener una sola simulación publicando en el tema MQTT.
- [ ] Guardar video y capturas reales de respaldo, identificando fecha y escenario.
- [ ] Verificar la versión publicada del código, APK y enlaces del Google Sites.

## Documentación y archivos de entrega

Los informes semanales disponibles en esta copia van de la semana 1 a la 12. No se añaden enlaces ficticios para las semanas 13–16: incorporar los documentos finales cuando estén disponibles. Los PDF históricos registran el avance de su momento; la arquitectura actual está en las guías Markdown.

No incluir tokens, contraseñas personales, perfiles del navegador, `local.properties`, cachés, `node_modules`, compilaciones Android ni `.pio` en el código fuente publicado. Los APK y el firmware son resultados reproducibles de compilación; si se distribuyen para la exposición deben identificarse y almacenarse como entregables explícitos.

Los siguientes pasos de producto son reforzar la recuperación inicial de AppLCD, confirmar órdenes de extracción, preparar escenarios de demostración controlados y, para una versión física, seleccionar y validar sensores y actuadores reales. Estas mejoras no se presentan como ya implementadas.

[Guía operativa](GUIA_DE_EJECUCION.md) · [Arquitectura](ARQUITECTURA_Y_FLUJO.md) · [Índice de informes](README.md)
