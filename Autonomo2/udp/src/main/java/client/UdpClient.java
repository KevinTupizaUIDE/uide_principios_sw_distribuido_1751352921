package client;

import common.Json;
import common.Protocol;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * UdpClient: cliente de la version UDP. Envia el nombre y muestra la imagen recibida.
 * Con entorno grafico abre una ventana; sin entorno grafico trabaja por consola y guarda la imagen.
 *
 * Uso: UdpClient [host=localhost] [puerto=8080] [nombre]
 */
public class UdpClient extends JFrame {

    private static final int TIMEOUT_MS = 3000;
    private static final int REINTENTOS = 3;

    private final String host;
    private final int puerto;
    private final PicturePanel imagen = new PicturePanel();
    private final OutputPanel salida = new OutputPanel();
    private final JTextField campoNombre = new JTextField(16);
    private final JButton enviar = new JButton("Enviar nombre");

    public UdpClient(String host, int puerto, String nombreInicial) {
        super("Cliente UDP - " + host + ":" + puerto);
        this.host = host;
        this.puerto = puerto;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel arriba = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        arriba.add(new JLabel("Nombre:"));
        arriba.add(campoNombre);
        arriba.add(enviar);
        add(arriba, BorderLayout.NORTH);
        add(imagen, BorderLayout.CENTER);
        add(salida, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(null);
        campoNombre.setText(nombreInicial);
        enviar.addActionListener(e -> solicitar());
        campoNombre.addActionListener(e -> solicitar());
        setVisible(true);
        salida.println("Servidor UDP: " + host + ":" + puerto);
    }

    private void solicitar() {
        final String nombre = campoNombre.getText().trim();
        enviar.setEnabled(false);
        new Thread(() -> {
            try {
                Map<String, Object> r = intercambiar(host, puerto, nombre, s -> salida.println(s));
                SwingUtilities.invokeLater(() -> mostrar(r));
            } catch (Exception ex) {
                salida.println("Error: " + ex.getMessage());
            } finally {
                SwingUtilities.invokeLater(() -> enviar.setEnabled(true));
            }
        }).start();
    }

    private void mostrar(Map<String, Object> r) {
        Map<String, Object> p = Protocol.payloadOf(r);
        if (Protocol.IMAGE.equals(r.get("type"))) {
            salida.println(String.valueOf(p.get("message")) + " (" + p.get("file") + ")");
            try {
                BufferedImage img = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(String.valueOf(p.get("image")))));
                imagen.setImagen(img);
            } catch (Exception e) {
                salida.println("No se pudo decodificar la imagen.");
            }
        } else {
            salida.println("ERROR [" + p.get("code") + "]: " + p.get("message"));
        }
    }

    /** Envia el nombre y espera la respuesta (con reintentos ante perdida de datagramas). */
    static Map<String, Object> intercambiar(String host, int puerto, String nombre,
                                            java.util.function.Consumer<String> log) throws Exception {
        byte[] datos = Json.stringify(Protocol.message(Protocol.NAME, Protocol.payload("name", nombre)))
                .getBytes(StandardCharsets.UTF_8);
        InetAddress ip = InetAddress.getByName(host);
        try (DatagramSocket s = new DatagramSocket()) {
            s.setSoTimeout(TIMEOUT_MS);
            for (int intento = 1; intento <= REINTENTOS; intento++) {
                log.accept("Enviando datagrama (intento " + intento + "/" + REINTENTOS + "): " + new String(datos, StandardCharsets.UTF_8));
                s.send(new DatagramPacket(datos, datos.length, ip, puerto));
                byte[] buf = new byte[Protocol.MAX_DATAGRAMA];
                DatagramPacket in = new DatagramPacket(buf, buf.length);
                try {
                    s.receive(in);
                } catch (SocketTimeoutException t) {
                    log.accept("Sin respuesta en " + TIMEOUT_MS / 1000 + " s.");
                    continue;
                }
                return Json.parseObject(new String(in.getData(), 0, in.getLength(), StandardCharsets.UTF_8));
            }
        }
        throw new java.io.IOException("El servidor no respondió tras " + REINTENTOS + " intentos.");
    }

    public static void main(String[] args) throws Exception {
        String host = args.length > 0 ? args[0] : "localhost";
        int puerto = 8080;
        if (args.length > 1) {
            try {
                puerto = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.out.println("El puerto debe ser un número entero.");
                System.exit(2);
            }
        }
        String nombre = args.length > 2 ? args[2].trim() : "";
        if (GraphicsEnvironment.isHeadless()) {
            if (nombre.isEmpty()) {
                System.out.print("Nombre: ");
                nombre = new java.io.BufferedReader(new java.io.InputStreamReader(System.in)).readLine();
            }
            Map<String, Object> r = intercambiar(host, puerto, nombre, System.out::println);
            Map<String, Object> p = Protocol.payloadOf(r);
            if (Protocol.IMAGE.equals(r.get("type"))) {
                String archivo = "recibida_" + p.get("file");
                Files.write(Paths.get(archivo), Base64.getDecoder().decode(String.valueOf(p.get("image"))));
                System.out.println(p.get("message") + " Imagen guardada en " + archivo);
            } else {
                System.out.println("ERROR [" + p.get("code") + "]: " + p.get("message"));
            }
            return;
        }
        final int pt = puerto;
        final String nm = nombre;
        SwingUtilities.invokeLater(() -> new UdpClient(host, pt, nm));
    }
}
