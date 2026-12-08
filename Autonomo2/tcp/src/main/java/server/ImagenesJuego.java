package server;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * ImagenesJuego: carga en memoria las imagenes del directorio img/ y las entrega en Base64.
 */
public class ImagenesJuego {

    private final Map<String, String> base64 = new HashMap<>();

    public ImagenesJuego(String directorio) throws IOException {
        Path dir = Paths.get(directorio);
        if (!Files.isDirectory(dir)) {
            throw new IOException("No existe el directorio de imagenes: " + dir.toAbsolutePath()
                    + " (use -Pimg=<ruta>)");
        }
        for (Personaje p : Catalogo.PERSONAJES) {
            cargar(dir, p.archivoImagen);
        }
        cargar(dir, "win.jpg");
        cargar(dir, "lose.jpg");
        System.out.println("[imagenes] " + base64.size() + " imagenes cargadas desde " + dir.toAbsolutePath());
    }

    private void cargar(Path dir, String nombre) throws IOException {
        Path f = dir.resolve(nombre);
        if (!Files.isRegularFile(f)) {
            throw new IOException("Falta la imagen: " + f.toAbsolutePath());
        }
        base64.put(nombre, Base64.getEncoder().encodeToString(Files.readAllBytes(f)));
    }

    public String de(Personaje p) {
        return base64.get(p.archivoImagen);
    }

    public String victoria() {
        return base64.get("win.jpg");
    }

    public String derrota() {
        return base64.get("lose.jpg");
    }
}
