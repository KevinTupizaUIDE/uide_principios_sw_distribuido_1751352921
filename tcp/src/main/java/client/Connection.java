package client;

import common.Json;
import common.Protocol;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Connection: conexion TCP del cliente. Un hilo lector entrega cada mensaje JSON recibido
 * al "oyente"; el envio es sincronizado.
 */
public class Connection {

    private final Socket sock = new Socket();
    private BufferedReader in;
    private BufferedWriter out;

    public void conectar(String host, int puerto, int timeoutMs) throws IOException {
        sock.connect(new InetSocketAddress(host, puerto), timeoutMs);
        in = new BufferedReader(new InputStreamReader(sock.getInputStream(), StandardCharsets.UTF_8));
        out = new BufferedWriter(new OutputStreamWriter(sock.getOutputStream(), StandardCharsets.UTF_8));
    }

    /** Inicia el hilo lector. onMensaje recibe cada mensaje; onCierre se llama al terminar. */
    public void escuchar(Consumer<Map<String, Object>> onMensaje, Consumer<String> onCierre) {
        Thread t = new Thread(() -> {
            String motivo = "El servidor cerró la conexión.";
            try {
                String linea;
                while ((linea = in.readLine()) != null) {
                    if (linea.trim().isEmpty()) {
                        continue;
                    }
                    try {
                        onMensaje.accept(Json.parseObject(linea));
                    } catch (Json.JsonException e) {
                        System.err.println("Mensaje inválido del servidor: " + e.getMessage());
                    }
                }
            } catch (IOException e) {
                motivo = "Conexión perdida: " + e.getMessage();
            }
            onCierre.accept(motivo);
        }, "lector-red");
        t.setDaemon(true);
        t.start();
    }

    public synchronized void enviar(String tipo, Map<String, Object> payload) {
        try {
            out.write(Json.stringify(Protocol.message(tipo, payload)));
            out.write('\n');
            out.flush();
        } catch (IOException e) {
            System.err.println("No se pudo enviar: " + e.getMessage());
        }
    }

    public void cerrar() {
        try {
            sock.close();
        } catch (IOException ignore) {
            // nada
        }
    }
}
