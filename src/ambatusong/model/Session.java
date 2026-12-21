package ambatusong.model;

/** Data pengguna yang sedang login. */
public final class Session {

    private static final String GUEST_NAME = "Player1";

    private static String username = GUEST_NAME;
    private static int userId = -1;
    private static String token = null;

    private Session() {
    }

    public static void login(int id, String user, String authToken) {
        userId = id;
        username = user;
        token = authToken;
    }

    public static void logout() {
        userId = -1;
        username = GUEST_NAME;
        token = null;
    }

    public static boolean isLoggedIn() {
        return userId != -1;
    }

    public static String getUsername() {
        return username;
    }

    public static int getUserId() {
        return userId;
    }

    public static String getToken() {
        return token;
    }
}
