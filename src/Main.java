
import java.awt.*;
import javax.swing.*;

public class Main extends JFrame {

    private static Main instance;
    private CardLayout cardLayout;
    private JPanel mainPanel;

    private LoginPanel loginPanel;
    private RegisterPanel registerPanel;
    private MenuPanel menuPanel;
    private RoomLobbyPanel roomLobbyPanel;
    private MultiplayerMenuPanel multiplayerMenuPanel;
    private MultiplayerGamePanel multiplayerGamePanel;
    private SongSelectPanel songSelectPanel;
    private RhythmGame rhythmGamePanel;
    private ResultPanel resultPanel;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::new);
    }

    public Main() {
        super("AmbaTuSong Rhythm Game");
        instance = this;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 600);
        setResizable(false);
        setLocationRelativeTo(null);

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        // Inisialisasi panel
        loginPanel = new LoginPanel(this);
        registerPanel = new RegisterPanel(this);
        menuPanel = new MenuPanel(this);
        multiplayerMenuPanel = new MultiplayerMenuPanel(this);
        roomLobbyPanel = new RoomLobbyPanel(this);
        songSelectPanel = new SongSelectPanel(this);
        rhythmGamePanel = new RhythmGame();
        multiplayerGamePanel = new MultiplayerGamePanel(this);
        resultPanel = new ResultPanel(this);

        // Daftarkan panel ke CardLayout
        mainPanel.add(loginPanel, "LOGIN");
        mainPanel.add(registerPanel, "REGISTER");
        mainPanel.add(menuPanel, "MENU");
        mainPanel.add(multiplayerMenuPanel, "MULTIPLAYER_MENU");
        mainPanel.add(multiplayerGamePanel, "MULTIPLAYER_GAME");
        mainPanel.add(roomLobbyPanel, "ROOM_LOBBY");
        mainPanel.add(songSelectPanel, "SONG_SELECT");
        mainPanel.add(rhythmGamePanel, "GAME");
        mainPanel.add(resultPanel, "RESULT");

        add(mainPanel);
        setVisible(true);

        showCard("LOGIN");
    }

    public void goToMultiplayerSongSelect() {
        songSelectPanel.setMultiplayerMode(true);
        showCard("SONG_SELECT");
    }

    public void playMultiplayerGame(String beatmapPath) {
        multiplayerGamePanel.startBattle(beatmapPath);
        showCard("MULTIPLAYER_GAME");
        multiplayerGamePanel.requestFocusInWindow();
    }

    public void startMultiplayerGame(String beatmapPath) {
        boolean sent = roomLobbyPanel.sendStartSong(beatmapPath);

        if (!sent) {
            JOptionPane.showMessageDialog(
                    this,
                    "Gagal mengirim perintah START_GAME.",
                    "Gagal Memulai Battle",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }

    // Navigasi antarhalaman
    public static void showCard(String cardName) {
        if (instance != null) {

            if (cardName.equals("MENU")
                    || cardName.equals("SONG_SELECT")
                    || cardName.equals("RESULT")) {
                instance.rhythmGamePanel.stopGame();
            }

            instance.cardLayout.show(
                    instance.mainPanel,
                    cardName
            );

            if (cardName.equals("MENU")
                    && instance.menuPanel != null) {
                instance.menuPanel.requestFocusInWindow();
            }

            if (cardName.equals("SONG_SELECT")) {
                instance.songSelectPanel.refreshBeatmaps();
                instance.songSelectPanel.requestFocusInWindow();
            }

            if (!cardName.equals("MULTIPLAYER_GAME")
                    && instance.multiplayerGamePanel != null) {
                instance.multiplayerGamePanel.stopBattle();
            }
        }
    }

    public static void playGame(String beatmapPath) {
        if (instance != null) {
            instance.rhythmGamePanel.start(beatmapPath);
            instance.cardLayout.show(
                    instance.mainPanel,
                    "GAME"
            );
            instance.rhythmGamePanel.requestFocusInWindow();
        }
    }

    public static void showResult(
            int score,
            int combo,
            String songPath
    ) {
        if (instance != null) {
            instance.resultPanel.showResult(
                    score,
                    combo,
                    songPath
            );

            instance.cardLayout.show(
                    instance.mainPanel,
                    "RESULT"
            );
        }
    }

    public void showPanel(String name) {
        showCard(name);
    }

    public void goToSongSelect() {
        showCard("SONG_SELECT");
    }

    public static void showSongSelectStatic() {
        showCard("SONG_SELECT");
    }

    public void onLoginSuccess(String user) {
        showCard("MENU");
    }

    public void openRoomLobby(String code, boolean host) {
        roomLobbyPanel.setupRoom(code, host);
        showCard("ROOM_LOBBY");
    }
}
