package ambatusong.network;

import ambatusong.config.AppConfig;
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

/**
 * Koneksi TCP ke server.
 * Pesan push (lihat {@link Protocol#isPush}) dikirim ke listener,
 * pesan lain dianggap balasan untuk {@link #sendAndReceive}.
 */
public class TcpClient {

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;

    private Thread listenerThread;
    private volatile boolean listening = false;

    private final LinkedBlockingQueue<String> responseQueue =
            new LinkedBlockingQueue<>();

    private final CopyOnWriteArrayList<Consumer<String>> listeners =
            new CopyOnWriteArrayList<>();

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

        listenerThread = new Thread(this::listenToServer, "TCP-Listener");
        listenerThread.setDaemon(true);
        listenerThread.start();

        return true;
    }

    private void listenToServer() {
        try {
            String message;

            while (listening && (message = reader.readLine()) != null) {

                System.out.println("[TCP CLIENT] Menerima: [" + message + "]");

                if (Protocol.isPush(message)) {
                    for (Consumer<String> listener : listeners) {
                        listener.accept(message);
                    }
                } else {
                    responseQueue.offer(message);
                }
            }

        } catch (IOException e) {
            if (listening) {
                System.out.println("[TCP] Koneksi terputus: " + e.getMessage());
            }
        } finally {
            listening = false;
        }
    }

    /** Mengirim request lalu menunggu satu baris balasan. */
    public synchronized String sendAndReceive(String message)
            throws IOException {

        sendMessage(message);

        try {
            String response = responseQueue.poll(
                    AppConfig.TCP_RESPONSE_TIMEOUT_SECONDS,
                    TimeUnit.SECONDS
            );

            if (response == null) {
                throw new IOException(
                        "Server tidak memberikan respons dalam "
                                + AppConfig.TCP_RESPONSE_TIMEOUT_SECONDS
                                + " detik."
                );
            }

            return response;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Menunggu respons server dibatalkan.");
        }
    }

    /** Mengirim pesan tanpa menunggu balasan. */
    public synchronized void sendMessage(String message) throws IOException {

        if (!isConnected() || !listening) {
            throw new IOException("Belum terhubung ke server.");
        }

        writer.println(message);

        if (writer.checkError()) {
            throw new IOException("Gagal mengirim pesan ke server.");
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
                writer.println(Protocol.LOGOUT);
            }

            if (socket != null) {
                socket.close();
            }

        } catch (IOException ignored) {
            // Socket ditutup; tidak ada yang perlu dilakukan.
        } finally {
            socket = null;
            reader = null;
            writer = null;
            responseQueue.clear();
        }
    }
}
