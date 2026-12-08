package server;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;

/**
 * Personaje: personaje de pelicula con 4 pistas, una imagen y los nombres aceptados como respuesta.
 */
public final class Personaje {
    public final String id;
    public final String nombre;
    public final String pelicula;
    public final List<String> alias;
    public final List<String> pistas;
    public final String archivoImagen;

    public Personaje(String id, String nombre, String pelicula, String[] alias, String[] pistas) {
        if (pistas.length != 4) {
            throw new IllegalArgumentException("cada personaje debe tener 4 pistas: " + nombre);
        }
        this.id = id;
        this.nombre = nombre;
        this.pelicula = pelicula;
        this.alias = Arrays.asList(alias);
        this.pistas = Arrays.asList(pistas);
        this.archivoImagen = id + ".jpg";
    }

    /** Normaliza texto: minusculas, sin tildes ni signos, espacios simples. */
    public static String normalizar(String t) {
        if (t == null) {
            return "";
        }
        String n = Normalizer.normalize(t, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        n = n.toLowerCase().replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
        return n;
    }

    /** Indica si la respuesta corresponde a este personaje. */
    public boolean coincide(String respuesta) {
        String r = normalizar(respuesta);
        if (r.isEmpty()) {
            return false;
        }
        if (r.equals(normalizar(nombre))) {
            return true;
        }
        for (String a : alias) {
            if (r.equals(normalizar(a))) {
                return true;
            }
        }
        return false;
    }
}
