# Trabajo Autónomo 2 — Juego Cliente–Servidor con TCP/UDP y protocolo JSON

UIDE · Principios de Sistemas de Software Distribuido · Kevin Tupiza

## 1. Descripción general

Juego cliente–servidor en Java donde el jugador debe **adivinar qué personaje de película** corresponde a una pista (frase) mostrada junto con una imagen.

* **Versión TCP (`tcp/`)**: juego completo con protocolo propio en JSON, temporizador, sistema de puntos y marcador (leaderboard) persistente. Cliente con interfaz gráfica Swing (`ClientGui`, `PicturePanel`, `OutputPanel`).
* **Versión UDP (`udp/`)**: versión reducida. El cliente envía su **nombre** y el servidor responde con una **imagen** asociada a ese nombre.
* **Imágenes (`img/`)**: una imagen por personaje, más `win.jpg` (felicitaciones) y `lose.jpg` (derrota).

**Mecánica (TCP).** El servidor tiene 10 personajes; cada uno con 4 pistas y una imagen. El jugador tiene **1 minuto** para adivinar **3 personajes distintos**. Comandos: `guess` (enviar respuesta), `more` (otra pista del mismo personaje), `next` (pasar a otro personaje). Al ganar o perder, el servidor envía la imagen de felicitaciones o de derrota, muestra el marcador y pregunta si se desea continuar; si la respuesta es no, cierra la conexión con ese cliente y sigue disponible para nuevos clientes (cada cliente se atiende en su propio hilo).

**Puntos.** Según los intentos (envíos de `guess`) usados en cada personaje: 1.er intento = 10, 2.º = 7, 3.º = 4, 4.º o más = 1 (más intentos = menos puntos). El marcador acumula puntos, victorias y partidas por jugador y se guarda en `leaderboard.json` (persistente).

## 2. Checklist de requisitos

- [x] Cliente y servidor en Java con **TCP** y protocolo **JSON** propio
- [x] Servidor con personajes, 4 frases (pistas) por personaje e imagen asociada
- [x] Comandos `guess`, `more`, `next`
- [x] Temporizador: 1 minuto para acertar 3 frases distintas; victoria → imagen de felicitaciones; derrota → imagen de derrota
- [x] Al finalizar: el servidor pregunta si se desea continuar; si no, cierra la conexión y queda disponible para otro cliente
- [x] Versión **UDP** reducida (nombre → imagen)
- [x] Carpetas `tcp/`, `udp/`, `img/`, `README.md`, archivos Gradle
- [x] Gradle: cliente y servidor con parámetros por defecto `localhost` y `8080`
- [x] Protocolo JSON documentado: tipos de mensaje, `payload`, mensajes de error
- [x] Interfaz gráfica (`ClientGui`, `PicturePanel`, `OutputPanel`) integrada con la lógica de red
- [x] Sistema de puntos coherente (más intentos = menos puntos)
- [x] Marcador al inicio y al final de la partida
- [x] Marcador **persistente** en archivo (punto extra)
- [x] Manejo de errores (JSON inválido, comando desconocido, campos faltantes, estado inválido, nombre inválido, tiempo agotado, desconexión)
- [x] Diagrama UML (sección 5)
- [ ] Video de demostración (enlace): **[ENLACE DEL VIDEO]**

## 3. Cómo compilar y ejecutar (Gradle)

Requisitos: **JDK 17** y **Gradle 7.6** (el proyecto no usa dependencias externas). Los comandos se ejecutan dentro de `tcp/` o `udp/`. El servidor busca las imágenes en `../img` (cambiable con `-Pimg=<ruta>`).

### TCP

```bash
cd tcp
# Servidor (por defecto puerto 8080)
gradle runServer -q --console=plain
gradle runServer -Pport=8080 -Pseconds=60 -q --console=plain     # con parámetros

# Cliente gráfico (por defecto localhost:8080)
gradle runClient -q --console=plain
gradle runClient -Phost=192.168.59.129 -Pport=8080 -Pplayer=Kevin -q --console=plain
```

