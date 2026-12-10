import java.awt.*;
import javax.swing.*;

public class Main extends JFrame {

    private static Main instance;
    private final CardLayout cardLayout;
    private final JPanel mainPanel;

    private final LoginPanel loginPanel;
    private final RegisterPanel registerPanel;
    private final MenuPanel menuPanel;
    private final RoomLobbyPanel roomLobbyPanel;
    private final MultiplayerMenuPanel multiplayerMenuPanel;
    private final MultiplayerGamePanel multiplayerGamePanel;
    private final SongSelectPanel songSelectPanel;
    private final RhythmGame rhythmGamePanel;
    private final ResultPanel resultPanel;

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(Main::new);
    }

    public Main() {
        super("AmbaTuSong Online — Dark Stage Edition");
        instance = this;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 720);
        setMinimumSize(new Dimension(1024, 620));
        setResizable(true);
        setLocationRelativeTo(null);
        getContentPane().setBackground(DarkStageTheme.BG_BOT);

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);
        mainPanel.setBackground(DarkStageTheme.BG_BOT);

        loginPanel = new LoginPanel(this);
        registerPanel = new RegisterPanel(this);
        menuPanel = new MenuPanel(this);
        multiplayerMenuPanel = new MultiplayerMenuPanel(this);
        roomLobbyPanel = new RoomLobbyPanel(this);
        songSelectPanel = new SongSelectPanel(this);
        rhythmGamePanel = new RhythmGame();
        multiplayerGamePanel = new MultiplayerGamePanel(this);
        resultPanel = new ResultPanel(this);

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

    public void goToSongSelect() {
        songSelectPanel.setMultiplayerMode(false);
        showCard("SONG_SELECT");
    }

    public void goToMultiplayerSongSelect() {
        songSelectPanel.setMultiplayerMode(true);
        showCard("SONG_SELECT");
    }

    public void playMultiplayerGame(String beatmapPath) {
        rhythmGamePanel.stopGame();
        songSelectPanel.resetMultiplayerLock();
        multiplayerGamePanel.startBattle(beatmapPath);
        showCard("MULTIPLAYER_GAME");
        multiplayerGamePanel.requestFocusInWindow();
    }

    public boolean startMultiplayerGame(String beatmapPath) {
        boolean sent = roomLobbyPanel.sendStartSong(beatmapPath);
        if (!sent) {
            songSelectPanel.resetMultiplayerLock();
        }
        return sent;
    }

    public void onStartMultiplayerFailed(String reason) {
        songSelectPanel.onMultiplayerStartFailed(reason);
    }

    public static void showCard(String cardName) {
        if (instance == null) {
            return;
        }

        if (!"GAME".equals(cardName) && instance.rhythmGamePanel != null) {
            instance.rhythmGamePanel.stopGame();
        }
        if (!"MULTIPLAYER_GAME".equals(cardName) && instance.multiplayerGamePanel != null) {
            instance.multiplayerGamePanel.stopBattle();
        }

        if ("MENU".equals(cardName) && instance.menuPanel != null) {
            instance.menuPanel.refreshState();
        }
        if ("LOGIN".equals(cardName) && instance.loginPanel != null) {
            instance.loginPanel.refreshFields();
        }
        if ("MULTIPLAYER_MENU".equals(cardName) && instance.multiplayerMenuPanel != null) {
            instance.multiplayerMenuPanel.resetStatus();
        }

        instance.cardLayout.show(instance.mainPanel, cardName);

        if ("MENU".equals(cardName) && instance.menuPanel != null) {
            instance.menuPanel.requestFocusInWindow();
        } else if ("SONG_SELECT".equals(cardName) && instance.songSelectPanel != null) {
            instance.songSelectPanel.refreshBeatmaps();
            instance.songSelectPanel.requestFocusInWindow();
        }
    }

    public static void playGame(String beatmapPath) {
        if (instance != null) {
            instance.multiplayerGamePanel.stopBattle();
            instance.rhythmGamePanel.start(beatmapPath);
            instance.cardLayout.show(instance.mainPanel, "GAME");
            instance.rhythmGamePanel.requestFocusInWindow();
        }
    }

    public static void showResult(int score, int combo, String songPath) {
        showResult(score, combo, 0, 0, 0, 100.0, score >= 50000 ? "S" : "A", songPath);
    }

    public static void showResult(
            int score,
            int maxCombo,
            int perfect,
            int good,
            int miss,
            double accuracy,
            String grade,
            String songPath) {

        if (instance != null) {
            instance.resultPanel.showSoloResult(
                    score, maxCombo, perfect, good, miss, accuracy, grade, songPath
            );
            instance.cardLayout.show(instance.mainPanel, "RESULT");
        }
    }

    public static void showMultiplayerResult(
            String songTitle,
            int myScore,
            int myMaxCombo,
            int myPerfect,
            int myGood,
            int myMiss,
            double myAcc,
            String myGrade,
            String rivalName,
            int rivalScore,
            int rivalMaxCombo) {

        if (instance != null) {
            instance.resultPanel.showBattleResult(
                    songTitle,
                    myScore,
                    myMaxCombo,
                    myPerfect,
                    myGood,
                    myMiss,
                    myAcc,
                    myGrade,
                    rivalName,
                    rivalScore,
                    rivalMaxCombo
            );
            instance.cardLayout.show(instance.mainPanel, "RESULT");
        }
    }

    public void showPanel(String name) {
        showCard(name);
    }

    public static void showSongSelectStatic() {
        if (instance != null) {
            instance.goToSongSelect();
        }
    }

    public void onLoginSuccess(String user) {
        showCard("MENU");
    }

    public void openRoomLobby(String code, boolean host) {
        roomLobbyPanel.setupRoom(code, host);
        showCard("ROOM_LOBBY");
    }
}
