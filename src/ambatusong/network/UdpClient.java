package ambatusong.network;

import ambatusong.config.AppConfig;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Kanal UDP untuk event game real-time. */
public class UdpClient {

    private final DatagramSocket socket;
    private final InetAddress serverAddress;
    private final int serverPort;
    private final String token;

    private volatile boolean running = false;

    private final CopyOnWriteArrayList<Consumer<String>> listeners =
            new CopyOnWriteArrayList<>();

    public UdpClient(String host, int port, String token) throws IOException {
        this.serverAddress = InetAddress.getByName(host);
        this.serverPort = port;
        this.token = token;

        socket = new DatagramSocket();
        socket.setSoTimeout(AppConfig.UDP_REGISTER_TIMEOUT_MS);
    }

    /** Mendaftarkan token ke server lalu mulai mendengarkan pesan. */
    public boolean register() throws IOException {
        send(Protocol.message(Protocol.UDP_REGISTER, token));

        byte[] buffer = new byte[1024];
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
        socket.receive(packet);

        String response = decode(packet);
        System.out.println("[UDP SERVER] " + response);

        if (Protocol.is(response, Protocol.UDP_REGISTER_SUCCESS)) {
            socket.setSoTimeout(0);
            startListening();
            return true;
        }

        return false;
    }

    public void sendGameEvent(String payload) throws IOException {
        if (!running) {
            throw new IOException("UDP belum terdaftar.");
        }

        String message = Protocol.message(Protocol.UDP_GAME, token, payload);
        System.out.println("[UDP CLIENT] Mengirim: " + message);
        send(message);
    }

    private void send(String message) throws IOException {
        byte[] data = message.getBytes(StandardCharsets.UTF_8);
        socket.send(new DatagramPacket(
                data, data.length, serverAddress, serverPort
        ));
    }

    private void startListening() {
        running = true;

        Thread listener = new Thread(() -> {
            byte[] buffer = new byte[2048];

            while (running && !socket.isClosed()) {
                try {
                    DatagramPacket packet =
                            new DatagramPacket(buffer, buffer.length);
                    socket.receive(packet);

                    String message = decode(packet);
                    System.out.println("[UDP CLIENT] " + message);

                    for (Consumer<String> callback : listeners) {
                        callback.accept(message);
                    }

                } catch (IOException e) {
                    if (running) {
                        System.out.println("[UDP] Receive error: " + e.getMessage());
                    }
                }
            }
        }, "UDP-Listener");

        listener.setDaemon(true);
        listener.start();
    }

    private static String decode(DatagramPacket packet) {
        return new String(
                packet.getData(),
                packet.getOffset(),
                packet.getLength(),
                StandardCharsets.UTF_8
        );
    }

    public void addMessageListener(Consumer<String> listener) {
        listeners.add(listener);
    }

    public void removeMessageListener(Consumer<String> listener) {
        listeners.remove(listener);
    }

    public void disconnect() {
        running = false;

        if (!socket.isClosed()) {
            socket.close();
        }

        listeners.clear();
    }

    public boolean isRunning() {
        return running;
    }
}
