# Software de VigiAire

Las aplicaciones se abren como proyectos independientes en Android Studio y se pueden instalar simultáneamente.

| Proyecto | Función | Versión |
| --- | --- | --- |
| [AppVigiAire](AppVigiAire/README.md) | Consulta, tendencias de sesión y control de extracción | 1.1 |
| [AppVigiAireLCD](AppVigiAireLCD/README.md) | Pantalla del producto, medidor y botón INICIAR | 1.2 |

Ambas reciben directamente la misma telemetría desde `broker.emqx.io:1883`. VigiAire manda las órdenes del motor; AppLCD solicita el arranque de Wokwi mediante el puente HTTP de la laptop. El ADC es sintético, no una concentración PM2.5.

[Arquitectura](../documentos/ARQUITECTURA_Y_FLUJO.md) · [Instalación y conexión](../documentos/GUIA_DE_EJECUCION.md) · [Validación](../documentos/VALIDACION_Y_ENTREGA.md).
