# Registro de Horas Extra

App web (PWA) minimalista para registrar la jornada laboral diaria (entrada, salida y horas adicionales) y descargar un reporte en Excel, evitando que las horas extra queden sin pagar.

## Funcionalidad

Tiene las mismas pantallas, textos y cálculos que la app Android (`android/`):

- **Configuración inicial:** horario laboral por día de la semana.
- **Hoy:** anillo que avanza hasta tu hora de salida, diferencia, adicionales y total, y un botón que cambia solo: Marcar entrada, Marcar salida, Salida marcada o Cerrar jornada de ayer. Accesos a +1h adicional y Agregar día.
- **Historial:** días de este mes, del mes anterior o de un rango de fechas, con el total a pagar. Tocar un día lo edita.
- **Reporte:** totales del período, y descargar o compartir el Excel (.xlsx).
- **Ajustes:** horario, recordatorio de salida y borrar historial.
- Las horas se eligen con ruedas, y salir pasada la medianoche cuenta como del día siguiente.
- Funciona sin internet y se instala en el celular (PWA), también en iPhone.
- Todos los datos se guardan solo en el dispositivo (localStorage), sin servidor ni cuentas.

**Diferencia con Android:** el recordatorio de salida solo avisa mientras la app está abierta, o al volver a abrirla. Una web no puede avisar cerrada sin un servidor.

## Uso

Abre `index.html` en un servidor HTTPS (por ejemplo, GitHub Pages) desde el navegador del celular y usa la opción "Agregar a pantalla de inicio" / "Instalar app".

En iPhone: abre la dirección en Safari, toca **Compartir** y luego **Agregar a inicio**.

## Desarrollo local

Requiere servir los archivos por HTTP (no `file://`) para que el service worker funcione. Ejemplo con el script incluido:

```
powershell -File serve.ps1
```

Luego abre `http://localhost:8791`.

Archivos:

- `js/core.js`: cálculos, textos y filas del reporte, sin pantalla. Es la misma lógica que `android/core`.
- `js/components.js`: ventanas, anillo, calendario y selector de hora.
- `js/app.js`: pantallas, botones y datos guardados.
- `tests/`: los mismos casos de prueba que Android. Se ejecutan con `node --test`.
- `sw.js`: copia sin internet. **Cada vez que cambies la app, sube el número de versión de este archivo** para que los teléfonos descarguen la nueva.

## App Android (Kotlin)

La carpeta `android/` tiene una versión nativa para Android con las mismas funciones, hecha con
Kotlin, Jetpack Compose y Room. Instrucciones en [android/README.md](android/README.md).
