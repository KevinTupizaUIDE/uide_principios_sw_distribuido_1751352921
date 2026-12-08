package client;

import common.Protocol;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;

/**
 * ClientGui (TCP): interfaz gráfica del juego. Muestra la imagen (PicturePanel), la bitácora
 * (OutputPanel), el temporizador, el avance y los botones guess / more / next.
 *
 * Uso: ClientGui [host=localhost] [puerto=8080] [nombre]
 */
public class ClientGui extends JFrame {

    private final PicturePanel imagen = new PicturePanel();
    private final OutputPanel salida = new OutputPanel();
    private final JLabel pistaLabel = new JLabel("Presiona «Iniciar partida».");
    private final JLabel tiempoLabel = new JLabel("Tiempo: --");
    private final JLabel avanceLabel = new JLabel("Aciertos: 0/3   Puntos: 0");
    private final JTextField respuesta = new JTextField(22);
    private final JButton btnStart = new JButton("Iniciar partida");
    private final JButton btnGuess = new JButton("guess");
    private final JButton btnMore = new JButton("more");
    private final JButton btnNext = new JButton("next");
    private final JButton btnBoard = new JButton("Marcador");
    private final JButton btnQuit = new JButton("Salir");

    private final Connection conexion = new Connection();
    private final Timer reloj;
    private long vencimientoMs = 0;