En Windows PowerShell los parámetros `-P` deben ir entre comillas:

```powershell
gradle.bat runClient "-Phost=192.168.59.129" "-Pport=8080" "-Pplayer=Kevin" -q --console=plain
```

### UDP

```bash
cd udp
gradle runServer -q --console=plain
gradle runClient -Phost=192.168.59.129 -Pport=8080 -Pplayer=Kevin -q --console=plain
```

(El cliente UDP abre una ventana; sin entorno gráfico trabaja por consola y guarda la imagen recibida.)

Parámetros: `-Phost` (def. `localhost`), `-Pport` (def. `8080`), `-Pimg` (def. `../img`), `-Pscores` (def. `leaderboard.json`, solo TCP), `-Pseconds` (def. `60`, solo TCP), `-Pplayer` (nombre; si se omite el cliente TCP lo pregunta).

## 4. Estructura

```
TrabajoAutonomo2/
├── README.md
├── img/            (vader.jpg … indiana.jpg, win.jpg, lose.jpg)
├── tcp/            build.gradle, settings.gradle, src/main/java/{common,server,client}
└── udp/            build.gradle, settings.gradle, src/main/java/{common,server,client}
```

## 5. Protocolo JSON

### 5.1 Formato general

* **TCP**: un mensaje por línea (JSON en una sola línea terminada en `\n`), codificación UTF-8.
* **UDP**: un mensaje JSON por datagrama.
* Estructura: `{"type": "<tipo>", "payload": { ... }}`. Las imágenes viajan en Base64 (JPEG) dentro del `payload`.

### 5.2 Mensajes Cliente → Servidor (TCP)

| `type` | `payload` | Estados válidos | Descripción |
|---|---|---|---|
| `join` | `name` (string, 1–20 caracteres) | CONECTADO | Se presenta al servidor |
| `start` | — | LOBBY | Inicia la primera partida |
| `guess` | `answer` (string) | JUGANDO | Envía una respuesta |
| `more` | — | JUGANDO | Pide otra pista del mismo personaje |
| `next` | — | JUGANDO | Pasa a otro personaje |
| `play_again` | `continue` (boolean) | PREGUNTANDO | Responde si desea continuar |
| `leaderboard` | — | cualquiera salvo CONECTADO | Solicita el marcador |
| `quit` | — | cualquiera | Cierra la sesión |

### 5.3 Mensajes Servidor → Cliente (TCP)

| `type` | Campos del `payload` | Cuándo |
|---|---|---|
| `welcome` | `message`, `timeLimitMs`, `target`, `leaderboard[]` | Tras `join` (marcador inicial) |
| `round` | `image` (b64), `clue`, `clueNumber`, `clueTotal`, `attempts`, `solved`, `target`, `score`, `remainingMs` | Inicio de partida, tras acierto, `more`, `next` |
| `result` | `correct`, `message`, `points`, `attempts`, `score`, `solved`, `remainingMs` | Respuesta a `guess` |
| `game_over` | `won`, `message`, `image` (b64 felicitaciones/derrota), `score`, `solved`, `leaderboard[]` | 3 aciertos o tiempo agotado |
| `ask_continue` | `message` | Tras `game_over` |
| `leaderboard` | `leaderboard[]` | Respuesta a `leaderboard` |
| `bye` | `message` | Antes de cerrar la conexión |
| `error` | `code`, `message` | Cualquier error |

Cada entrada de `leaderboard[]`: `rank`, `name`, `wins`, `games`, `best`, `total`.

### 5.4 Códigos de error

| `code` | Causa |
|---|---|
| `BAD_FORMAT` | El texto no es JSON válido o la línea es demasiado larga |
| `MISSING_FIELD` | Falta `type` o un campo obligatorio del `payload` (`name`, `answer`, `continue`) |
| `UNKNOWN_TYPE` | Tipo de mensaje desconocido |
| `INVALID_STATE` | Comando no permitido en el estado actual (p. ej. `guess` antes de `start`) |
| `INVALID_NAME` | Nombre vacío, de más de 20 caracteres o con caracteres de control |
| `NO_MORE_CLUES` | `more` cuando ya se mostraron las 4 pistas |
| `DATAGRAM_TOO_LARGE` | (UDP) la respuesta excede un datagrama |

