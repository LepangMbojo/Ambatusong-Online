package ambatusong.ui.screen;

import ambatusong.config.AppConfig;
import ambatusong.game.beatmap.BeatmapRepository;
import ambatusong.model.RoomState;
import ambatusong.service.LobbyChannel;
import ambatusong.service.RoomService;
import ambatusong.ui.Navigator;
import ambatusong.ui.ScreenLifecycle;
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
        implements RoomService.RoomEventListener, ScreenLifecycle {

    private static final long DUPLICATE_START_WINDOW_MS = 5000;

    private final Navigator navigator;
    private final RoomService roomService;
    private final LobbyChannel lobbyChannel;

    private final JLabel roomCodeLabel;
    private final JLabel hintLabel;
    private final PlayerCard hostCard;
    private final PlayerCard guestCard;
    private final JButton startBattleButton;

    private String roomCode = "";
    private boolean isHost = true;
    private RoomState roomState;
    private long lastBattleStartedAt = 0;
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

        hintLabel = Components.centeredLabel("", Theme.plain(15), Color.LIGHT_GRAY);
        hintLabel.setBounds(0, 385, AppConfig.WINDOW_WIDTH, 30);
        add(hintLabel);

        startBattleButton = Components.menuButton("START BATTLE", () -> {
            if (canStartBattle()) {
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

    public void setupRoom(String code, boolean host) {
        unsubscribe();
        lobbyChannel.close();

        roomCode = code;
        isHost = host;
        roomState = null;
        lastBattleStartedAt = 0;

        roomCodeLabel.setText("ROOM ID: " + roomCode);
        hostCard.reset(RoomState.DEFAULT_HOST_NAME, "HOST");
        guestCard.reset(RoomState.DEFAULT_GUEST_NAME, "GUEST");
        refreshControls();

        unsubscribeRoomEvents = roomService.subscribe(this);
    }

    @Override
    public void onShow() {
        if (!roomCode.isEmpty()) {
            connectUdp();
        }
    }

    // keluar room terus balik ke menu multiplayer
    private void leaveRoom() {
        unsubscribe();
        lobbyChannel.close();
        roomCode = "";

        if (!roomService.isConnected()) {
            navigator.showMultiplayerMenu();
            return;
        }

        Async.run(
                roomService::leaveRoom,
                response -> navigator.showMultiplayerMenu(),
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

    @Override
    public void onRoomUpdate(RoomState state) {
        SwingUtilities.invokeLater(() -> applyRoomState(state));
    }

    @Override
    public void onStartGame(String beatmapName) {
        SwingUtilities.invokeLater(() ->
                launchBattle(BeatmapRepository.resolve(beatmapName)));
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

        roomState = state;
        hostCard.setConnected(state.hostName());

        if (state.hasGuest()) {
            guestCard.setConnected(state.guestName());
        } else {
            guestCard.reset(RoomState.DEFAULT_GUEST_NAME, "GUEST");
        }

        refreshControls();
    }

    private boolean canStartBattle() {
        return isHost && roomState != null && roomState.isReadyToStart();
    }

    private void refreshControls() {
        startBattleButton.setEnabled(canStartBattle());

        boolean guestJoined = roomState != null && roomState.hasGuest();

        if (!guestJoined) {
            hintLabel.setText("Bagikan Room ID ke temanmu, lalu tunggu dia bergabung.");
        } else if (isHost) {
            hintLabel.setText("Lawan sudah siap. Tekan START BATTLE untuk memilih lagu.");
        } else {
            hintLabel.setText("Menunggu host memilih lagu...");
        }
    }

    private String opponentName() {
        String name = null;
        if (roomState != null) {
            name = isHost ? roomState.guestName() : roomState.hostName();
        }

        if (name != null) {
            return name;
        }
        return isHost ? RoomState.DEFAULT_GUEST_NAME : RoomState.DEFAULT_HOST_NAME;
    }

    private void launchBattle(File beatmap) {
        if (roomCode.isEmpty()) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastBattleStartedAt < DUPLICATE_START_WINDOW_MS) {
            return;
        }

        if (!beatmap.exists()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Beatmap tidak ditemukan:\n" + beatmap.getPath(),
                    "Beatmap Error",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        lastBattleStartedAt = now;
        System.out.println("[MULTIPLAYER] Memulai beatmap: " + beatmap.getPath());

        lobbyChannel.close();
        navigator.playMultiplayer(beatmap.getPath(), opponentName());
    }

    // buka UDP lobby di background
    private void connectUdp() {
        if (lobbyChannel.isOpen()) {
            return;
        }

        Async.run(
                () -> {
                    lobbyChannel.open(this::onStartEvent);
                    return null;
                },
                ignored -> {
                },
                e -> JOptionPane.showMessageDialog(
                        this,
                        "Koneksi UDP gagal: " + e.getMessage()
                )
        );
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

    private void onStartEvent(String beatmapPath) {
        SwingUtilities.invokeLater(() -> launchBattle(new File(beatmapPath)));
    }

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
