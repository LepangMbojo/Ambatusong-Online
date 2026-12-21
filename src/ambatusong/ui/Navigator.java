package ambatusong.ui;

public interface Navigator {

    void showLogin();

    void showRegister();

    void showMenu();

    void showMultiplayerMenu();

    void showSongSelect();

    void showMultiplayerSongSelect();

    void openRoomLobby(String roomId, boolean host);

    void showRoomLobby();

    void playSinglePlayer(String beatmapPath);

    void playMultiplayer(String beatmapPath, String opponentName);

    void showResult(int score, int combo, String beatmapPath);
}
