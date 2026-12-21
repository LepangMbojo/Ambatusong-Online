package ambatusong.ui;

import ambatusong.config.AppConfig;
import ambatusong.service.AuthService;
import ambatusong.service.RoomService;
import ambatusong.ui.game.MultiplayerGamePanel;
import ambatusong.ui.game.SinglePlayerGamePanel;
import ambatusong.ui.screen.LoginPanel;
import ambatusong.ui.screen.MenuPanel;
import ambatusong.ui.screen.MultiplayerMenuPanel;
import ambatusong.ui.screen.RegisterPanel;
import ambatusong.ui.screen.ResultPanel;
import ambatusong.ui.screen.RoomLobbyPanel;
import ambatusong.ui.screen.SongSelectPanel;
import java.awt.CardLayout;
import java.awt.Component;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.JFrame;
import javax.swing.JPanel;

/** Jendela utama: menyimpan semua halaman dan mengatur perpindahannya. */
public class AppFrame extends JFrame implements Navigator {

    private enum Screen {
        LOGIN, REGISTER, MENU, MULTIPLAYER_MENU, ROOM_LOBBY,
        SONG_SELECT, GAME, MULTIPLAYER_GAME, RESULT
    }

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final Map<Screen, Component> screens = new EnumMap<>(Screen.class);
    private Screen current;

    private final RoomLobbyPanel roomLobbyPanel;
    private final SongSelectPanel songSelectPanel;
    private final SinglePlayerGamePanel gamePanel;
    private final MultiplayerGamePanel multiplayerGamePanel;
    private final ResultPanel resultPanel;

    public AppFrame(AuthService authService, RoomService roomService) {
        super(AppConfig.WINDOW_TITLE);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(AppConfig.WINDOW_WIDTH, AppConfig.WINDOW_HEIGHT);
        setResizable(false);
        setLocationRelativeTo(null);

        roomLobbyPanel = new RoomLobbyPanel(this, roomService);
        songSelectPanel = new SongSelectPanel(this, roomService);
        gamePanel = new SinglePlayerGamePanel(this);
        multiplayerGamePanel = new MultiplayerGamePanel(this, roomService);
        resultPanel = new ResultPanel(this);

        register(Screen.LOGIN, new LoginPanel(this, authService));
        register(Screen.REGISTER, new RegisterPanel(this));
        register(Screen.MENU, new MenuPanel(this, authService));
        register(Screen.MULTIPLAYER_MENU, new MultiplayerMenuPanel(this, roomService));
        register(Screen.ROOM_LOBBY, roomLobbyPanel);
        register(Screen.SONG_SELECT, songSelectPanel);
        register(Screen.GAME, gamePanel);
        register(Screen.MULTIPLAYER_GAME, multiplayerGamePanel);
        register(Screen.RESULT, resultPanel);

        add(cards);
    }

    private void register(Screen screen, Component panel) {
        screens.put(screen, panel);
        cards.add(panel, screen.name());
    }

    /** Pindah halaman dan memanggil hook onHide / onShow. */
    private void show(Screen next) {
        if (current != null && current != next
                && screens.get(current) instanceof ScreenLifecycle leaving) {
            leaving.onHide();
        }

        current = next;
        cardLayout.show(cards, next.name());

        if (screens.get(next) instanceof ScreenLifecycle entering) {
            entering.onShow();
        }
    }

    // ==========================================
    // NAVIGATOR
    // ==========================================

    @Override
    public void showLogin() {
        show(Screen.LOGIN);
    }

    @Override
    public void showRegister() {
        show(Screen.REGISTER);
    }

    @Override
    public void showMenu() {
        show(Screen.MENU);
    }

    @Override
    public void showMultiplayerMenu() {
        show(Screen.MULTIPLAYER_MENU);
    }

    @Override
    public void showSongSelect() {
        songSelectPanel.setMultiplayerMode(false);
        show(Screen.SONG_SELECT);
    }

    @Override
    public void showMultiplayerSongSelect() {
        songSelectPanel.setMultiplayerMode(true);
        show(Screen.SONG_SELECT);
    }

    @Override
    public void openRoomLobby(String roomId, boolean host) {
        roomLobbyPanel.setupRoom(roomId, host);
        show(Screen.ROOM_LOBBY);
    }

    @Override
    public void showRoomLobby() {
        show(Screen.ROOM_LOBBY);
    }

    @Override
    public void playSinglePlayer(String beatmapPath) {
        show(Screen.GAME);
        gamePanel.start(beatmapPath);
    }

    @Override
    public void playMultiplayer(String beatmapPath) {
        show(Screen.MULTIPLAYER_GAME);
        multiplayerGamePanel.startBattle(beatmapPath);
    }

    @Override
    public void showResult(int score, int combo, String beatmapPath) {
        resultPanel.showResult(score, combo, beatmapPath);
        show(Screen.RESULT);
    }
}
