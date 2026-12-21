package ambatusong.network;

/**
 * Event UDP dari server dengan format:
 * EVENT|&lt;id&gt;|&lt;username&gt;|&lt;type&gt;|&lt;payload&gt;
 */
public record GameEvent(String username, String type, String payload) {

    /** @return event hasil parsing, atau null bila format tidak sesuai. */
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
