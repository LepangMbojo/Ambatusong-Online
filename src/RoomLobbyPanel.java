
import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;

public class RoomLobbyPanel extends JPanel {

    private final Main main;
    private Image backgroundImage;

    private JLabel roomCodeLabel;

    private JLabel player1Name;
    private JLabel player1Role;
    private JLabel player1Status;

    private JLabel player2Name;
    private JLabel player2Role;
    private JLabel player2Status;

    private JButton startBattle;

    private boolean player2Joined = false;
    private boolean isHost = true;
    private String roomCode = "";

    private UdpClient udpClient;

    private Consumer<String> roomUpdateListener;

    public RoomLobbyPanel(Main main) {
        this.main = main;
        setLayout(null);

        JButton testUdp = new JButton("TEST UDP");
        testUdp.setBounds(350, 495, 300, 40);

        testUdp.addActionListener(e -> {

            if (udpClient == null || !udpClient.isRunning()) {
                JOptionPane.showMessageDialog(
                        this,
                        "UDP belum terhubung!"
                );
                return;
            }

            try {
                udpClient.sendGameEvent("TEST|HELLO");

                System.out.println("[UDP] Test message terkirim!");

            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });

        add(testUdp);

        backgroundImage =
                new ImageIcon("beatmaps/MainAmba.png").getImage();

        JLabel title = new JLabel(
                "ROOM LOBBY",
                SwingConstants.CENTER
        );
        title.setFont(new Font("Poppins", Font.BOLD, 42));
        title.setForeground(Color.WHITE);
        title.setBounds(0, 35, 1000, 60);
        add(title);

        roomCodeLabel = new JLabel("", SwingConstants.CENTER);
        roomCodeLabel.setFont(new Font("Arial", Font.BOLD, 22));
        roomCodeLabel.setForeground(Color.YELLOW);
        roomCodeLabel.setBounds(0, 105, 1000, 40);
        add(roomCodeLabel);

        // Player 1 / Host
        JPanel player1 = createPlayerCard("PLAYER 1", "HOST", true);
        player1.setBounds(170, 190, 280, 170);
        add(player1);

        // Player 2 / Guest
        JPanel player2 = createPlayerCard("PLAYER 2", "GUEST", false);
        player2.setBounds(550, 190, 280, 170);
        add(player2);

        startBattle = new JButton("START BATTLE");
        startBattle.setBounds(350, 430, 300, 50);
        startBattle.setFont(new Font("Arial", Font.BOLD, 18));
        startBattle.setEnabled(false);

        startBattle.addActionListener(e -> {
            if (isHost && player2Joined) {
                main.goToMultiplayerSongSelect();
            }
        });

        add(startBattle);

        JButton back = new JButton("Kembali");
        back.setBounds(20, 20, 120, 35);
        back.addActionListener(e -> leaveRoom());
        add(back);
    }

    private JPanel createPlayerCard(
            String name,
            String role,
            boolean firstPlayer
    ) {
        JPanel panel = new JPanel(null);
        panel.setBackground(new Color(20, 30, 55, 220));
        panel.setBorder(
                BorderFactory.createLineBorder(Color.WHITE, 2)
        );

        JLabel nameLabel = new JLabel(
                name,
                SwingConstants.CENTER
        );
        nameLabel.setFont(new Font("Arial", Font.BOLD, 25));
        nameLabel.setForeground(Color.WHITE);
        nameLabel.setBounds(0, 25, 280, 35);
        panel.add(nameLabel);

        JLabel roleLabel = new JLabel(
                role,
                SwingConstants.CENTER
        );
        roleLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        roleLabel.setForeground(Color.LIGHT_GRAY);
        roleLabel.setBounds(0, 70, 280, 25);
        panel.add(roleLabel);

        JLabel statusLabel = new JLabel(
                "WAITING",
                SwingConstants.CENTER
        );
        statusLabel.setFont(new Font("Arial", Font.BOLD, 20));
        statusLabel.setForeground(Color.YELLOW);
        statusLabel.setBounds(0, 115, 280, 30);
        panel.add(statusLabel);

        if (firstPlayer) {
            player1Name = nameLabel;
            player1Role = roleLabel;
            player1Status = statusLabel;
        } else {
            player2Name = nameLabel;
            player2Role = roleLabel;
            player2Status = statusLabel;
        }

        return panel;
    }

    public void setupRoom(String code, boolean host) {

        // Lepaskan listener dari room sebelumnya.
        removeRoomListener();

        roomCode = code;
        isHost = host;
        player2Joined = false;

        roomCodeLabel.setText("ROOM ID: " + roomCode);

        player1Name.setText("PLAYER 1");
        player1Role.setText("HOST");
        player1Status.setText("WAITING");

        player2Name.setText("PLAYER 2");
        player2Role.setText("GUEST");
        player2Status.setText("WAITING");

        player1Status.setForeground(Color.YELLOW);
        player2Status.setForeground(Color.YELLOW);

        startBattle.setEnabled(false);

        // Dengarkan pesan ROOM_UPDATE dari TCP Server.
        roomUpdateListener = message -> {

    if (message.startsWith("ROOM_UPDATE|")) {

        SwingUtilities.invokeLater(
                () -> handleRoomUpdate(message)
        );

    } else if (message.startsWith("START_GAME|")) {

        SwingUtilities.invokeLater(
                () -> handleStartGame(message)
        );

    } else if (message.startsWith("START_GAME_FAILED|")) {

        SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(
                        this,
                        "Gagal memulai permainan: "
                                + message.split("\\|", 2)[1],
                        "Start Battle",
                        JOptionPane.WARNING_MESSAGE
                )
        );
    }
};

        TcpClient.getInstance().addMessageListener(
                roomUpdateListener
        );

        connectUdp();
    }

