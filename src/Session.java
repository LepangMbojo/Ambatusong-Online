
public class Session {

    public static String username = "Player1";
    public static int userId = -1;
    public static String token = null;

    public static String currentSongTitle = "";

    public static void login(
            int id,
            String user,
            String authToken
    ) {
        userId = id;
        username = user;
        token = authToken;
    }

    public static void logout() {
        userId = -1;
        username = "Player1";
        token = null;
    }

    public static boolean isLoggedIn() {
        return userId != -1;
    }
}
