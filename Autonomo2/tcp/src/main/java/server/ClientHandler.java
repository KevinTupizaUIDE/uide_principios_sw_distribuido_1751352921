package server;

import common.Json;
import common.Protocol;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * ClientHandler: atiende a UN cliente (un hilo por conexion). Implementa la maquina de estados
 * CONECTADO -> LOBBY -> JUGANDO -> PREGUNTANDO -> (LOBBY/JUGANDO | cierre).
 */
public class ClientHandler implements Runnable {

    private enum Estado { CONECTADO, LOBBY, JUGANDO, PREGUNTANDO }

    private static final int MAX_LINEA = 8192;
    private static final int INACTIVIDAD_MS = 5 * 60 * 1000;

    private final Socket sock;
    private final ImagenesJuego imagenes;
    private final ScoreBoard marcador;
    private final long duracionMs;
    private final String etiqueta;

    private Reader in;
    private BufferedWriter out;
    private Estado estado = Estado.CONECTADO;
    private String nombre;
    private Game juego;

    public ClientHandler(Socket sock, ImagenesJuego imagenes, ScoreBoard marcador, long duracionMs) {
        this.sock = sock;
        this.imagenes = imagenes;
        this.marcador = marcador;
        this.duracionMs = duracionMs;
        this.etiqueta = String.valueOf(sock.getRemoteSocketAddress());
    }

    private void log(String t) {
        System.out.println("[" + etiqueta + (nombre != null ? " / " + nombre : "") + "] " + t);
    }

    @Override
    public void run() {
        log("cliente conectado");
        try {
            in = new InputStreamReader(sock.getInputStream(), StandardCharsets.UTF_8);
            out = new BufferedWriter(new OutputStreamWriter(sock.getOutputStream(), StandardCharsets.UTF_8));
            bucle();
        } catch (IOException e) {
            log("conexión interrumpida: " + e.getMessage());
        } finally {
            if (estado == Estado.JUGANDO && juego != null && !juego.isTerminado() && nombre != null) {
                // abandono en plena partida: cuenta como partida perdida
                marcador.registrar(nombre, false, juego.getPuntaje());
                log("abandonó la partida (derrota registrada)");
            }
            try {
                sock.close();
            } catch (IOException ignore) {
                // nada
            }
            log("conexión cerrada");
        }
    }

    private void bucle() throws IOException {
        while (true) {
            if (estado == Estado.JUGANDO) {
                sock.setSoTimeout((int) Math.max(1, juego.msRestantes()));
            } else {
                sock.setSoTimeout(INACTIVIDAD_MS);
            }
            String linea;
            try {
                linea = leerLinea();
            } catch (SocketTimeoutException te) {
                if (estado == Estado.JUGANDO) {
                    terminarPartida(false, "Se acabó el tiempo.");
                    continue;
                }
                log("inactividad: se cierra la conexión");
                enviar(Protocol.message(Protocol.BYE, Protocol.payload("message", "Conexión cerrada por inactividad.")));
                return;
            }
            if (linea == null) {
                return; // el cliente cerró
            }
            if (linea.trim().isEmpty()) {
                continue;
            }
            if (!procesar(linea)) {
                return;
            }
        }
    }

