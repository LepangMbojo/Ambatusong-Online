package ambatusong.service;

import ambatusong.network.GameEvent;
import ambatusong.network.Protocol;
import ambatusong.network.UdpClient;
import java.io.IOException;
import java.util.function.Consumer;

/**
 * Kanal UDP selama menunggu di room lobby.
 * Meneruskan event START (path beatmap) dan bisa mengirim pesan tes.
 */
public class LobbyChannel {

    private final RoomService roomService;

    private UdpClient udp;
    /** Naik setiap close(), agar open() yang masih berjalan tidak memasang kanal lama. */
    private int generation = 0;

    public LobbyChannel(RoomService roomService) {
        this.roomService = roomService;
    }

    /**
     * Membuka kanal. Dipanggil di background thread.
     *
     * @param onStartEvent dipanggil (dari thread UDP) dengan path beatmap
     */
    public void open(Consumer<String> onStartEvent) throws IOException {
        int myGeneration;
        synchronized (this) {
            if (isOpen()) {
                return;
            }
            myGeneration = generation;
        }

        UdpClient client = roomService.openUdpChannel(message -> {
            System.out.println("[MULTIPLAYER EVENT] " + message);

            GameEvent event = GameEvent.parse(message);
            if (event != null && event.isType(Protocol.EVENT_START)) {
                onStartEvent.accept(event.payload());
            }
        });

        synchronized (this) {
            if (generation != myGeneration) {
                // Lobby sudah ditinggalkan selama proses koneksi.
                client.disconnect();
                return;
            }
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

        if (udp != null) {
            udp.disconnect();
            udp = null;
        }
    }
}
