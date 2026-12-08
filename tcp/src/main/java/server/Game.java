package server;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Game: logica de UNA partida (sin red). El jugador debe adivinar 3 personajes distintos
 * dentro del tiempo limite.
 *
 * Puntos por personaje segun intentos (envios de "guess") hasta acertar:
 *   1er intento = 10, 2do = 7, 3ro = 4, 4to o mas = 1.
 */
public class Game {

    public static final int OBJETIVO = 3;

    private final Random rnd = new Random();
    private final long duracionMs;
    private final long inicioNs = System.nanoTime();
    private final Set<String> acertados = new HashSet<>();

    private Personaje actual;
    private int pistaActual = 1;   // cantidad de pistas reveladas del personaje actual
    private int intentos = 0;      // intentos del personaje actual
    private int puntaje = 0;
    private boolean terminado = false;

    public Game(long duracionMs) {
        this.duracionMs = duracionMs;
        elegirNuevo(null);
    }

    /** Resultado de un intento. */
    public static final class Intento {
        public final boolean correcto;
        public final int puntos;
        public final int intentos;
        public final String personaje; // solo si es correcto
        public final boolean gano;

        Intento(boolean correcto, int puntos, int intentos, String personaje, boolean gano) {
            this.correcto = correcto;
            this.puntos = puntos;
            this.intentos = intentos;
            this.personaje = personaje;
            this.gano = gano;
        }
    }

    public long msRestantes() {
        long transcurrido = (System.nanoTime() - inicioNs) / 1_000_000L;
        return Math.max(0L, duracionMs - transcurrido);
    }

    public boolean expiro() {
        return msRestantes() <= 0;
    }

    public Personaje getActual() {
        return actual;
    }

    public int getPistaActual() {
        return pistaActual;
    }

    public String textoPista() {
        return actual.pistas.get(pistaActual - 1);
    }

    public int getIntentos() {
        return intentos;
    }

    public int getPuntaje() {
        return puntaje;
    }

    public int getAcertados() {
        return acertados.size();
    }

    public boolean isTerminado() {
        return terminado;
    }

    public void terminar() {
        terminado = true;
    }

    /** Procesa una respuesta. */
    public Intento adivinar(String respuesta) {
        intentos++;
        if (actual.coincide(respuesta)) {
            int pts = Math.max(1, 10 - 3 * (intentos - 1));
            puntaje += pts;
            acertados.add(actual.id);
            String nombre = actual.nombre;
            int usados = intentos;
            boolean gano = acertados.size() >= OBJETIVO;
            if (!gano) {
                elegirNuevo(actual);
            }
            return new Intento(true, pts, usados, nombre, gano);
        }
        return new Intento(false, 0, intentos, null, false);
    }

    /** Revela otra pista del mismo personaje. Devuelve false si ya no hay mas. */
    public boolean masPistas() {
        if (pistaActual >= actual.pistas.size()) {
            return false;
        }
        pistaActual++;
        return true;
    }

    /** Salta a otro personaje (no suma puntos). */
    public void siguiente() {
        elegirNuevo(actual);
    }

    private void elegirNuevo(Personaje excluir) {
        List<Personaje> candidatos = new ArrayList<>();
        for (Personaje p : Catalogo.PERSONAJES) {
            if (!acertados.contains(p.id) && p != excluir) {
                candidatos.add(p);
            }
        }
        if (candidatos.isEmpty()) {
            candidatos.add(excluir != null ? excluir : Catalogo.PERSONAJES.get(0));
        }
        actual = candidatos.get(rnd.nextInt(candidatos.size()));
        pistaActual = 1;
        intentos = 0;
    }
}
