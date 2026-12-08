package server;

import common.Json;
import common.Protocol;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.Map;

/**
 * UdpServer: version reducida del juego. Recibe un datagrama JSON con el nombre del jugador
 * y responde con un datagrama JSON que incluye una imagen (Base64) asociada a ese nombre.
 *
 * Uso: UdpServer [puerto=8080] [dirImagenes=../img]
 */
public class UdpServer {

    /** Personajes disponibles (archivos .jpg del directorio img/). */
    private static final String[] IMAGENES = {"vader", "yoda", "sparrow", "gandalf", "simba", "woody",
        "shrek", "hermione", "neo", "indiana"};

    public static void main(String[] args) throws Exception {
        int puerto = 8080;
        String dirImg = "../img";
        try {
            if (args.length > 0) {
                puerto = Integer.parseInt(args[0]);
            }
            if (args.length > 1) {
                dirImg = args[1];
            }
        } catch (NumberFormatException e) {
            System.out.println("Uso: UdpServer [puerto] [dirImagenes]  (el puerto debe ser entero)");
            System.exit(2);
        }

        String[] b64 = new String[IMAGENES.length];
        for (int i = 0; i < IMAGENES.length; i++) {
            Path f = Paths.get(dirImg, IMAGENES[i] + ".jpg");
            if (!Files.isRegularFile(f)) {
                System.out.println("Falta la imagen: " + f.toAbsolutePath() + " (use -Pimg=<ruta>)");
                System.exit(3);
            }
            b64[i] = Base64.getEncoder().encodeToString(Files.readAllBytes(f));
        }
        System.out.println("[imagenes] " + IMAGENES.length + " imagenes cargadas desde " + Paths.get(dirImg).toAbsolutePath());

        try (DatagramSocket socket = new DatagramSocket(puerto)) {
            System.out.println("Servidor UDP listo en el puerto " + puerto);
            byte[] buffer = new byte[Protocol.MAX_DATAGRAMA];
            while (true) {
                DatagramPacket entrada = new DatagramPacket(buffer, buffer.length);
                socket.receive(entrada);
                String texto = new String(entrada.getData(), 0, entrada.getLength(), StandardCharsets.UTF_8);
                String origen = entrada.getAddress().getHostAddress() + ":" + entrada.getPort();
                Map<String, Object> respuesta = procesar(texto, origen, b64);
                enviar(socket, respuesta, entrada.getAddress(), entrada.getPort());
            }
        }
    }

    private static Map<String, Object> procesar(String texto, String origen, String[] b64) {
        Map<String, Object> msg;
        try {
            msg = Json.parseObject(texto);
        } catch (Json.JsonException e) {
            System.out.println("[" + origen + "] JSON inválido: " + e.getMessage());
            return Protocol.error(Protocol.E_BAD_FORMAT, "El datagrama no es JSON válido: " + e.getMessage());
        }
        Object tipo = msg.get("type");
        if (!(tipo instanceof String)) {
            return Protocol.error(Protocol.E_MISSING_FIELD, "Falta el campo 'type' (cadena).");
        }
        if (!Protocol.NAME.equals(tipo)) {
            return Protocol.error(Protocol.E_UNKNOWN_TYPE, "Tipo de mensaje desconocido: '" + tipo + "'.");
        }
        Object n = Protocol.payloadOf(msg).get("name");
        if (!(n instanceof String)) {
            return Protocol.error(Protocol.E_MISSING_FIELD, "Falta el campo 'name' en el payload.");
        }
        String nombre = ((String) n).trim();
        if (nombre.isEmpty() || nombre.length() > 20 || nombre.matches(".*\\p{Cntrl}.*")) {
            return Protocol.error(Protocol.E_INVALID_NAME, "El nombre debe tener entre 1 y 20 caracteres.");
        }
        // la imagen depende del nombre: mismo nombre => misma imagen
        int idx = Math.floorMod(nombre.toLowerCase().hashCode(), IMAGENES.length);
        System.out.println("[" + origen + "] nombre '" + nombre + "' -> imagen " + IMAGENES[idx] + ".jpg");
        return Protocol.message(Protocol.IMAGE, Protocol.payload(
                "name", nombre,
                "message", "Hola " + nombre + ", esta es tu imagen.",
                "file", IMAGENES[idx] + ".jpg",
                "image", b64[idx]));
    }

    private static void enviar(DatagramSocket s, Map<String, Object> m, InetAddress ip, int puerto) throws Exception {
        byte[] datos = Json.stringify(m).getBytes(StandardCharsets.UTF_8);
        if (datos.length > Protocol.MAX_DATAGRAMA) {
            datos = Json.stringify(Protocol.error(Protocol.E_TOO_LARGE, "La respuesta excede el tamaño de un datagrama UDP."))
                    .getBytes(StandardCharsets.UTF_8);
        }
        s.send(new DatagramPacket(datos, datos.length, ip, puerto));
    }
}
