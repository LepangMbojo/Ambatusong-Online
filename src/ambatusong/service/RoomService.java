package ambatusong.service;

import ambatusong.config.AppConfig;
import ambatusong.model.RoomState;
import ambatusong.network.Protocol;
import ambatusong.network.TcpClient;
import ambatusong.network.UdpClient;
import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;

/** Operasi room multiplayer: buat, gabung, keluar, mulai game, kanal UDP. */
public class RoomService {

    /** Pesan push dari server untuk room. Dipanggil dari thread jaringan. */
    public interface RoomEventListener {
        void onRoomUpdate(RoomState state);

        void onStartGame(String beatmapName);

        void onStartGameFailed(String reason);
    }

    private static final String DISCONNECTED_MESSAGE =
            "Koneksi ke server terputus. Silakan login kembali.";

    private final TcpClient tcp;

    public RoomService(TcpClient tcp) {
        this.tcp = tcp;
    }

    public boolean isConnected() {
        return tcp.isConnected();
    }

    // ==========================================
    // REQUEST (dipanggil di background thread)
    // ==========================================

    /** @return ID room yang dibuat. */
    public String createRoom() throws IOException, ServerRejectedException {
        ensureConnected();
        String response = tcp.sendAndReceive(Protocol.CREATE_ROOM);
        System.out.println("[CREATE ROOM] " + response);
        return parseRoomId(response, Protocol.ROOM_CREATED);
    }

    /** @return ID room yang dimasuki. */
    public String joinRoom(String roomId)
            throws IOException, ServerRejectedException {
        ensureConnected();
        String response = tcp.sendAndReceive(
                Protocol.message(Protocol.JOIN_ROOM, roomId)
        );
        System.out.println("[JOIN ROOM] " + response);
        return parseRoomId(response, Protocol.ROOM_JOINED);
    }

    public String leaveRoom() throws IOException {
        return tcp.sendAndReceive(Protocol.LEAVE_ROOM);
    }

    /** @return pesan error untuk ditampilkan, atau null bila ID valid. */
    public String validateRoomId(String roomId) {
        if (!roomId.matches("\\d+")) {
            return "Room ID harus berupa angka.";
        }
        return null;
    }

    /**
     * Meminta token UDP lewat TCP, lalu membuka dan mendaftarkan kanal UDP.
     * Listener dipasang sebelum registrasi agar tidak ada pesan yang terlewat.
     */
    public UdpClient openUdpChannel(Consumer<String> listener)
            throws IOException {

        if (!tcp.isConnected()) {
            throw new IOException("Koneksi TCP terputus.");
        }

        String response = tcp.sendAndReceive(Protocol.GET_UDP_TOKEN);

        if (!Protocol.is(response, Protocol.UDP_TOKEN)) {
            throw new IOException("Token UDP tidak valid: " + response);
        }

        String token = Protocol.payloadOf(response, Protocol.UDP_TOKEN);

        UdpClient udp = new UdpClient(
                AppConfig.SERVER_HOST,
                AppConfig.UDP_PORT,
                token
        );
        udp.addMessageListener(listener);

        boolean registered;
        try {
            registered = udp.register();
        } catch (IOException e) {
            udp.disconnect();
            throw e;
        }

        if (!registered) {
            udp.disconnect();
            throw new IOException("Registrasi UDP gagal.");
        }

        return udp;
    }

    /** Host meminta server memulai lagu untuk semua pemain di room. */
    public boolean sendStartGame(String beatmapPath) {
        String beatmapName = new File(beatmapPath).getName();

        if (!beatmapName.toLowerCase().endsWith(".json")
                || beatmapName.contains(Protocol.SEPARATOR)) {
            System.out.println("[GAME] Nama beatmap tidak valid: " + beatmapName);
            return false;
        }

        try {
            tcp.sendMessage(Protocol.message(Protocol.START_GAME, beatmapName));
            System.out.println("[TCP] Mengirim START_GAME: " + beatmapName);
            return true;

        } catch (IOException e) {
            System.err.println("[GAME] Gagal mengirim START_GAME: " + e.getMessage());
            return false;
        }
    }

    // ==========================================
    // PUSH EVENT
    // ==========================================

    /**
     * Mendengarkan pesan push room dari server.
     *
     * @return aksi untuk berhenti mendengarkan
     */
    public Runnable subscribe(RoomEventListener listener) {
        Consumer<String> consumer = message -> dispatch(message, listener);
        tcp.addMessageListener(consumer);
        return () -> tcp.removeMessageListener(consumer);
    }

    private void dispatch(String message, RoomEventListener listener) {
        if (Protocol.is(message, Protocol.ROOM_UPDATE)) {
            try {
                listener.onRoomUpdate(parseRoomUpdate(message));
            } catch (IllegalArgumentException e) {
                System.out.println("[ROOM] Gagal memproses update: " + e.getMessage());
            }

        } else if (Protocol.is(message, Protocol.START_GAME)) {
            String[] parts = Protocol.split(message, 2);
            if (parts.length == 2) {
                listener.onStartGame(parts[1]);
            }

        } else if (Protocol.is(message, Protocol.START_GAME_FAILED)) {
            listener.onStartGameFailed(
                    Protocol.payloadOf(message, Protocol.START_GAME_FAILED)
            );
        }
    }

    /**
     * Format: ROOM_UPDATE|roomId|playerCount|maxPlayers|hostId|id:nama,id:nama
     */
    static RoomState parseRoomUpdate(String message) {
        String[] parts = Protocol.split(message, 6);

        if (parts.length < 6) {
            throw new IllegalArgumentException(
                    "Format ROOM_UPDATE tidak valid: " + message
            );
        }

        try {
            String roomId = parts[1];
            int playerCount = Integer.parseInt(parts[2]);
            int maxPlayers = Integer.parseInt(parts[3]);
            int hostPlayerId = Integer.parseInt(parts[4]);

            String hostName = RoomState.DEFAULT_HOST_NAME;
            String guestName = null;

            for (String player : parts[5].split(",")) {
                String[] data = player.split(":", 2);

                if (data.length < 2) {
                    continue;
                }

                int playerId = Integer.parseInt(data[0]);

                if (playerId == hostPlayerId) {
                    hostName = data[1];
                } else {
                    guestName = data[1];
                }
            }

            return new RoomState(
                    roomId, playerCount, maxPlayers, hostName, guestName
            );

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    // ==========================================
    // HELPER
    // ==========================================

    private void ensureConnected() throws IOException {
        if (!tcp.isConnected()) {
            throw new IOException(DISCONNECTED_MESSAGE);
        }
    }

    private static String parseRoomId(String response, String expectedType)
            throws IOException, ServerRejectedException {

        if (!Protocol.is(response, expectedType)) {
            throw new ServerRejectedException(response);
        }

        String[] parts = Protocol.split(response, 2);

        if (parts.length != 2) {
            throw new IOException("Format Room ID tidak valid.");
        }

        return parts[1];
    }
}
