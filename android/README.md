# Horas Extra para Android (Kotlin)

Versión nativa para Android de la app web *Registro de Horas Extra*. Hace lo mismo que la PWA:
configuración del horario por día, botones **Entrada**, **Salida** y **Hora adicional**, cálculo de la
diferencia y del total por día, historial editable, borrar historial y reporte en Excel (.xlsx).
Todo se guarda solo en el teléfono, sin servidor ni cuentas.

## Cómo abrirlo en Android Studio

1. En Android Studio: **File > Open** y elige la carpeta `android/` de este repositorio (no la raíz).
2. Espera a que termine el *Gradle sync* (la primera vez descarga Gradle 8.11.1 y las librerías).
   Si Android Studio ofrece actualizar el Android Gradle Plugin, puedes aceptarlo.
3. Si pide un SDK, instala **Android SDK Platform 35** desde *SDK Manager*.
4. Elige un emulador o conecta tu teléfono (con *Depuración USB* activada) y presiona **Run ▶**.

Desde la terminal también funciona:

```
cd android
gradlew.bat assembleDebug        (Windows)
./gradlew assembleDebug          (Mac/Linux)
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Tests

La lógica de cálculo está en el módulo `core` (Kotlin puro, sin Android) y tiene tests unitarios:

```
gradlew.bat :core:test
```

En Android Studio: clic derecho sobre `core/src/test` > **Run 'Tests in core'**.

## Estructura

```
android/
├── core/   Lógica pura: cálculos, textos, filas del reporte y generador de .xlsx (+ tests)
│   └── src/main/kotlin/cl/horasextra/core/
│       ├── Model.kt        Horario por día y registro diario
│       ├── HorasCalc.kt    Diferencia, adicionales y total (igual que js/app.js)
│       ├── Formatters.kt   "+1h 05m", fechas en español, textos de estado e historial
│       ├── Report.kt       Filas del Excel, fila TOTAL A PAGAR, anchos de columna
│       ├── ReportPeriod.kt Mes, rango o todo el historial para el reporte
│       ├── Reminders.kt    Cuándo toca el próximo recordatorio de salida
│       ├── TodayProgress.kt Avance del anillo de la pantalla Hoy
│       └── XlsxWriter.kt   Escribe el .xlsx sin librerías externas
└── app/    App Android (Jetpack Compose)
    └── src/main/kotlin/cl/horasextra/
        ├── data/           Base de datos Room (registros y horario) y repositorio
        ├── reminder/       Recordatorio de salida (WorkManager + notificación)
        ├── ui/             ViewModel, raíz con las 4 pestañas y tema neón
        ├── ui/components/  Anillo, botones neón, barra de pestañas, selectores de fecha y hora
        └── ui/screens/     Configuración inicial, Hoy, Historial, Reporte, Ajustes y edición