    private void handleRoomUpdate(String message) {

        try {
            String[] parts = message.split("\\|", 6);

            if (parts.length < 6) {
                System.out.println(
                        "[ROOM] Format ROOM_UPDATE tidak valid: "
                                + message
                );
                return;
            }

            String updatedRoomId = parts[1];

            if (!updatedRoomId.equals(roomCode)) {
                return;
            }

            int playerCount = Integer.parseInt(parts[2]);
            int maxPlayers = Integer.parseInt(parts[3]);
            int hostPlayerId = Integer.parseInt(parts[4]);

            String playerList = parts[5];

            String hostName = "PLAYER 1";
            String guestName = "PLAYER 2";

            boolean guestFound = false;

            String[] players = playerList.split(",");

            for (String player : players) {

                String[] data = player.split(":", 2);

                if (data.length < 2) {
                    continue;
                }

                int playerId = Integer.parseInt(data[0]);
                String username = data[1];

                if (playerId == hostPlayerId) {
                    hostName = username;
                } else {
                    guestName = username;
                    guestFound = true;
                }
            }

            player1Name.setText(hostName);
            player1Role.setText("HOST");
            player1Status.setText("CONNECTED");
            player1Status.setForeground(Color.GREEN);

            if (guestFound && playerCount >= 2) {

                player2Joined = true;

                player2Name.setText(guestName);
                player2Role.setText("GUEST");
                player2Status.setText("CONNECTED");
                player2Status.setForeground(Color.GREEN);

            } else {

                player2Joined = false;

                player2Name.setText("PLAYER 2");
                player2Role.setText("GUEST");
                player2Status.setText("WAITING");
                player2Status.setForeground(Color.YELLOW);
            }

            // Hanya host yang dapat memulai battle.
            startBattle.setEnabled(
                    isHost
                    && playerCount >= 2
                    && playerCount <= maxPlayers
            );

            System.out.println(
                    "[ROOM] Update diterima: " + message
            );

        } catch (Exception e) {
            System.out.println(
                    "[ROOM] Gagal memproses update: "
                            + e.getMessage()
            );
        }
    }

    private void removeRoomListener() {

        if (roomUpdateListener != null) {
            TcpClient.getInstance().removeMessageListener(
                    roomUpdateListener
            );

            roomUpdateListener = null;
        }
    }

    private void leaveRoom() {
        removeRoomListener();
        disconnectUdp();

        if (!TcpClient.getInstance().isConnected()) {
            main.showPanel("MULTIPLAYER_MENU");
            return;
        }

        SwingWorker<String, Void> worker =
                new SwingWorker<>() {

            @Override
            protected String doInBackground() throws Exception {
                return TcpClient.getInstance()
                        .sendAndReceive("LEAVE_ROOM");
            }

            @Override
            protected void done() {
                try {
                    System.out.println(
                            "[LEAVE ROOM] " + get()
                    );
                } catch (Exception e) {
                    System.out.println(
                            "[LEAVE ROOM] " + e.getMessage()
                    );
                }

                main.showPanel("MULTIPLAYER_MENU");
            }
        };

        worker.execute();
    }