    /** Devuelve false si hay que cerrar la conexión. */
    private boolean procesar(String linea) throws IOException {
        Map<String, Object> msg;
        try {
            msg = Json.parseObject(linea);
        } catch (Json.JsonException e) {
            log("JSON inválido: " + e.getMessage());
            enviar(Protocol.error(Protocol.E_BAD_FORMAT, "El mensaje no es JSON válido: " + e.getMessage()));
            return true;
        }
        Object t = msg.get("type");
        if (!(t instanceof String)) {
            enviar(Protocol.error(Protocol.E_MISSING_FIELD, "Falta el campo 'type' (cadena)."));
            return true;
        }
        String tipo = (String) t;
        Map<String, Object> p = Protocol.payloadOf(msg);

        // Si la partida ya venció, se resuelve antes de procesar cualquier comando.
        if (estado == Estado.JUGANDO && juego.expiro()) {
            terminarPartida(false, "Se acabó el tiempo.");
            return true;
        }

        switch (tipo) {
            case Protocol.QUIT:
                log("quit");
                enviar(Protocol.message(Protocol.BYE, Protocol.payload("message", "Hasta pronto.")));
                return false;
            case Protocol.JOIN:
                return unirse(p);
            case Protocol.LEADERBOARD:
                if (estado == Estado.CONECTADO) {
                    return estadoInvalido(tipo);
                }
                enviar(Protocol.message(Protocol.LEADERBOARD, Protocol.payload("leaderboard", marcador.lista(10))));
                return true;
            case Protocol.START:
                if (estado != Estado.LOBBY) {
                    return estadoInvalido(tipo);
                }
                nuevaPartida();
                return true;
            case Protocol.GUESS:
                if (estado != Estado.JUGANDO) {
                    return estadoInvalido(tipo);
                }
                return adivinar(p);
            case Protocol.MORE:
                if (estado != Estado.JUGANDO) {
                    return estadoInvalido(tipo);
                }
                if (!juego.masPistas()) {
                    enviar(Protocol.error(Protocol.E_NO_MORE_CLUES, "Este personaje ya no tiene más pistas."));
                } else {
                    enviarRonda();
                }
                return true;
            case Protocol.NEXT:
                if (estado != Estado.JUGANDO) {
                    return estadoInvalido(tipo);
                }
                juego.siguiente();
                log("next -> " + juego.getActual().nombre);
                enviarRonda();
                return true;
            case Protocol.PLAY_AGAIN:
                if (estado != Estado.PREGUNTANDO) {
                    return estadoInvalido(tipo);
                }
                if (!(p.get("continue") instanceof Boolean)) {
                    enviar(Protocol.error(Protocol.E_MISSING_FIELD, "Falta el campo 'continue' (booleano)."));
                    return true;
                }
                if ((Boolean) p.get("continue")) {
                    nuevaPartida();
                    return true;
                }
                log("el jugador no desea continuar");
                enviar(Protocol.message(Protocol.BYE, Protocol.payload("message", "Gracias por jugar, " + nombre + ".")));
                return false;
            default:
                enviar(Protocol.error(Protocol.E_UNKNOWN_TYPE, "Tipo de mensaje desconocido: '" + tipo + "'."));
                return true;
        }
    }

    private boolean estadoInvalido(String tipo) throws IOException {
        enviar(Protocol.error(Protocol.E_INVALID_STATE, "El comando '" + tipo
                + "' no es válido en el estado actual (" + estado + ")."));
        return true;
    }

    private boolean unirse(Map<String, Object> p) throws IOException {
        if (estado != Estado.CONECTADO) {
            return estadoInvalido(Protocol.JOIN);
        }
        Object n = p.get("name");
        if (!(n instanceof String)) {
            enviar(Protocol.error(Protocol.E_MISSING_FIELD, "Falta el campo 'name' en el payload."));
            return true;
        }
        String nm = ((String) n).trim();
        if (nm.isEmpty() || nm.length() > 20 || nm.matches(".*\\p{Cntrl}.*")) {
            enviar(Protocol.error(Protocol.E_INVALID_NAME, "El nombre debe tener entre 1 y 20 caracteres."));
            return true;
        }
        nombre = nm;
        estado = Estado.LOBBY;
        log("join");
        enviar(Protocol.message(Protocol.WELCOME, Protocol.payload(
                "message", "Hola " + nombre + ". Adivina 3 personajes distintos en " + (duracionMs / 1000)
                        + " segundos. Comandos: guess, more, next.",
                "timeLimitMs", duracionMs,
                "target", Game.OBJETIVO,
                "leaderboard", marcador.lista(10))));
        return true;
    }

    private void nuevaPartida() throws IOException {
        juego = new Game(duracionMs);
        estado = Estado.JUGANDO;
        log("nueva partida; primer personaje: " + juego.getActual().nombre);
        enviarRonda();
    }

