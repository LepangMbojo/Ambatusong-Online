package ambatusong.network;

// format dari server: EVENT|id|username|type|payload
public record GameEvent(String username, String type, String payload) {

    // null kalau formatnya salah
    public static GameEvent parse(String message) {
        String[] parts = Protocol.split(message, 5);

        if (parts.length < 5 || !parts[0].equals(Protocol.UDP_EVENT)) {
            return null;
        }

        return new GameEvent(parts[2], parts[3], parts[4]);
    }

    public boolean isType(String eventType) {
        return type.equals(eventType);
    }

    public String[] payloadParts() {
        return payload.split("\\|");
    }
}
