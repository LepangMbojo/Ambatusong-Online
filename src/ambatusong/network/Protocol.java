package ambatusong.network;

public final class Protocol {

    private Protocol() {
    }

    public static final String SEPARATOR = "|";

    // client -> server
    public static final String LOGIN = "LOGIN";
    public static final String LOGOUT = "LOGOUT";
    public static final String CREATE_ROOM = "CREATE_ROOM";
    public static final String JOIN_ROOM = "JOIN_ROOM";
    public static final String LEAVE_ROOM = "LEAVE_ROOM";
    public static final String GET_UDP_TOKEN = "GET_UDP_TOKEN";
    public static final String START_GAME = "START_GAME";

    // balasan server
    public static final String LOGIN_SUCCESS = "LOGIN_SUCCESS";
    public static final String ROOM_CREATED = "ROOM_CREATED";
    public static final String ROOM_JOINED = "ROOM_JOINED";
    public static final String UDP_TOKEN = "UDP_TOKEN";

    public static final String ROOM_UPDATE = "ROOM_UPDATE";
    public static final String START_GAME_FAILED = "START_GAME_FAILED";

    // UDP
    public static final String UDP_REGISTER = "REGISTER";
    public static final String UDP_REGISTER_SUCCESS = "REGISTER_SUCCESS";
    public static final String UDP_GAME = "GAME";
    public static final String UDP_EVENT = "EVENT";

    // jenis event game di payload UDP
    public static final String EVENT_STATE = "STATE";
    public static final String EVENT_INPUT = "INPUT";
    public static final String EVENT_START = "START";
    public static final String EVENT_TEST = "TEST";

    public static final String INPUT_PRESS = "PRESS";
    public static final String INPUT_RELEASE = "RELEASE";

    // status pemain di payload STATE
    public static final String PEER_READY = "READY";
    public static final String PEER_PLAYING = "PLAYING";
    public static final String PEER_FINISHED = "FINISHED";
    public static final String PEER_LEFT = "LEFT";

    public static String message(Object... parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                sb.append(SEPARATOR);
            }
            sb.append(parts[i]);
        }
        return sb.toString();
    }

    public static boolean is(String message, String type) {
        return message != null && message.startsWith(type + SEPARATOR);
    }

    // pesan push masuk ke listener
    public static boolean isPush(String message) {
        return is(message, ROOM_UPDATE)
                || is(message, START_GAME)
                || is(message, START_GAME_FAILED);
    }

    public static String[] split(String message, int limit) {
        return message.split("\\|", limit);
    }

    public static String payloadOf(String message, String type) {
        return message.substring(type.length() + SEPARATOR.length());
    }

    public static boolean containsIllegalChars(String value) {
        return value.contains(SEPARATOR) || value.contains("\n");
    }
}
