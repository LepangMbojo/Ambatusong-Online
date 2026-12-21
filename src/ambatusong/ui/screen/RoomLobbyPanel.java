package ambatusong.ui.screen;

import ambatusong.config.AppConfig;
import ambatusong.game.beatmap.BeatmapRepository;
import ambatusong.model.RoomState;
import ambatusong.service.LobbyChannel;
import ambatusong.service.RoomService;
import ambatusong.ui.Navigator;
import ambatusong.ui.common.Async;
import ambatusong.ui.common.BackgroundPanel;
import ambatusong.ui.common.Components;
import ambatusong.ui.common.Theme;
import java.awt.Color;
import java.io.File;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

public class RoomLobbyPanel extends BackgroundPanel
        implements RoomService.RoomEventListener {

    private final Navigator navigator;
    private final RoomService roomService;

    private final JLabel roomCodeLabel;
    private final PlayerCard hostCard;
    private final PlayerCard guestCard;
    private final JButton startBattleButton;

    private String roomCode = "";
    private boolean isHost = true;
    private boolean guestJoined = false;

    private final LobbyChannel lobbyChannel;
    private Runnable unsubscribeRoomEvents;

    public RoomLobbyPanel(Navigator navigator, RoomService roomService) {
        super(null, 150);
        this.navigator = navigator;
        this.roomService = roomService;
        this.lobbyChannel = new LobbyChannel(roomService);

        JLabel title = Components.centeredLabel("ROOM LOBBY", Theme.title(42), Color.WHITE);
        title.setBounds(0, 35, AppConfig.WINDOW_WIDTH, 60);
        add(title);

        roomCodeLabel = Components.centeredLabel("", Theme.bold(22), Color.YELLOW);
        roomCodeLabel.setBounds(0, 105, AppConfig.WINDOW_WIDTH, 40);
        add(roomCodeLabel);

        hostCard = new PlayerCard(RoomState.DEFAULT_HOST_NAME, "HOST");
        hostCard.panel.setBounds(170, 190, 280, 170);
        add(hostCard.panel);

        guestCard = new PlayerCard(RoomState.DEFAULT_GUEST_NAME, "GUEST");
        guestCard.panel.setBounds(550, 190, 280, 170);
        add(guestCard.panel);

        startBattleButton = Components.menuButton("START BATTLE", () -> {
            if (isHost && guestJoined) {
                navigator.showMultiplayerSongSelect();
            }
        });
        startBattleButton.setBounds(350, 430, 300, 50);
        startBattleButton.setEnabled(false);
        add(startBattleButton);

        JButton testUdp = new JButton("TEST UDP");
        testUdp.addActionListener(e -> sendTestUdp());
        testUdp.setBounds(350, 495, 300, 40);
        add(testUdp);

        JButton back = new JButton("Kembali");
        back.addActionListener(e -> leaveRoom());
        back.setBounds(20, 20, 120, 35);
        add(back);
    }

    // ==========================================
    // SETUP ROOM
    // ==========================================

    public void setupRoom(String code, boolean host) {
        unsubscribe();

        roomCode = code;
        isHost = host;
        guestJoined = false;

        roomCodeLabel.setText("ROOM ID: " + roomCode);
        hostCard.reset(RoomState.DEFAULT_HOST_NAME, "HOST");
        guestCard.reset(RoomState.DEFAULT_GUEST_NAME, "GUEST");
        startBattleButton.setEnabled(false);

        unsubscribeRoomEvents = roomService.subscribe(this);
        connectUdp();
    }

    private void leaveRoom() {
        unsubscribe();
        disconnectUdp();

        if (!roomService.isConnected()) {
            navigator.showMultiplayerMenu();
            return;
        }

        Async.run(
                roomService::leaveRoom,
                response -> {
                    System.out.println("[LEAVE ROOM] " + response);
                    navigator.showMultiplayerMenu();
                },
                e -> {
                    System.out.println("[LEAVE ROOM] " + e.getMessage());
                    navigator.showMultiplayerMenu();
                }
        );
    }

    private void unsubscribe() {
        if (unsubscribeRoomEvents != null) {
            unsubscribeRoomEvents.run();
            unsubscribeRoomEvents = null;
        }
    }

    // ==========================================
    // ROOM EVENT (dari thread TCP)
    // ==========================================

    @Override
    public void onRoomUpdate(RoomState state) {
        SwingUtilities.invokeLater(() -> applyRoomState(state));
    }

    @Override
    public void onStartGame(String beatmapName) {
        SwingUtilities.invokeLater(() -> startGame(beatmapName));
    }

    @Override
    public void onStartGameFailed(String reason) {
        SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                this,
                "Gagal memulai permainan: " + reason,
                "Start Battle",
                JOptionPane.WARNING_MESSAGE
        ));
    }

    private void applyRoomState(RoomState state) {
        if (!state.roomId().equals(roomCode)) {
            return;
        }

        hostCard.setConnected(state.hostName());

        guestJoined = state.hasGuest();

        if (guestJoined) {
            guestCard.setConnected(state.guestName());
        } else {
            guestCard.reset(RoomState.DEFAULT_GUEST_NAME, "GUEST");
        }

        // Hanya host yang dapat memulai battle.
        startBattleButton.setEnabled(isHost && state.isReadyToStart());

        System.out.println("[ROOM] Update diterima: " + state);
    }

    private void startGame(String beatmapName) {
        File beatmap = BeatmapRepository.resolve(beatmapName);

        if (!beatmap.exists()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Beatmap tidak ditemukan:\n" + beatmap.getPath(),
                    "Beatmap Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        System.out.println("[MULTIPLAYER] Memulai beatmap: " + beatmap.getPath());
        disconnectUdp();
        navigator.playMultiplayer(beatmap.getPath());
    }

    // ==========================================
    // UDP LOBBY
    // ==========================================

    private void connectUdp() {
        if (lobbyChannel.isOpen()) {
            return;
        }

        Async.run(
                () -> {
                    lobbyChannel.open(this::onStartEvent);
                    return null;
                },
                ignored -> System.out.println("[UDP] Berhasil terhubung dan terdaftar!"),
                e -> JOptionPane.showMessageDialog(
                        this,
                        "Koneksi UDP gagal: " + e.getMessage()
                )
        );
    }

    private void disconnectUdp() {
        lobbyChannel.close();
    }

    private void sendTestUdp() {
        if (!lobbyChannel.isOpen()) {
            JOptionPane.showMessageDialog(this, "UDP belum terhubung!");
            return;
        }

        try {
            lobbyChannel.sendTest();
            System.out.println("[UDP] Test message terkirim!");
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /** Event START lewat UDP; dipanggil dari thread UDP. */
    private void onStartEvent(String beatmapPath) {
        SwingUtilities.invokeLater(() -> {
            if (!new File(beatmapPath).exists()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Beatmap tidak ditemukan:\n" + beatmapPath
                );
                return;
            }

            System.out.println("[MULTIPLAYER] Host memulai lagu: " + beatmapPath);
            disconnectUdp();
            navigator.playMultiplayer(beatmapPath);
        });
    }

    // ==========================================
    // KARTU PEMAIN
    // ==========================================

    /** Kartu nama + peran + status untuk satu pemain. */
    private static final class PlayerCard {

        private static final int WIDTH = 280;

        final JPanel panel = new JPanel(null);
        final JLabel name;
        final JLabel role;
        final JLabel status;

        PlayerCard(String nameText, String roleText) {
            panel.setBackground(new Color(20, 30, 55, 220));
            panel.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));

            name = Components.centeredLabel(nameText, Theme.bold(25), Color.WHITE);
            name.setBounds(0, 25, WIDTH, 35);
            panel.add(name);

            role = Components.centeredLabel(roleText, Theme.plain(16), Color.LIGHT_GRAY);
            role.setBounds(0, 70, WIDTH, 25);
            panel.add(role);

            status = Components.centeredLabel("WAITING", Theme.bold(20), Color.YELLOW);
            status.setBounds(0, 115, WIDTH, 30);
            panel.add(status);
        }

        void reset(String nameText, String roleText) {
            name.setText(nameText);
            role.setText(roleText);
            status.setText("WAITING");
            status.setForeground(Color.YELLOW);
        }

        void setConnected(String nameText) {
            name.setText(nameText);
            status.setText("CONNECTED");
            status.setForeground(Color.GREEN);
        }
    }
}
