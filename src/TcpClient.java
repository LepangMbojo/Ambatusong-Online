
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class TcpClient {

    private static TcpClient instance;

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;

    private Thread listenerThread;
    private volatile boolean listening = false;

    private final LinkedBlockingQueue<String> responseQueue =
            new LinkedBlockingQueue<>();

    private final CopyOnWriteArrayList<Consumer<String>> listeners =
            new CopyOnWriteArrayList<>();

    private TcpClient() {
    }

    public static synchronized TcpClient getInstance() {
        if (instance == null) {
            instance = new TcpClient();
        }
        return instance;
    }

    public synchronized boolean connect(String host, int port)
            throws IOException {

        if (isConnected()) {
            return true;
        }

        socket = new Socket(host, port);

        reader = new BufferedReader(
                new InputStreamReader(
                        socket.getInputStream(),
                        StandardCharsets.UTF_8
                )
        );

        writer = new PrintWriter(
                socket.getOutputStream(),
                true,
                StandardCharsets.UTF_8
        );

        String welcome = reader.readLine();

        if (welcome == null) {
            disconnect();
            throw new IOException("Server tidak memberikan respons.");
        }

        System.out.println("[SERVER] " + welcome);

        responseQueue.clear();

        listening = true;

        listenerThread = new Thread(
                this::listenToServer,
                "TCP-Listener"
        );

        listenerThread.setDaemon(true);
        listenerThread.start();

        return true;
    }

    private void listenToServer() {

        try {
            String message;

            while (listening &&
                    (message = reader.readLine()) != null) {

                System.out.println(
                        "[TCP CLIENT] Menerima: [" + message + "]"
                );

               if (message.startsWith("ROOM_UPDATE|")
                    || message.startsWith("START_GAME|")
                    || message.startsWith("START_GAME_FAILED|")) {

                for (Consumer<String> listener : listeners) {
                    listener.accept(message);
                }

            } else {
                responseQueue.offer(message);
            }
            }

        } catch (IOException e) {

            if (listening) {
                System.out.println(
                        "[TCP] Koneksi terputus: " + e.getMessage()
                );
            }

        } finally {
            listening = false;
        }
    }

    public synchronized String sendAndReceive(String message)
            throws IOException {

        if (!isConnected() || !listening) {
            throw new IOException("Belum terhubung ke server.");
        }

        writer.println(message);

        if (writer.checkError()) {
            throw new IOException("Gagal mengirim pesan ke server.");
        }

        try {

            String response = responseQueue.poll(
                    15,
                    TimeUnit.SECONDS
            );

            if (response == null) {
                throw new IOException(
                        "Server tidak memberikan respons dalam 15 detik."
                );
            }

            return response;

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IOException(
                    "Menunggu respons server dibatalkan."
            );
        }
    }

    public void addMessageListener(Consumer<String> listener) {
        listeners.add(listener);
    }

    public void removeMessageListener(Consumer<String> listener) {
        listeners.remove(listener);
    }

    public synchronized boolean isConnected() {

        return socket != null
                && socket.isConnected()
                && !socket.isClosed();
    }

    public synchronized void disconnect() {

        listening = false;

        try {
            if (writer != null && isConnected()) {
                writer.println("LOGOUT");
            }

            if (socket != null) {
                socket.close();
            }

        } catch (IOException ignored) {

        } finally {

            socket = null;
            reader = null;
            writer = null;

            responseQueue.clear();
        }
    }

    public synchronized void sendMessage(String message)
        throws IOException {

    if (!isConnected() || !listening) {
        throw new IOException("Belum terhubung ke server.");
    }

    writer.println(message);

    if (writer.checkError()) {
        throw new IOException("Gagal mengirim pesan ke server.");
    }
}
}
