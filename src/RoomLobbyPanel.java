import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.io.File;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class RoomLobbyPanel extends JPanel {

    private final Main main;
    private Image backgroundImage;

    private final JLabel roomCodeLabel;
    private final JLabel udpStatusLabel;
    private final DarkStageTheme.StageButton copyCodeBtn;

    private final JLabel myRoleLabel;
    private final JLabel myNameLabel;
    private final JLabel myStatusLabel;

    private final JLabel rivalRoleLabel;
    private final JLabel rivalNameLabel;
    private final JLabel rivalStatusLabel;

    private final DarkStageTheme.StageButton startBattleBtn;
    private final JLabel bottomHintLabel;

    private boolean player2Joined = false;
    private boolean isHost = true;
    private String roomCode = "";

    private UdpClient udpClient;
    private Consumer<String> roomUpdateListener;
    private final Consumer<String> lobbyUdpListener = this::handleLobbyUdpMessage;

    public RoomLobbyPanel(Main main) {
        this.main = main;
        setLayout(new BorderLayout());
        setBackground(DarkStageTheme.BG_BOT);
        backgroundImage = DarkStageTheme.getDuelStageArt();

        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setOpaque(false);
        topBar.setBorder(new EmptyBorder(20, 28, 12, 28));

        DarkStageTheme.StageButton backBtn = DarkStageTheme.StageButton.createSecondary("← LEAVE ROOM");
        backBtn.setPreferredSize(new Dimension(155, 40));
        backBtn.addActionListener(e -> leaveRoom());
        topBar.add(backBtn, BorderLayout.WEST);

        JPanel roomCenterBox = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 2));
        roomCenterBox.setOpaque(false);

        roomCodeLabel = new JLabel("ROOM #----");
        roomCodeLabel.setFont(DarkStageTheme.FONT_MONO_LG);
        roomCodeLabel.setForeground(DarkStageTheme.TEXT_MAIN);

        copyCodeBtn = DarkStageTheme.StageButton.createSecondary("COPY ID");
        copyCodeBtn.setFont(DarkStageTheme.FONT_MONO_SM);
        copyCodeBtn.setPreferredSize(new Dimension(96, 34));
        copyCodeBtn.addActionListener(e -> copyRoomCode());

        roomCenterBox.add(roomCodeLabel);
        roomCenterBox.add(copyCodeBtn);
        topBar.add(roomCenterBox, BorderLayout.CENTER);

        udpStatusLabel = new JLabel("UDP SYNC: CONNECTING...", SwingConstants.RIGHT);
        udpStatusLabel.setFont(DarkStageTheme.FONT_MONO_SM);
        udpStatusLabel.setForeground(DarkStageTheme.AMBER_TEXT);
        udpStatusLabel.setPreferredSize(new Dimension(210, 40));
        topBar.add(udpStatusLabel, BorderLayout.EAST);

        add(topBar, BorderLayout.NORTH);

        JPanel stageCenter = new JPanel(new GridBagLayout());
        stageCenter.setOpaque(false);

        GridBagConstraints sGbc = new GridBagConstraints();
        sGbc.gridy = 0;

        myRoleLabel = new JLabel("YOU  •  HOST", SwingConstants.CENTER);
        myNameLabel = new JLabel(Session.username, SwingConstants.CENTER);
        myStatusLabel = new JLabel("[ READY ]", SwingConstants.CENTER);
        JPanel myCard = buildGuitaristCard(
                myRoleLabel, myNameLabel, myStatusLabel,
                DarkStageTheme.BLUE_FILL, DarkStageTheme.BLUE_BORDER, DarkStageTheme.BLUE_TEXT
        );
        sGbc.gridx = 0;
        sGbc.insets = new Insets(10, 10, 10, 18);
        stageCenter.add(myCard, sGbc);

        JLabel vsBadge = new JLabel("VS", SwingConstants.CENTER);
        vsBadge.setFont(new Font("SansSerif", Font.BOLD, 28));
        vsBadge.setForeground(DarkStageTheme.TEXT_MUTED);
        sGbc.gridx = 1;
        sGbc.insets = new Insets(10, 8, 10, 8);
        stageCenter.add(vsBadge, sGbc);

        rivalRoleLabel = new JLabel("RIVAL  •  CHALLENGER", SwingConstants.CENTER);
        rivalNameLabel = new JLabel("Waiting...", SwingConstants.CENTER);
        rivalStatusLabel = new JLabel("[ WAITING ]", SwingConstants.CENTER);
        JPanel rivalCard = buildGuitaristCard(
                rivalRoleLabel, rivalNameLabel, rivalStatusLabel,
                DarkStageTheme.RED_FILL, DarkStageTheme.RED_BORDER, DarkStageTheme.RED_TEXT
        );
        sGbc.gridx = 2;
        sGbc.insets = new Insets(10, 18, 10, 10);
        stageCenter.add(rivalCard, sGbc);

        add(stageCenter, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new GridBagLayout());
        bottomPanel.setOpaque(false);
        bottomPanel.setBorder(new EmptyBorder(10, 20, 32, 20));

        GridBagConstraints bGbc = new GridBagConstraints();
        bGbc.gridx = 0;

        startBattleBtn = new DarkStageTheme.StageButton("SELECT SONG & START BATTLE ▶");
        startBattleBtn.setPreferredSize(new Dimension(340, 50));
        startBattleBtn.setEnabled(false);
        startBattleBtn.addActionListener(e -> {
            if (isHost && player2Joined) {
                main.goToMultiplayerSongSelect();
            }
        });
        bGbc.gridy = 0;
        bGbc.insets = new Insets(0, 0, 10, 0);
        bottomPanel.add(startBattleBtn, bGbc);

        bottomHintLabel = new JLabel("Menunggu lawan bergabung ke Room...", SwingConstants.CENTER);
        bottomHintLabel.setFont(DarkStageTheme.FONT_MONO_SM);
        bottomHintLabel.setForeground(DarkStageTheme.TEXT_MUTED);
        bGbc.gridy = 1;
        bGbc.insets = new Insets(0, 0, 0, 0);
        bottomPanel.add(bottomHintLabel, bGbc);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    private JPanel buildGuitaristCard(
            JLabel roleLbl, JLabel nameLbl, JLabel statusLbl,
            Color fill, Color border, Color accentText) {

        JPanel card = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                DarkStageTheme.enableQuality(g2);
                DarkStageTheme.drawPlaque(
                        g2, 0, 0, getWidth() - 5, getHeight() - 5, 11,
                        fill, border, true
                );
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setPreferredSize(new Dimension(300, 235));
        card.setBorder(new EmptyBorder(24, 22, 24, 22));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;

        roleLbl.setFont(DarkStageTheme.FONT_MONO_SM);
        roleLbl.setForeground(accentText);
        c.gridy = 0;
        c.insets = new Insets(0, 0, 22, 0);
        card.add(roleLbl, c);

        nameLbl.setFont(new Font("SansSerif", Font.BOLD, 28));
        nameLbl.setForeground(DarkStageTheme.TEXT_MAIN);
        c.gridy = 1;
        c.insets = new Insets(0, 0, 26, 0);
        card.add(nameLbl, c);

        statusLbl.setFont(DarkStageTheme.FONT_MONO_MD);
        statusLbl.setForeground(accentText);
        c.gridy = 2;
        c.insets = new Insets(0, 0, 0, 0);
        card.add(statusLbl, c);

        return card;
    }

    private void copyRoomCode() {
        if (roomCode == null || roomCode.isEmpty()) {
            return;
        }
        Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(roomCode), null);
        copyCodeBtn.setText("COPIED!");
        Timer reset = new Timer(1400, e -> copyCodeBtn.setText("COPY ID"));
        reset.setRepeats(false);
        reset.start();
    }

    public void setupRoom(String code, boolean host) {
        removeRoomListener();

        this.roomCode = code;
        this.isHost = host;
        this.player2Joined = false;

        Session.currentRoomCode = code;
        Session.isRoomHost = host;
        Session.opponentUsername = "";

        roomCodeLabel.setText("ROOM #" + roomCode);

        myRoleLabel.setText(isHost ? "YOU  •  HOST" : "YOU  •  CHALLENGER");
        myNameLabel.setText(Session.username);
        myStatusLabel.setText("[ CONNECTED ]");
        myStatusLabel.setForeground(DarkStageTheme.GREEN_TEXT);

        rivalRoleLabel.setText(isHost ? "RIVAL  •  CHALLENGER" : "RIVAL  •  HOST");
        rivalNameLabel.setText("Menunggu...");
        rivalStatusLabel.setText("[ WAITING ]");
        rivalStatusLabel.setForeground(DarkStageTheme.AMBER_TEXT);

        startBattleBtn.setVisible(isHost);
        startBattleBtn.setEnabled(false);
        bottomHintLabel.setText(isHost
                ? "Bagikan Room ID #" + roomCode + " ke lawan untuk memulai duel."
                : "Menunggu Host memilih lagu untuk memulai battle...");

        roomUpdateListener = message -> {
            if (message.startsWith("ROOM_UPDATE|")) {
                SwingUtilities.invokeLater(() -> handleRoomUpdate(message));
            } else if (message.startsWith("START_GAME|")) {
                SwingUtilities.invokeLater(() -> handleStartGame(message));
            } else if (message.startsWith("START_GAME_FAILED|")) {
                String reason = message.split("\\|", 2).length > 1
                        ? message.split("\\|", 2)[1]
                        : "Gagal memulai lagu.";
                SwingUtilities.invokeLater(() -> {
                    main.onStartMultiplayerFailed(reason);
                    bottomHintLabel.setForeground(DarkStageTheme.RED_TEXT);
                    bottomHintLabel.setText("Gagal memulai battle: " + reason);
                });
            }
        };

        TcpClient.getInstance().addMessageListener(roomUpdateListener);
        connectPersistentUdp();
    }

    private void handleRoomUpdate(String message) {
        try {
            String[] parts = message.split("\\|", 6);
            if (parts.length < 6) {
                return;
            }

            String updatedRoomId = parts[1].trim();
            if (!updatedRoomId.equals(roomCode)) {
                return;
            }

            int playerCount = Integer.parseInt(parts[2].trim());
            int maxPlayers = Integer.parseInt(parts[3].trim());
            int hostPlayerId = Integer.parseInt(parts[4].trim());
            String playerList = parts[5];

            this.isHost = (Session.userId == hostPlayerId);
            Session.isRoomHost = this.isHost;

            String hostName = "Host";
            String guestName = "";
            boolean guestFound = false;

            String[] players = playerList.split(",");
            for (String p : players) {
                String[] data = p.split(":", 2);
                if (data.length < 2) {
                    continue;
                }
                int pid = Integer.parseInt(data[0].trim());
                String uname = data[1].trim();
                if (pid == hostPlayerId) {
                    hostName = uname;
                } else {
                    guestName = uname;
                    guestFound = true;
                }
            }

            myRoleLabel.setText(isHost ? "YOU  •  HOST" : "YOU  •  CHALLENGER");
            myNameLabel.setText(Session.username);
            myStatusLabel.setText("[ READY ]");
            myStatusLabel.setForeground(DarkStageTheme.GREEN_TEXT);

            rivalRoleLabel.setText(isHost ? "RIVAL  •  CHALLENGER" : "RIVAL  •  HOST");

            if (isHost) {
                if (guestFound && playerCount >= 2) {
                    player2Joined = true;
                    Session.opponentUsername = guestName;
                    rivalNameLabel.setText(guestName);
                    rivalStatusLabel.setText("[ READY ]");
                    rivalStatusLabel.setForeground(DarkStageTheme.GREEN_TEXT);
                    bottomHintLabel.setForeground(DarkStageTheme.BLUE_TEXT);
                    bottomHintLabel.setText("Lawan siap! Klik tombol di atas untuk memilih lagu battle.");
                } else {
                    player2Joined = false;
                    Session.opponentUsername = "";
                    rivalNameLabel.setText("Menunggu...");
                    rivalStatusLabel.setText("[ WAITING ]");
                    rivalStatusLabel.setForeground(DarkStageTheme.AMBER_TEXT);
                    bottomHintLabel.setForeground(DarkStageTheme.TEXT_MUTED);
                    bottomHintLabel.setText("Bagikan Room ID #" + roomCode + " ke lawan untuk memulai duel.");
                }
            } else {
                player2Joined = playerCount >= 2;
                Session.opponentUsername = hostName;
                rivalNameLabel.setText(hostName);
                rivalStatusLabel.setText("[ HOST READY ]");
                rivalStatusLabel.setForeground(DarkStageTheme.GREEN_TEXT);
                bottomHintLabel.setForeground(DarkStageTheme.TEXT_SUB);
                bottomHintLabel.setText("Terhubung dengan Host (" + hostName + "). Menunggu Host memilih lagu...");
            }

            startBattleBtn.setVisible(isHost);
            startBattleBtn.setEnabled(isHost && playerCount >= 2 && playerCount <= maxPlayers);

        } catch (Exception e) {
            System.out.println("[ROOM] Gagal memproses ROOM_UPDATE: " + e.getMessage());
        }
    }

    private void removeRoomListener() {
        if (roomUpdateListener != null) {
            TcpClient.getInstance().removeMessageListener(roomUpdateListener);
            roomUpdateListener = null;
        }
    }

    private void leaveRoom() {
        removeRoomListener();
        if (udpClient != null) {
            udpClient.removeMessageListener(lobbyUdpListener);
            udpClient = null;
        }
        Session.closeSharedUdpClient();
        Session.opponentUsername = "";

        if (!TcpClient.getInstance().isConnected()) {
            main.showPanel("MULTIPLAYER_MENU");
            return;
        }

        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                return TcpClient.getInstance().sendAndReceive("LEAVE_ROOM");
            }

            @Override
            protected void done() {
                main.showPanel("MULTIPLAYER_MENU");
            }
        };
        worker.execute();
    }

    private void connectPersistentUdp() {
        UdpClient existing = Session.getSharedUdpClient();
        if (existing != null && existing.isRunning()) {
            this.udpClient = existing;
            this.udpClient.addMessageListener(lobbyUdpListener);
            udpStatusLabel.setForeground(DarkStageTheme.GREEN_TEXT);
            udpStatusLabel.setText("UDP SYNC: ● READY");
            return;
        }

        udpStatusLabel.setForeground(DarkStageTheme.AMBER_TEXT);
        udpStatusLabel.setText("UDP SYNC: CONNECTING...");

        SwingWorker<UdpClient, Void> worker = new SwingWorker<>() {
            @Override
            protected UdpClient doInBackground() throws Exception {
                String response = TcpClient.getInstance().sendAndReceive("GET_UDP_TOKEN");
                if (response == null || !response.startsWith("UDP_TOKEN|")) {
                    throw new Exception("Gagal mendapatkan UDP Token: " + response);
                }
                String token = response.substring("UDP_TOKEN|".length()).trim();
                UdpClient client = new UdpClient(Session.serverHost, Session.udpPort, token);
                if (!client.register()) {
                    client.disconnect();
                    throw new Exception("Registrasi UDP ditolak server.");
                }
                return client;
            }

            @Override
            protected void done() {
                try {
                    udpClient = get();
                    Session.setSharedUdpClient(udpClient);
                    udpClient.addMessageListener(lobbyUdpListener);
                    udpStatusLabel.setForeground(DarkStageTheme.GREEN_TEXT);
                    udpStatusLabel.setText("UDP SYNC: ● READY");
                    System.out.println("[UDP] Terhubung & siap dipertahankan ke Battle!");
                } catch (Exception e) {
                    udpStatusLabel.setForeground(DarkStageTheme.RED_TEXT);
                    udpStatusLabel.setText("UDP SYNC: RETRY ON START");
                    System.err.println("[UDP] Lobby connect warning: " + e.getMessage());
                }
            }
        };
        worker.execute();
    }

    public boolean sendStartSong(String beatmapPath) {
        try {
            String beatmapName = new File(beatmapPath).getName();
            if (!beatmapName.toLowerCase().endsWith(".json") || beatmapName.contains("|")) {
                return false;
            }
            TcpClient.getInstance().clearPendingResponses();
            TcpClient.getInstance().sendMessage("START_GAME|" + beatmapName);
            System.out.println("[TCP] Mengirim START_GAME: " + beatmapName);
            return true;
        } catch (Exception e) {
            System.err.println("[GAME] Gagal mengirim START_GAME: " + e.getMessage());
            return false;
        }
    }

    private void handleStartGame(String message) {
        String[] parts = message.split("\\|", 2);
        if (parts.length < 2) {
            return;
        }

        String beatmapName = parts[1].trim();
        File beatmap = new File("beatmaps", beatmapName);
        if (!beatmap.exists()) {
            main.onStartMultiplayerFailed("File lagu tidak ditemukan di komputer ini: " + beatmapName);
            JOptionPane.showMessageDialog(
                    this,
                    "File beatmap tidak ditemukan:\n" + beatmap.getPath(),
                    "Beatmap Missing",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        if (udpClient != null) {
            udpClient.removeMessageListener(lobbyUdpListener);
        }

        main.playMultiplayerGame(beatmap.getPath());
    }

    private void handleLobbyUdpMessage(String message) {
        String[] parts = message.split("\\|", 5);
        if (parts.length < 5 || !"EVENT".equals(parts[0])) {
            return;
        }
        String sender = parts[2];
        if (sender != null && !sender.isEmpty() && !sender.equalsIgnoreCase(Session.username)) {
            Session.opponentUsername = sender.trim();
        }
        if (!"START".equals(parts[3])) {
            return;
        }
        String beatmapPath = parts[4].trim();
        SwingUtilities.invokeLater(() -> {
            File beatmap = new File(beatmapPath);
            if (!beatmap.exists()) {
                beatmap = new File("beatmaps", new File(beatmapPath).getName());
            }
            if (!beatmap.exists()) {
                return;
            }
            if (udpClient != null) {
                udpClient.removeMessageListener(lobbyUdpListener);
            }
            main.playMultiplayerGame(beatmap.getPath());
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        DarkStageTheme.enableQuality(g2);
        DarkStageTheme.paintStageBackground(g2, getWidth(), getHeight(), backgroundImage, 0.50f);
        g2.dispose();
    }
}
