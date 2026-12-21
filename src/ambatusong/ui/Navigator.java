package ambatusong.ui;

/** Perpindahan antarhalaman. Panel hanya mengenal interface ini, bukan JFrame. */
public interface Navigator {

    void showLogin();

    void showRegister();

    void showMenu();

    void showMultiplayerMenu();

    void showSongSelect();

    /** Song select untuk host room: memilih lagu akan mengirim START_GAME. */
    void showMultiplayerSongSelect();

    /** Masuk room baru. */
    void openRoomLobby(String roomId, boolean host);

    /** Kembali ke room yang sedang aktif. */
    void showRoomLobby();

    void playSinglePlayer(String beatmapPath);

    void playMultiplayer(String beatmapPath);

    void showResult(int score, int combo, String beatmapPath);
}
