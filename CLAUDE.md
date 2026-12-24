# Registro de Horas Extra

App personal de Manuel para registrar su jornada: una web (PWA en JavaScript, sin framework) y una app Android (Kotlin, en `android/`). Responde en español.

## Reparto del trabajo por modelo

Vale para Claude Code en el computador de Manuel. En una sesión en la nube o de Claude Duet, omite esta sección y trabaja como siempre. Si eres uno de los agentes, haz tú el encargo: no lo delegues.

- **Conversación principal (Opus):** entiende el pedido, razona, decide el diseño, revisa el resultado y responde a Manuel.
- **`Explore` (Haiku):** lee y busca en el proyecto.
- **`programador` (Sonnet):** escribe el código cuando el cambio ya está decidido.
- **`documentador` (Haiku):** escribe documentos.

Cómo delegar:

- Los agentes no ven esta conversación. Escribe en cada encargo el objetivo, los archivos, las decisiones ya tomadas y cómo comprobar el resultado.
- No indiques un modelo al iniciar un agente: cada uno ya trae el suyo.
- Revisa los cambios del `programador` y los datos del `documentador` antes de darlos por buenos.
- Si el arreglo es de pocas líneas y ya tienes el archivo leído, hazlo directo: delegarlo tarda más y gasta más.

## Reglas del proyecto

- La web y Android deben calcular lo mismo. Si cambias un cálculo o un texto en `js/core.js`, cámbialo también en `android/core`, y al revés, con sus pruebas (`tests/core.test.js` y `android/core/src/test`).
- Si cambias un archivo de la web, sube el número de versión en `sw.js`.
- Los registros viven solo en el dispositivo (localStorage y Room). No cambies su formato sin conservar los datos existentes.
- Pruebas: `node --test` desde la raíz y `gradlew.bat :core:test` desde `android/`.
- Los cambios van en una rama con PR, y Manuel hace el merge.
