package ambatusong.model;

/** Kondisi room hasil pesan ROOM_UPDATE dari server. */
public record RoomState(
        String roomId,
        int playerCount,
        int maxPlayers,
        String hostName,
        String guestName
) {

    public static final String DEFAULT_HOST_NAME = "PLAYER 1";
    public static final String DEFAULT_GUEST_NAME = "PLAYER 2";

    /** Tamu dianggap sudah bergabung bila namanya ada dan jumlah pemain cukup. */
    public boolean hasGuest() {
        return guestName != null && playerCount >= 2;
    }

    /** Room siap dimulai (tanpa memperhitungkan siapa yang menekan tombol). */
    public boolean isReadyToStart() {
        return playerCount >= 2 && playerCount <= maxPlayers;
    }
}
