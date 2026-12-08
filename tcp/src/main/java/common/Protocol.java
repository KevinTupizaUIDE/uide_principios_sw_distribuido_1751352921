package common;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Protocol: tipos de mensaje y utilidades del protocolo JSON.
 *
 * Todo mensaje es un objeto JSON en una sola linea (terminada en '\n'):
 *   {"type": "<tipo>", "payload": { ... }}
 */
public final class Protocol {

    // ---- Cliente -> Servidor
    public static final String JOIN = "join";
    public static final String START = "start";
    public static final String GUESS = "guess";
    public static final String MORE = "more";
    public static final String NEXT = "next";
    public static final String PLAY_AGAIN = "play_again";
    public static final String LEADERBOARD = "leaderboard";
    public static final String QUIT = "quit";

    // ---- Servidor -> Cliente
    public static final String WELCOME = "welcome";
    public static final String ROUND = "round";
    public static final String RESULT = "result";
    public static final String GAME_OVER = "game_over";
    public static final String ASK_CONTINUE = "ask_continue";
    public static final String BYE = "bye";
    public static final String ERROR = "error";
    // (LEADERBOARD tambien se usa como tipo de respuesta del servidor)

    // ---- Codigos de error
    public static final String E_BAD_FORMAT = "BAD_FORMAT";
    public static final String E_UNKNOWN_TYPE = "UNKNOWN_TYPE";
    public static final String E_MISSING_FIELD = "MISSING_FIELD";
    public static final String E_INVALID_STATE = "INVALID_STATE";
    public static final String E_INVALID_NAME = "INVALID_NAME";
    public static final String E_NO_MORE_CLUES = "NO_MORE_CLUES";
    public static final String E_NO_CHARACTERS = "NO_CHARACTERS";
    public static final String E_INTERNAL = "INTERNAL";

    private Protocol() {
    }

    /** Construye un mensaje {type, payload}. */
    public static Map<String, Object> message(String type, Map<String, Object> payload) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type);
        m.put("payload", payload == null ? new LinkedHashMap<String, Object>() : payload);
        return m;
    }

    /** Construye un payload a partir de pares clave, valor, clave, valor... */
    public static Map<String, Object> payload(Object... kv) {
        Map<String, Object> p = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            p.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return p;
    }

    /** Mensaje de error estandar. */
    public static Map<String, Object> error(String code, String text) {
        return message(ERROR, payload("code", code, "message", text));
    }

    /** Obtiene el payload de un mensaje (objeto vacio si no existe). */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> payloadOf(Map<String, Object> msg) {
        Object p = msg.get("payload");
        if (p instanceof Map) {
            return (Map<String, Object>) p;
        }
        return new LinkedHashMap<>();
    }
}