    private boolean adivinar(Map<String, Object> p) throws IOException {
        Object a = p.get("answer");
        if (!(a instanceof String) || ((String) a).trim().isEmpty()) {
            enviar(Protocol.error(Protocol.E_MISSING_FIELD, "Falta el campo 'answer' (texto no vacío)."));
            return true;
        }
        String personajeAntes = juego.getActual().nombre;
        Game.Intento r = juego.adivinar((String) a);
        log("guess '" + a + "' (" + personajeAntes + ") -> " + (r.correcto ? "correcto +" + r.puntos : "incorrecto"));
        if (r.correcto) {
            enviar(Protocol.message(Protocol.RESULT, Protocol.payload(
                    "correct", true,
                    "message", "¡Correcto! Era " + r.personaje + ". +" + r.puntos + " puntos.",
                    "points", r.puntos,
                    "attempts", r.intentos,
                    "score", juego.getPuntaje(),
                    "solved", juego.getAcertados(),
                    "remainingMs", juego.msRestantes())));
            if (r.gano) {
                terminarPartida(true, "¡Adivinaste los " + Game.OBJETIVO + " personajes!");
            } else {
                enviarRonda();
            }
        } else {
            enviar(Protocol.message(Protocol.RESULT, Protocol.payload(
                    "correct", false,
                    "message", "Incorrecto. Intenta de nuevo o pide otra pista con 'more'.",
                    "points", 0,
                    "attempts", r.intentos,
                    "score", juego.getPuntaje(),
                    "solved", juego.getAcertados(),
                    "remainingMs", juego.msRestantes())));
        }
        return true;
    }

    private void enviarRonda() throws IOException {
        Personaje p = juego.getActual();
        enviar(Protocol.message(Protocol.ROUND, Protocol.payload(
                "image", imagenes.de(p),
                "clue", juego.textoPista(),
                "clueNumber", juego.getPistaActual(),
                "clueTotal", p.pistas.size(),
                "attempts", juego.getIntentos(),
                "solved", juego.getAcertados(),
                "target", Game.OBJETIVO,
                "score", juego.getPuntaje(),
                "remainingMs", juego.msRestantes())));
    }

    private void terminarPartida(boolean gano, String texto) throws IOException {
        juego.terminar();
        marcador.registrar(nombre, gano, juego.getPuntaje());
        log("fin de partida: " + (gano ? "VICTORIA" : "DERROTA") + " con " + juego.getPuntaje() + " puntos");
        enviar(Protocol.message(Protocol.GAME_OVER, Protocol.payload(
                "won", gano,
                "message", texto,
                "image", gano ? imagenes.victoria() : imagenes.derrota(),
                "score", juego.getPuntaje(),
                "solved", juego.getAcertados(),
                "leaderboard", marcador.lista(10))));
        estado = Estado.PREGUNTANDO;
        enviar(Protocol.message(Protocol.ASK_CONTINUE, Protocol.payload("message", "¿Deseas jugar otra partida?")));
    }

    // ------------------------------------------------------------------ E/S
    /** Lee una línea terminada en '\n' (máx. MAX_LINEA caracteres). Null = fin de flujo. */
    private String leerLinea() throws IOException {
        StringBuilder sb = new StringBuilder();
        boolean exceso = false;
        while (true) {
            int c = in.read();
            if (c < 0) {
                return sb.length() == 0 ? null : sb.toString();
            }
            if (c == '\n') {
                if (exceso) {
                    enviar(Protocol.error(Protocol.E_BAD_FORMAT, "Mensaje demasiado largo (máx. " + MAX_LINEA + ")."));
                    sb.setLength(0);
                    exceso = false;
                    continue;
                }
                return sb.toString();
            }
            if (sb.length() < MAX_LINEA) {
                sb.append((char) c);
            } else {
                exceso = true;
            }
        }
    }

    private synchronized void enviar(Map<String, Object> m) throws IOException {
        out.write(Json.stringify(m));
        out.write('\n');
        out.flush();
    }
}