    private void connectUdp() {
        if (udpClient != null && udpClient.isRunning()) {
            return;
        }
        
        SwingWorker<UdpClient, Void> worker =
                new SwingWorker<>() {

            @Override
            protected UdpClient doInBackground() throws Exception {

                // Meminta UDP Token melalui TCP.
                String response = TcpClient.getInstance()
                        .sendAndReceive("GET_UDP_TOKEN");

                if (!response.startsWith("UDP_TOKEN|")) {
                    throw new Exception(
                            "Gagal mendapatkan UDP Token: " + response
                    );
                }

                String token = response.substring(
                        "UDP_TOKEN|".length()
                );

                // Membuat koneksi UDP.
                UdpClient client = new UdpClient(
                        "100.101.38.13",
                        5001,
                        token
                );

                // Registrasi ke UDP Server.
                if (!client.register()) {
                    client.disconnect();
                    throw new Exception("Registrasi UDP gagal.");
                }

                return client;
            }

            @Override
            protected void done() {

                try {
                    udpClient = get();

                    udpClient.addMessageListener(
                            RoomLobbyPanel.this::handleLobbyUdpMessage
                    );

                    System.out.println(
                            "[UDP] Berhasil terhubung dan terdaftar!"
                    );

                } catch (Exception e) {

                    JOptionPane.showMessageDialog(
                            RoomLobbyPanel.this,
                            "Koneksi UDP gagal: " + e.getMessage()
                    );
                }
            }
        };

        worker.execute();
    }

    public boolean sendStartSong(String beatmapPath) {

    try {
        String beatmapName = new java.io.File(
                beatmapPath
        ).getName();

        if (!beatmapName.toLowerCase().endsWith(".json")
                || beatmapName.contains("|")) {

            System.out.println(
                    "[GAME] Nama beatmap tidak valid: " + beatmapName
            );

            return false;
        }

        TcpClient.getInstance().sendMessage(
                "START_GAME|" + beatmapName
        );

        System.out.println(
                "[TCP] Mengirim START_GAME: " + beatmapName
        );

        return true;

    } catch (Exception e) {

        System.err.println(
                "[GAME] Gagal mengirim START_GAME: "
                        + e.getMessage()
        );

        return false;
    }
}

private void handleStartGame(String message) {

    String[] parts = message.split("\\|", 2);

    if (parts.length < 2) {
        return;
    }

    String beatmapName = parts[1];

    java.io.File beatmap = new java.io.File(
            "beatmaps",
            beatmapName
    );

    if (!beatmap.exists()) {

        JOptionPane.showMessageDialog(
                this,
                "Beatmap tidak ditemukan:\n"
                        + beatmap.getPath(),
                "Beatmap Error",
                JOptionPane.ERROR_MESSAGE
        );

        return;
    }

    System.out.println(
            "[MULTIPLAYER] Memulai beatmap: "
                    + beatmap.getPath()
    );

    disconnectUdp();

    main.playMultiplayerGame(beatmap.getPath());
}

    private void handleLobbyUdpMessage(String message) {
        System.out.println("[MULTIPLAYER EVENT] " + message);

        String[] parts = message.split("\\|", 5);

        if (parts.length < 5) {
            return;
        }

        if (!parts[0].equals("EVENT")) {
            return;
        }

        String eventType = parts[3];

        if (!eventType.equals("START")) {
            return;
        }

        String beatmapPath = parts[4];

        SwingUtilities.invokeLater(() -> {

            java.io.File beatmap = new java.io.File(beatmapPath);

            if (!beatmap.exists()) {

                JOptionPane.showMessageDialog(
                        this,
                        "Beatmap tidak ditemukan:\n" + beatmapPath
                );

                return;
            }

            System.out.println(
                    "[MULTIPLAYER] Host memulai lagu: " + beatmapPath
            );

            disconnectUdp();

            main.playMultiplayerGame(beatmapPath);
        });
    }

    private void disconnectUdp() {
        if (udpClient != null) {
            udpClient.disconnect();
            udpClient = null;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (backgroundImage != null) {
            g.drawImage(
                    backgroundImage,
                    0, 0,
                    getWidth(), getHeight(),
                    this
            );

            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }
}
