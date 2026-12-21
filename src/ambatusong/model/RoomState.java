package ambatusong.model;

public record RoomState(
        String roomId,
        int playerCount,
        int maxPlayers,
        String hostName,
        String guestName
) {

    public static final String DEFAULT_HOST_NAME = "PLAYER 1";
    public static final String DEFAULT_GUEST_NAME = "PLAYER 2";

    public boolean hasGuest() {
        return guestName != null && playerCount >= 2;
    }

    public boolean isReadyToStart() {
        return playerCount >= 2 && playerCount <= maxPlayers;
    }
}