### 5.5 Ejemplos (TCP)

```json
{"type":"join","payload":{"name":"Kevin"}}
{"type":"welcome","payload":{"message":"Hola Kevin. Adivina 3 personajes distintos en 60 segundos. Comandos: guess, more, next.","timeLimitMs":60000,"target":3,"leaderboard":[]}}
{"type":"start","payload":{}}
{"type":"round","payload":{"image":"<base64>","clue":"Soy un juguete con forma de vaquero.","clueNumber":1,"clueTotal":4,"attempts":0,"solved":0,"target":3,"score":0,"remainingMs":60000}}
{"type":"guess","payload":{"answer":"woody"}}
{"type":"result","payload":{"correct":true,"message":"¡Correcto! Era Woody. +10 puntos.","points":10,"attempts":1,"score":10,"solved":1,"remainingMs":55210}}
{"type":"more","payload":{}}
{"type":"next","payload":{}}
{"type":"game_over","payload":{"won":false,"message":"Se acabó el tiempo.","image":"<base64>","score":10,"solved":1,"leaderboard":[{"rank":1,"name":"Kevin","wins":0,"games":1,"best":10,"total":10}]}}
{"type":"ask_continue","payload":{"message":"¿Deseas jugar otra partida?"}}
{"type":"play_again","payload":{"continue":false}}
{"type":"bye","payload":{"message":"Gracias por jugar, Kevin."}}
```

Ejemplos de error:

```json
{"type":"guess","payload":{"answer":"x"}}
{"type":"error","payload":{"code":"INVALID_STATE","message":"El comando 'guess' no es válido en el estado actual (CONECTADO)."}}

esto no es json
{"type":"error","payload":{"code":"BAD_FORMAT","message":"El mensaje no es JSON válido: caracter inesperado 'e' en la posicion 0"}}

{"type":"bailar","payload":{}}
{"type":"error","payload":{"code":"UNKNOWN_TYPE","message":"Tipo de mensaje desconocido: 'bailar'."}}

{"type":"join","payload":{}}
{"type":"error","payload":{"code":"MISSING_FIELD","message":"Falta el campo 'name' en el payload."}}

{"type":"more","payload":{}}   (4 veces seguidas)
{"type":"error","payload":{"code":"NO_MORE_CLUES","message":"Este personaje ya no tiene más pistas."}}
```

### 5.6 Protocolo UDP

Petición: `{"type":"name","payload":{"name":"Kevin"}}`

Respuesta: `{"type":"image","payload":{"name":"Kevin","message":"Hola Kevin, esta es tu imagen.","file":"yoda.jpg","image":"<base64>"}}`

La imagen se elige con una función del nombre (el mismo nombre recibe siempre la misma imagen). Errores: mismos `BAD_FORMAT`, `MISSING_FIELD`, `UNKNOWN_TYPE`, `INVALID_NAME`. El cliente reintenta hasta 3 veces (3 s de espera) porque UDP no garantiza la entrega.

## 6. Notas de diseño

* **Temporizador**: lo controla el servidor (`setSoTimeout` con el tiempo restante); al vencer, el servidor declara la derrota aunque el cliente no envíe nada. El cliente solo muestra una cuenta regresiva.
* **Concurrencia**: un hilo por cliente; el marcador está sincronizado y se guarda en disco tras cada partida.
* **Robustez**: líneas de máximo 8192 caracteres, validación de campos, cierre por inactividad (5 min) y partida abandonada = derrota registrada.
* **Imágenes**: son ilustraciones genéricas generadas para el proyecto; se pueden reemplazar por otras con el mismo nombre de archivo.