    public ClientGui(String host, int puerto, String nombre) {
        super("Adivina el personaje - TCP (" + nombre + ")");
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                salir();
            }
        });

        pistaLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        tiempoLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        avanceLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));

        JPanel arriba = new JPanel(new GridLayout(3, 1, 0, 4));
        arriba.setBorder(new EmptyBorder(8, 10, 4, 10));
        arriba.add(tiempoLabel);
        arriba.add(avanceLabel);
        arriba.add(pistaLabel);

        JPanel entrada = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        entrada.add(new JLabel("Respuesta:"));
        entrada.add(respuesta);
        entrada.add(btnGuess);
        entrada.add(btnMore);
        entrada.add(btnNext);
        JPanel extra = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        extra.add(btnStart);
        extra.add(btnBoard);
        extra.add(btnQuit);
        JPanel abajo = new JPanel(new GridLayout(2, 1));
        abajo.add(entrada);
        abajo.add(extra);

        JPanel centro = new JPanel(new BorderLayout(0, 6));
        centro.add(imagen, BorderLayout.CENTER);
        centro.add(salida, BorderLayout.SOUTH);

        add(arriba, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);
        add(abajo, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(null);

        habilitarJuego(false);
        btnStart.setEnabled(false);

        btnStart.addActionListener(e -> {
            conexion.enviar(Protocol.START, Protocol.payload());
            btnStart.setEnabled(false);
        });
        ActionListenerGuess guess = new ActionListenerGuess();
        btnGuess.addActionListener(guess);
        respuesta.addActionListener(guess);
        btnMore.addActionListener(e -> conexion.enviar(Protocol.MORE, Protocol.payload()));
        btnNext.addActionListener(e -> conexion.enviar(Protocol.NEXT, Protocol.payload()));
        btnBoard.addActionListener(e -> conexion.enviar(Protocol.LEADERBOARD, Protocol.payload()));
        btnQuit.addActionListener(e -> salir());

        reloj = new Timer(200, e -> actualizarReloj());

        setVisible(true);
        conectar(host, puerto, nombre);
    }

    private class ActionListenerGuess implements java.awt.event.ActionListener {
        @Override
        public void actionPerformed(java.awt.event.ActionEvent e) {
            String t = respuesta.getText().trim();
            if (t.isEmpty()) {
                salida.println("Escribe el nombre del personaje antes de enviar.");
                return;
            }
            conexion.enviar(Protocol.GUESS, Protocol.payload("answer", t));
            respuesta.setText("");
        }
    }

    private void conectar(String host, int puerto, String nombre) {
        try {
            conexion.conectar(host, puerto, 5000);
        } catch (Exception ex) {
            salida.println("No se pudo conectar a " + host + ":" + puerto + " -> " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "No se pudo conectar a " + host + ":" + puerto + "\n" + ex.getMessage(),
                    "Error de conexión", JOptionPane.ERROR_MESSAGE);
            return;
        }
        salida.println("Conectado a " + host + ":" + puerto);
        conexion.escuchar(m -> SwingUtilities.invokeLater(() -> alRecibir(m)),
                motivo -> SwingUtilities.invokeLater(() -> alCerrar(motivo)));
        conexion.enviar(Protocol.JOIN, Protocol.payload("name", nombre));
    }

    // ------------------------------------------------------------ mensajes
    @SuppressWarnings("unchecked")
    private void alRecibir(Map<String, Object> msg) {
        String tipo = String.valueOf(msg.get("type"));
        Map<String, Object> p = Protocol.payloadOf(msg);
        switch (tipo) {
            case Protocol.WELCOME:
                salida.println(String.valueOf(p.get("message")));
                mostrarMarcador((List<Object>) p.get("leaderboard"));
                btnStart.setEnabled(true);
                break;
            case Protocol.ROUND:
                mostrarImagen(p.get("image"));
                pistaLabel.setText("<html>Pista " + p.get("clueNumber") + "/" + p.get("clueTotal") + ": "
                        + escapar(String.valueOf(p.get("clue"))) + "</html>");
                avanceLabel.setText("Aciertos: " + p.get("solved") + "/" + p.get("target") + "   Puntos: " + p.get("score")
                        + "   Intentos: " + p.get("attempts"));
                iniciarReloj(((Number) p.get("remainingMs")).longValue());
                habilitarJuego(true);
                respuesta.requestFocusInWindow();
                break;
            case Protocol.RESULT:
                salida.println(String.valueOf(p.get("message")));
                iniciarReloj(((Number) p.get("remainingMs")).longValue());
                break;
            case Protocol.GAME_OVER:
                reloj.stop();
                habilitarJuego(false);
                mostrarImagen(p.get("image"));
                boolean gano = Boolean.TRUE.equals(p.get("won"));
                salida.println((gano ? "*** VICTORIA *** " : "*** DERROTA *** ") + p.get("message")
                        + "  Puntaje de la partida: " + p.get("score"));
                pistaLabel.setText(gano ? "¡Felicitaciones!" : "Se acabó el tiempo.");
                tiempoLabel.setText(gano ? "Ganaste" : "Perdiste");
                mostrarMarcador((List<Object>) p.get("leaderboard"));
                break;
            case Protocol.ASK_CONTINUE:
                int r = JOptionPane.showConfirmDialog(this, String.valueOf(p.get("message")), "Fin de la partida",
                        JOptionPane.YES_NO_OPTION);
                conexion.enviar(Protocol.PLAY_AGAIN, Protocol.payload("continue", r == JOptionPane.YES_OPTION));
                break;
            case Protocol.LEADERBOARD:
                mostrarMarcador((List<Object>) p.get("leaderboard"));
                break;
            case Protocol.BYE:
                salida.println(String.valueOf(p.get("message")));
                break;
            case Protocol.ERROR:
                salida.println("ERROR [" + p.get("code") + "]: " + p.get("message"));
                break;
            default:
                salida.println("Mensaje desconocido del servidor: " + tipo);
        }
    }

    private void alCerrar(String motivo) {
        reloj.stop();
        habilitarJuego(false);
        btnStart.setEnabled(false);
        btnBoard.setEnabled(false);
        salida.println(motivo);
        pistaLabel.setText("Desconectado.");
    }

    @SuppressWarnings("unchecked")
    private void mostrarMarcador(List<Object> lista) {
        salida.println("---------- MARCADOR ----------");
        if (lista == null || lista.isEmpty()) {
            salida.println("(aún no hay jugadores registrados)");
        } else {
            salida.println(String.format("%-3s %-20s %6s %5s %6s", "#", "Jugador", "Puntos", "Gan.", "Part."));
            for (Object o : lista) {
                Map<String, Object> e = (Map<String, Object>) o;
                salida.println(String.format("%-3s %-20s %6s %5s %6s", e.get("rank"), e.get("name"), e.get("total"),
                        e.get("wins"), e.get("games")));
            }
        }
        salida.println("------------------------------");
    }

    private void mostrarImagen(Object b64) {
        try {
            byte[] datos = Base64.getDecoder().decode(String.valueOf(b64));
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(datos));
            imagen.setImagen(img);
        } catch (Exception e) {
            imagen.setImagen(null);
            salida.println("No se pudo decodificar la imagen recibida.");
        }
    }

    private void habilitarJuego(boolean on) {
        btnGuess.setEnabled(on);
        btnMore.setEnabled(on);
        btnNext.setEnabled(on);
        respuesta.setEnabled(on);
    }

    private void iniciarReloj(long restanteMs) {
        vencimientoMs = System.currentTimeMillis() + restanteMs;
        actualizarReloj();
        if (!reloj.isRunning()) {
            reloj.start();
        }
    }

    private void actualizarReloj() {
        long r = Math.max(0, vencimientoMs - System.currentTimeMillis());
        long s = (r + 999) / 1000;
        tiempoLabel.setText(String.format("Tiempo: %d:%02d", s / 60, s % 60));
        tiempoLabel.setForeground(s <= 10 ? Color.RED : Color.BLACK);
    }

    private static String escapar(String t) {
        return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void salir() {
        conexion.enviar(Protocol.QUIT, Protocol.payload());
        conexion.cerrar();
        dispose();
        System.exit(0);
    }

    public static void main(String[] args) {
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
        final int p = puerto;
        String nombre = args.length > 2 && !args[2].trim().isEmpty() ? args[2].trim() : null;
        final String nm = nombre != null ? nombre : JOptionPane.showInputDialog(null, "Ingresa tu nombre de jugador:",
                "Adivina el personaje", JOptionPane.QUESTION_MESSAGE);
        if (nm == null || nm.trim().isEmpty()) {
            System.out.println("Se necesita un nombre para jugar.");
            System.exit(1);
        }
        SwingUtilities.invokeLater(() -> new ClientGui(host, p, nm.trim()));
    }
}
