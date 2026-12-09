
import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class UdpClient {

    private DatagramSocket socket;
    private InetAddress serverAddress;

    private final int serverPort;
    private final String token;

    private volatile boolean running = false;

    private final CopyOnWriteArrayList<Consumer<String>> listeners =
            new CopyOnWriteArrayList<>();

    public UdpClient(String host, int port, String token)
            throws IOException {

        this.serverAddress = InetAddress.getByName(host);
        this.serverPort = port;
        this.token = token;

        socket = new DatagramSocket();
        socket.setSoTimeout(5000);
    }

    public boolean register() throws IOException {

        send("REGISTER|" + token);

        byte[] buffer = new byte[1024];

        DatagramPacket packet = new DatagramPacket(
                buffer, buffer.length
        );

        socket.receive(packet);

        String response = new String(
                packet.getData(),
                packet.getOffset(),
                packet.getLength(),
                StandardCharsets.UTF_8
        );

        System.out.println("[UDP SERVER] " + response);

        if (response.startsWith("REGISTER_SUCCESS|")) {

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

        System.out.println("[UDP CLIENT] Mengirim: GAME|" + token + "|" + payload);

        send("GAME|" + token + "|" + payload);
    }

    private void send(String message) throws IOException {

        byte[] data = message.getBytes(StandardCharsets.UTF_8);

        DatagramPacket packet = new DatagramPacket(
                data,
                data.length,
                serverAddress,
                serverPort
        );

        socket.send(packet);
    }

    private void startListening() {

        running = true;

        Thread listener = new Thread(() -> {

            byte[] buffer = new byte[2048];

            while (running && !socket.isClosed()) {

                try {

                    DatagramPacket packet = new DatagramPacket(
                            buffer, buffer.length
                    );

                    socket.receive(packet);

                    String message = new String(
                            packet.getData(),
                            packet.getOffset(),
                            packet.getLength(),
                            StandardCharsets.UTF_8
                    );

                    System.out.println("[UDP CLIENT] " + message);

                    for (Consumer<String> callback : listeners) {
                        callback.accept(message);
                    }

                } catch (IOException e) {

                    if (running) {
                        System.out.println(
                                "[UDP] Receive error: " + e.getMessage()
                        );
                    }
                }
            }

        }, "UDP-Listener");

        listener.setDaemon(true);
        listener.start();
    }

    public void addMessageListener(Consumer<String> listener) {
        listeners.add(listener);
    }

    public void removeMessageListener(Consumer<String> listener) {
        listeners.remove(listener);
    }

    public void disconnect() {

        running = false;

        if (socket != null && !socket.isClosed()) {
            socket.close();
        }

        listeners.clear();
    }

    public boolean isRunning() {
        return running;
    }
}
