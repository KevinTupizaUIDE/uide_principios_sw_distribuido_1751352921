package server;

import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Server (TCP): acepta clientes de forma indefinida; cada uno se atiende en su propio hilo.
 *
 * Uso: Server [puerto=8080] [dirImagenes=../img] [archivoMarcador=leaderboard.json] [segundos=60]
 */
public class Server {

    public static void main(String[] args) throws Exception {
        int puerto = 8080;
        String dirImg = "../img";
        String archivoMarcador = "leaderboard.json";
        int segundos = 60;
        try {
            if (args.length > 0) {
                puerto = Integer.parseInt(args[0]);
            }
            if (args.length > 1) {
                dirImg = args[1];
            }
            if (args.length > 2) {
                archivoMarcador = args[2];
            }
            if (args.length > 3) {
                segundos = Integer.parseInt(args[3]);
            }
        } catch (NumberFormatException e) {
            System.out.println("Uso: Server [puerto] [dirImagenes] [archivoMarcador] [segundos]  (puerto y segundos deben ser enteros)");
            System.exit(2);
        }

        ImagenesJuego imagenes = new ImagenesJuego(dirImg);
        ScoreBoard marcador = new ScoreBoard(archivoMarcador);
        ExecutorService pool = Executors.newCachedThreadPool();

        try (ServerSocket servidor = new ServerSocket(puerto)) {
            System.out.println("Servidor TCP listo en el puerto " + puerto + " (tiempo por partida: " + segundos + " s)");
            while (true) {
                Socket s = servidor.accept();
                pool.execute(new ClientHandler(s, imagenes, marcador, segundos * 1000L));
            }
        }
    }
}