```

## Por qué este stack

- **Jetpack Compose + Material 3**: es la forma actual recomendada de hacer interfaces en Android;
  las pantallas se escriben en Kotlin, parecido a armar el HTML desde JavaScript en la versión web.
- **ViewModel + StateFlow**: guarda el estado de la pantalla y sobrevive a giros de pantalla.
- **Room** (SQLite): reemplaza a `localStorage`. Es lo que se usa en la mayoría de cursos y trabajos,
  y deja la puerta abierta a consultas por mes, respaldos, etc.
- **Módulo `core` sin Android**: la lógica se prueba con tests normales de JVM en segundos y no
  depende de la interfaz. Es la parte que tiene que dar exactamente los mismos números que la web.
- **Excel propio** (`XlsxWriter`): Apache POI pesa varios MB y da problemas en Android; un .xlsx es un
  ZIP con unos pocos XML, así que se genera directamente. Se abre en Excel, Google Sheets y LibreOffice.

## Equivalencias con la app web

| Web (js/app.js)                    | Android                                             |
|------------------------------------|-----------------------------------------------------|
| `localStorage`                     | Room (`data/`)                                      |
| `showView()`                       | `HorasExtraRoot` (pantallas Onboarding/Home/Settings) |
| `diffMinutes`, `totalDeltaMinutes` | `HorasCalc` (`core`)                                |
| `formatSignedDuration`             | `Formatters.formatSignedDuration`                   |
| `buildReportRows` + SheetJS        | `Report.buildRows` + `XlsxWriter`                   |
| `window.confirm`                   | `AlertDialog`                                       |
| toast                              | Snackbar                                            |
| `<input type="time">`              | `TimeField` (reloj de 24 horas)                     |

## Diseño: A · Anillo de jornada (neón)

Tema oscuro con superficies en relieve (3D simulado) y neón naranja suave, según el mockup
"Diseño elegido · A neón". La app tiene 4 pestañas abajo:

- **Hoy:** anillo que avanza hasta tu salida programada (se actualiza solo cada 30 s), diferencia,
  adicionales y total del día, y un botón principal que cambia solo: Marcar entrada → Marcar salida →
  Salida marcada (tocarlo de nuevo pregunta si actualizar la salida). Si quedó abierta la jornada de
  ayer, el botón ofrece cerrarla. Accesos rápidos a +1h adicional y Agregar día.
- **Historial:** días del período elegido (este mes, mes anterior o fechas), total a pagar, agregar
  día y descargar el Excel de ese período. Tocar un día abre la edición.
- **Reporte:** totales del período (diferencia, adicionales, días) y botones Descargar y Compartir.
- **Ajustes:** horario por día, recordatorio de salida y borrar historial.

Los efectos están en `ui/theme/Neumorphism.kt` (relieve y halo) y `ui/components/NeonComponents.kt`
(anillo, botones, recuadros). El relieve usa sombras que Android dibuja desde la versión 9; en 8.x
se ve plano. La letra es la del sistema (Roboto); el mockup usa Space Grotesk.

### Ícono

Ícono adaptable "anillo neón" hecho con vectores (se ve nítido en todos los tamaños y formas de
ícono): `res/drawable/ic_launcher_foreground.xml` (disco, arco con brillo y agujas),
`ic_launcher_background.xml` (fondo oscuro) e `ic_launcher_monochrome.xml` (para los íconos con
tema del sistema en Android 13+). Se arman en `res/mipmap-anydpi-v26/`. La notificación usa el
mismo anillo en `ic_notification.xml`.

## Mejoras respecto a la primera versión web

La web actual ya tiene estas mismas mejoras; solo cambia el recordatorio, que en la web avisa con la app abierta.

- **Salidas después de medianoche:** si la salida es anterior a la entrada, se cuenta como del día
  siguiente (salir a la 01:00 suma horas en vez de dar -17h). Y si el turno empezó ayer, el botón
  **Salida** ofrece cerrar la jornada de ayer.
- **Agregar un día olvidado:** botón **+ Agregar día** en el historial, con calendario (solo hasta hoy).
- **Reporte por período:** al descargar o compartir se elige este mes, el mes anterior, todo el
  historial o un rango de fechas. El nombre del archivo indica el período.
- **Recordatorio de salida:** en Configuración se activa un aviso a la hora de salida programada
  (o 15, 30 o 60 minutos después) si marcaste entrada y no salida. Usa WorkManager, así que sigue
  funcionando después de reiniciar el teléfono. En Android 13 o superior pide permiso de notificaciones.

## Diferencias con la versión web

- **Descargar reporte** abre el selector *Guardar como* de Android para elegir la carpeta
  (por defecto Descargas). Se agregó **Compartir reporte** en el menú para enviarlo por correo,
  WhatsApp o Drive.
- Los datos guardados en la PWA no se traspasan: cada app tiene su propio almacenamiento.
- Respaldo: Android guarda automáticamente una copia de la base de datos en Google Drive
  (`allowBackup`), si la copia de seguridad está activada en el teléfono.
- Las fechas se muestran con mayúscula solo al inicio ("Lunes, 21 de diciembre").
