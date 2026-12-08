package server;

import common.Json;
import common.Protocol;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ScoreBoard: marcador (leaderboard) en memoria y persistente en un archivo JSON.
 */
public class ScoreBoard {

    /** Fila del marcador. */
    static final class Entrada {
        String nombre;
        long victorias;
        long partidas;
        long mejorPuntaje;
        long puntosTotales;
    }

    private final Map<String, Entrada> datos = new LinkedHashMap<>();
    private final Path archivo;

    public ScoreBoard(String ruta) {
        this.archivo = ruta == null || ruta.isEmpty() ? null : Paths.get(ruta);
        cargar();
    }

    @SuppressWarnings("unchecked")
    private void cargar() {
        if (archivo == null || !Files.exists(archivo)) {
            return;
        }
        try {
            String txt = new String(Files.readAllBytes(archivo), StandardCharsets.UTF_8);
            Object o = Json.parse(txt);
            if (o instanceof List) {
                for (Object x : (List<Object>) o) {
                    Map<String, Object> m = (Map<String, Object>) x;
                    Entrada e = new Entrada();
                    e.nombre = String.valueOf(m.get("name"));
                    e.victorias = num(m.get("wins"));
                    e.partidas = num(m.get("games"));
                    e.mejorPuntaje = num(m.get("best"));
                    e.puntosTotales = num(m.get("total"));
                    datos.put(e.nombre.toLowerCase(), e);
                }
            }
            System.out.println("[marcador] cargado " + datos.size() + " jugador(es) desde " + archivo);
        } catch (Exception ex) {
            System.out.println("[marcador] no se pudo leer " + archivo + ": " + ex.getMessage() + " (se inicia vacio)");
            datos.clear();
        }
    }

    private static long num(Object o) {
        return o instanceof Number ? ((Number) o).longValue() : 0L;
    }

    /** Registra el resultado de una partida y guarda el archivo. */
    public synchronized void registrar(String nombre, boolean gano, int puntaje) {
        Entrada e = datos.computeIfAbsent(nombre.toLowerCase(), k -> {
            Entrada n = new Entrada();
            n.nombre = nombre;
            return n;
        });
        e.partidas++;
        if (gano) {
            e.victorias++;
        }
        e.puntosTotales += puntaje;
        e.mejorPuntaje = Math.max(e.mejorPuntaje, puntaje);
        guardar();
    }

    /** Escribe el marcador completo en disco (archivo temporal + reemplazo). */
    private void guardar() {
        if (archivo == null) {
            return;
        }
        try {
            Path tmp = Paths.get(archivo.toString() + ".tmp");
            Files.write(tmp, Json.stringify(lista(Integer.MAX_VALUE)).getBytes(StandardCharsets.UTF_8));
            Files.move(tmp, archivo, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            System.out.println("[marcador] no se pudo guardar: " + ex.getMessage());
        }
    }

    /** Lista ordenada (puntos totales, luego victorias) lista para enviar en JSON. */
    public synchronized List<Map<String, Object>> lista(int max) {
        List<Entrada> l = new ArrayList<>(datos.values());
        l.sort(Comparator.<Entrada>comparingLong(e -> -e.puntosTotales)
                .thenComparingLong(e -> -e.victorias)
                .thenComparing(e -> e.nombre.toLowerCase()));
        List<Map<String, Object>> out = new ArrayList<>();
        int pos = 1;
        for (Entrada e : l) {
            if (pos > max) {
                break;
            }
            out.add(Protocol.payload("rank", pos++, "name", e.nombre, "wins", e.victorias,
                    "games", e.partidas, "best", e.mejorPuntaje, "total", e.puntosTotales));
        }
        return out;
    }
}
