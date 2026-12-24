# Agentes de Claude Code en este proyecto

Cada tipo de trabajo corre en su propio modelo:

| Quién | Modelo | Qué hace |
| --- | --- | --- |
| Conversación principal | Opus | Razona, decide, revisa y te responde |
| `programador` | Sonnet | Escribe el código cuando el cambio ya está decidido |
| `Explore` (el lector) | Haiku | Lee y busca en el proyecto, sin modificar nada |
| `documentador` | Haiku | Escribe README, guías y manuales en texto |

El lector se llama `Explore` a propósito: así reemplaza al que trae Claude Code, que correría en Opus.

Esto funciona solo en Claude Code. En Claude Duet no cambia nada.

## 1. Instalar Claude Code (una sola vez)

1. Presiona la tecla **Windows**, escribe `PowerShell` y presiona **Enter**.
2. Copia este comando, pégalo con **Ctrl+V** y presiona **Enter**. No muestra avance mientras descarga.

   ```powershell
   irm https://claude.ai/install.ps1 | iex
   ```

3. Cuando termine, cierra PowerShell y ábrelo de nuevo.
4. Escribe `claude --version` y presiona **Enter**. Debe salir un número de versión.

   Si dice que no reconoce `claude`, Windows todavía no sabe dónde quedó instalado. Pega estas dos líneas juntas, presiona **Enter**, y cierra y vuelve a abrir PowerShell (y Android Studio, si lo tienes abierto):

   ```powershell
   $currentPath = [Environment]::GetEnvironmentVariable('PATH', 'User')
   [Environment]::SetEnvironmentVariable('PATH', ("$currentPath;$env:USERPROFILE\.local\bin" -replace ';+', ';').TrimStart(';'), 'User')
   ```

5. Escribe `git --version` y presiona **Enter**. Si dice que no reconoce `git`, instala [Git for Windows](https://git-scm.com/downloads/win) con las opciones que trae marcadas, y vuelve a abrir PowerShell.

## 2. Traer estos archivos a tu computador

Hazlo después del merge del PR. Los pasos suponen que el proyecto está en `D:\GitHub\horas-extra`. Si lo tienes en otra carpeta o disco, cambia la ruta.

1. En PowerShell, pega estas líneas de a una y presiona **Enter** en cada una:

   ```powershell
   cd D:\GitHub\horas-extra
   git switch main
   git pull
   ```

2. Si el primer comando dice que no encuentra la carpeta, descarga el proyecto con estas líneas y después repite `cd D:\GitHub\horas-extra`:

   ```powershell
   mkdir D:\GitHub -Force
   cd D:\GitHub
   git clone https://github.com/vladimirssflores-droid/horas-extra
   ```

3. Si `git switch` o `git pull` reclaman por cambios sin guardar, no borres nada: copia el mensaje y pídele ayuda a Claude.

## 3. Abrir Claude Code

1. En la misma ventana escribe `claude` y presiona **Enter**.
2. La primera vez te pide iniciar sesión: se abre el navegador, entra con tu cuenta de Claude y vuelve a PowerShell.
3. Cuando pregunte si confías en la carpeta, acepta. **Este paso importa:** sin esa confianza, Claude Code ignora parte de esta configuración y el lector corre en Opus.

También puedes abrirlo desde Android Studio, en la pestaña **Terminal**, con el mismo comando `claude`. Funciona igual si tienes abierta la carpeta `android`.

## 4. Usarlos

Pide las cosas como siempre: Opus decide cuándo pasarle trabajo a cada agente. Si quieres asegurarte, nómbralo:

- `Usa Explore para explicarme cómo se calcula la diferencia de horas`
- `Decide cómo mostrar el total de la semana en Hoy y pásale el código al programador`
- `Pídele al documentador una guía para instalar la app en un iPhone`

## 5. Comprobar qué modelo usa cada uno

1. Escribe `/status` y presiona **Enter**. El modelo debe ser Opus. Cierra con **Esc**.
2. Pide: `Usa Explore para resumir cómo está organizado este proyecto`.
3. Mientras trabaja, o hasta 30 segundos después, escribe `/tasks` y presiona **Enter**. En la fila del agente aparece su modelo, que debe ser Haiku.
4. Repite con `programador` cuando le pidas un cambio. Debe decir Sonnet.

Si aparece otro modelo:

- Escribe `/model` para ver cuáles ofrece tu cuenta. Si uno no está disponible, Claude Code puede seguir con otro y mostrar un aviso que empieza con «Switched to».
- Si el lector sale en Opus, revisa que hayas aceptado confiar en la carpeta.
- Si no se ve ningún modelo, escribe `claude update` en PowerShell. Se necesita la versión 2.1.242 o una más nueva.

## Cuándo no conviene

- **Arreglos chicos:** cada agente parte sin ver tu conversación, así que Opus tiene que explicarle todo y el agente vuelve a leer los archivos. Para pocas líneas, pide «hazlo tú directo, sin agentes».
- **Documentos con datos delicados:** Haiku es el modelo más liviano de los tres. Revisa cifras y pasos antes de usarlos.
- **Límites de tu plan:** el trabajo de los agentes también cuenta.

Si solo quieres planificar con Opus y programar con Sonnet, sin agentes, escribe `/model opusplan`. Con eso la conversación conserva el contexto: usa Opus en el modo plan y Sonnet al programar.

## Cambiar algo

Cada agente es un archivo de texto en `.claude/agents/`. La línea `model:` acepta `opus`, `sonnet` o `haiku`. El modelo de la conversación principal está en `.claude/settings.json` (y en `android/.claude/settings.json`, para cuando abres solo esa carpeta), y el reparto del trabajo en `CLAUDE.md`.

Fuentes: [agentes](https://code.claude.com/docs/en/sub-agents), [modelos](https://code.claude.com/docs/en/model-config) e [instalación](https://code.claude.com/docs/en/setup), revisadas el 24-12-2026.
