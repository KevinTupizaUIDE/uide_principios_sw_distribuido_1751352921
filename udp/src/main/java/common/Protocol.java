package common;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Protocol: tipos de mensaje y utilidades del protocolo JSON.
 *
 * Cada datagrama UDP contiene un objeto JSON:
 *   {"type": "<tipo>", "payload": { ... }}
 */
public final class Protocol {

    // ---- Cliente -> Servidor (datagrama)
    public static final String NAME = "name";

    // ---- Servidor -> Cliente (datagrama)
    public static final String IMAGE = "image";
    public static final String ERROR = "error";

    /** Tamano maximo de un datagrama UDP util (bytes). */
    public static final int MAX_DATAGRAMA = 65507;

    // ---- Codigos de error
    public static final String E_BAD_FORMAT = "BAD_FORMAT";
    public static final String E_UNKNOWN_TYPE = "UNKNOWN_TYPE";
    public static final String E_MISSING_FIELD = "MISSING_FIELD";
    public static final String E_INVALID_NAME = "INVALID_NAME";
    public static final String E_TOO_LARGE = "DATAGRAM_TOO_LARGE";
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
