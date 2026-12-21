package ambatusong.service;

import ambatusong.network.GameEvent;
import ambatusong.network.Protocol;
import ambatusong.network.UdpClient;
import java.io.IOException;
import java.util.function.Consumer;

public class LobbyChannel {

    private final RoomService roomService;

    private UdpClient udp;
    private boolean opening = false;
    private int generation = 0;

    public LobbyChannel(RoomService roomService) {
        this.roomService = roomService;
    }

    // buka UDP selama di lobby buat nerima event START
    public void open(Consumer<String> onStartEvent) throws IOException {
        int myGeneration;
        synchronized (this) {
            if (isOpen() || opening) {
                return;
            }
            opening = true;
            myGeneration = generation;
        }

        UdpClient client;
        try {
            client = roomService.openUdpChannel(message -> {
                GameEvent event = GameEvent.parse(message);
                if (event != null && event.isType(Protocol.EVENT_START)) {
                    onStartEvent.accept(event.payload());
                }
            });
        } catch (IOException e) {
            synchronized (this) {
                if (generation == myGeneration) {
                    opening = false;
                }
            }
            throw e;
        }

        synchronized (this) {
            if (generation != myGeneration) {
                client.disconnect();
                return;
            }
            opening = false;
            udp = client;
        }
    }

    public synchronized boolean isOpen() {
        return udp != null && udp.isRunning();
    }

    public void sendTest() throws IOException {
        UdpClient current;
        synchronized (this) {
            current = udp;
        }

        if (current == null || !current.isRunning()) {
            throw new IOException("UDP belum terhubung!");
        }

        current.sendGameEvent(Protocol.message(Protocol.EVENT_TEST, "HELLO"));
    }

    public synchronized void close() {
        generation++;
        opening = false;

        if (udp != null) {
            udp.disconnect();
            udp = null;
        }
    }
}
