import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;

public class MultiplayerGamePanel extends JPanel {

    private final Main main;

    private RhythmGame.GameEngine player;
    private RhythmGame.GameEngine opponent;

    private UdpClient udpClient;
    private Timer gameTimer;

    private long countdownStart;
    private boolean networkReady = false;
    private boolean gameStarted = false;
    private boolean resultShown = false;

    private volatile int opponentScore = 0;
    private volatile int opponentCombo = 0;
    private volatile String opponentName = "Menunggu pemain...";
    private volatile boolean opponentConnected = false;

    private int lastSentScore = -1;
    private int lastSentCombo = -1;

    private final Map<Integer, Integer> playerKeys = new HashMap<>();
    private final boolean[] playerHeld = new boolean[5];
    private final long[] playerLaneFlash = new long[5];
    private final long[] opponentLaneFlash = new long[5];

    // Status tombol yang sedang ditahan oleh lawan.
    private final boolean[] opponentHeld = new boolean[5];

    private static final long HIT_FLASH_DURATION = 150_000_000L;

    private final Color[] laneColors = {
            Color.RED, Color.CYAN, Color.GREEN,
            Color.YELLOW, Color.MAGENTA
    };

    private final int HIT_Y = 480;

    public MultiplayerGamePanel(Main main) {
        this.main = main;

        setLayout(null);
        setBackground(new Color(10, 10, 20));
        setFocusable(true);

        setupControls();

        gameTimer = new Timer(16, e -> updateBattle());

        addKeyListener(new KeyAdapter() {

            @Override
            public void keyPressed(KeyEvent e) {
                int key = e.getKeyCode();

                if (key == KeyEvent.VK_ESCAPE) {
                    stopBattle();
                    main.showPanel("ROOM_LOBBY");
                    return;
                }

                handlePlayerInput(key, true);
            }

            @Override
            public void keyReleased(KeyEvent e) {
                handlePlayerInput(e.getKeyCode(), false);
            }
        });
    }

    private void setupControls() {

        int[] keys = {
                KeyEvent.VK_S,
                KeyEvent.VK_D,
                KeyEvent.VK_J,
                KeyEvent.VK_K
        };

        for (int i = 0; i < keys.length; i++) {
            playerKeys.put(keys[i], i);
        }
    }


    private void sendInputEvent(String action, int lane) {

        if (udpClient == null || !udpClient.isRunning()) {
            return;
        }

        try {
            udpClient.sendGameEvent(
                    "INPUT|" + action + "|" + lane
            );
        } catch (IOException e) {
            System.err.println("[UDP] Gagal mengirim input: " + e.getMessage());
        }
    }

    public void startBattle(String beatmapPath) {

        stopBattle();

        try {
            player = new RhythmGame.GameEngine();

            player.loadBeatmap(beatmapPath);
            player.setShowSinglePlayerResult(false);

            opponent = new RhythmGame.GameEngine();

            opponent.loadBeatmap(beatmapPath);
            opponent.setShowSinglePlayerResult(false);
            opponent.setSoundEnabled(false);

            // Mengikuti audio clock pemain lokal.
            // Tidak memutar audio kedua kali.
            opponent.setSharedClock(player);
            gameStarted = false;
            resultShown = false;
            networkReady = false;

            opponentScore = 0;
            opponentCombo = 0;
            opponentName = "Menghubungkan...";
            opponentConnected = false;

            lastSentScore = -1;
            lastSentCombo = -1;

            java.util.Arrays.fill(opponentHeld, false);
            java.util.Arrays.fill(playerLaneFlash, 0);
            java.util.Arrays.fill(opponentLaneFlash, 0);

            countdownStart = 0;

            gameTimer.start();

            requestFocusInWindow();

            connectUdp();

        } catch (Exception e) {
            e.printStackTrace();

            JOptionPane.showMessageDialog(
                    this,
                    "Gagal memuat Multiplayer Battle: " + e.getMessage());

            stopBattle();
            main.showPanel("ROOM_LOBBY");
        }
    }

    private void connectUdp() {

        Thread connectionThread = new Thread(() -> {

            try {
                TcpClient tcp = TcpClient.getInstance();

                if (!tcp.isConnected()) {
                    throw new IOException("Koneksi TCP terputus.");
                }

                udpClient = new UdpClient(
                        "100.101.38.13",
                        5001,
                        getUdpToken(tcp));

                udpClient.addMessageListener(this::handleUdpMessage);

                if (!udpClient.register()) {
                    throw new IOException("Registrasi UDP gagal.");
                }

                SwingUtilities.invokeLater(() -> {

                    if (player == null) {
                        udpClient.disconnect();
                        return;
                    }

                    networkReady = true;

                    countdownStart = System.currentTimeMillis();

                    System.out.println("[MULTIPLAYER] UDP siap.");

                });

            } catch (Exception e) {

                System.err.println(
                        "[MULTIPLAYER] Koneksi UDP gagal: " + e.getMessage());

                SwingUtilities.invokeLater(() -> {

                    JOptionPane.showMessageDialog(
                            this,
                            "Gagal menghubungkan UDP:\n" + e.getMessage());

                    stopBattle();
                    main.showPanel("ROOM_LOBBY");

                });
            }

        }, "UDP-Connection");

        connectionThread.setDaemon(true);
        connectionThread.start();
    }

    private String getUdpToken(TcpClient tcp) throws IOException {

        String response = tcp.sendAndReceive("GET_UDP_TOKEN");

        if (response == null || !response.startsWith("UDP_TOKEN|")) {
            throw new IOException(
                    "Token UDP tidak valid: " + response);
        }

        return response.substring("UDP_TOKEN|".length());
    }

    private void handleUdpMessage(String message) {
        String[] parts = message.split("\\|", 5);

        if (parts.length < 5 || !parts[0].equals("EVENT")) {
            return;
        }

        String username = parts[2];
        String eventType = parts[3];
        String payload = parts[4];

        if (eventType.equals("STATE")) {

            try {
                String[] state = payload.split("\\|");

                if (state.length < 2) {
                    return;
                }

                int score = Integer.parseInt(state[0]);
                int combo = Integer.parseInt(state[1]);

                opponentName = username;
                opponentScore = score;
                opponentCombo = combo;
                opponentConnected = true;

            } catch (NumberFormatException e) {
                System.err.println("[UDP] Data STATE tidak valid: " + message);
            }

            return;
        }

        if (eventType.equals("INPUT")) {

            String[] inputData = payload.split("\\|");

            if (inputData.length < 2) {
                return;
            }

            String action = inputData[0];

            try {

                int lane = Integer.parseInt(inputData[1]);

                SwingUtilities.invokeLater(() -> {

                    if (!gameStarted || opponent == null) {
                        return;
                    }

                    if (lane < 0 || lane >= opponent.getLanes()) {
                        return;
                    }

                    if (action.equals("PRESS")) {
                        opponentHeld[lane] = true;

                        opponentLaneFlash[lane] =
                                System.nanoTime() + HIT_FLASH_DURATION;

                        opponent.handlePress(lane, true);

                    } else if (action.equals("RELEASE")) {

                        opponentHeld[lane] = false;

                        opponent.handleRelease(lane);
                    }
                });

            } catch (NumberFormatException e) {
                System.err.println("[UDP] Data INPUT tidak valid: " + message);
            }
        }
    }

    private void handlePlayerInput(int key, boolean pressed) {
        if (!gameStarted || player == null) {
            return;
        }

        Integer lane = playerKeys.get(key);

        if (lane == null) {
            return;
        }

        if (pressed) {

            if (!playerHeld[lane]) {

                playerHeld[lane] = true;

                player.handlePress(lane, true);
                playerLaneFlash[lane] =
                        System.nanoTime() + HIT_FLASH_DURATION;

                sendInputEvent("PRESS", lane);
            }

        } else {

            if (playerHeld[lane]) {

                playerHeld[lane] = false;

                // Input release lokal.
                player.handleRelease(lane);

                // Kirim release ke komputer lawan.
                sendInputEvent("RELEASE", lane);
            }
        }
    }

    private void updateBattle() {

        if (!networkReady || player == null) {
            repaint();
            return;
        }

        long elapsed = System.currentTimeMillis() - countdownStart;

        if (!gameStarted && elapsed >= 3000) {

            player.start();
            opponent.start();

            gameStarted = true;

            System.out.println("[MULTIPLAYER] Game dimulai.");
        }

        if (gameStarted) {

            player.update();
            opponent.update();

            sendPlayerState();

            if (player.isFinished()) {
                finishBattle();
            }
        }

        repaint();
    }

    private void sendPlayerState() {

        if (udpClient == null || !udpClient.isRunning()) {
            return;
        }

        int score = player.getScore();
        int combo = player.getCombo();

        if (score == lastSentScore && combo == lastSentCombo) {
            return;
        }

        lastSentScore = score;
        lastSentCombo = combo;

        try {

            udpClient.sendGameEvent(
                    "STATE|" + score + "|" + combo);

        } catch (IOException e) {

            System.err.println(
                    "[UDP] Gagal mengirim status: " + e.getMessage());
        }
    }

    private void finishBattle() {

        if (resultShown) {
            return;
        }

        resultShown = true;
        gameTimer.stop();

        int myScore = player.getScore();

        String result;

        if (myScore > opponentScore) {
            result = "SKOR KAMU LEBIH TINGGI!";
        } else if (myScore < opponentScore) {
            result = "SKOR LAWAN LEBIH TINGGI!";
        } else {
            result = "SKOR SEMENTARA SAMA!";
        }

        JOptionPane.showMessageDialog(
                this,
                "HASIL MULTIPLAYER\n\n" +
                        "KAMU: " + myScore + "\n" +
                        opponentName + ": " + opponentScore + "\n\n" +
                        result,
                "BATTLE RESULT",
                JOptionPane.INFORMATION_MESSAGE);

        stopBattle();
        main.showPanel("ROOM_LOBBY");
    }

    public void stopBattle() {

        if (gameTimer != null) {
            gameTimer.stop();
        }

        if (player != null) {
            player.stop();
            player = null;
        }

        if (opponent != null) {
            opponent.stop();
            opponent = null;
        }

        if (udpClient != null) {
            udpClient.disconnect();
            udpClient = null;
        }

        gameStarted = false;
        networkReady = false;
        resultShown = false;
    }

    @Override
    protected void paintComponent(Graphics g) {

        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        int w = getWidth();
        int h = getHeight();
        int half = w / 2;

        // Background utama.
        GradientPaint bg = new GradientPaint(
                0, 0, new Color(8, 12, 30),
                w, h, new Color(25, 10, 35)
        );

        g2.setPaint(bg);
        g2.fillRect(0, 0, w, h);

        // Panel pemain kiri dan kanan.
        g2.setColor(new Color(15, 35, 55, 210));
        g2.fillRoundRect(12, 12, half - 22, h - 24, 22, 22);

        g2.setColor(new Color(50, 20, 50, 210));
        g2.fillRoundRect(half + 10, 12, half - 22, h - 24, 22, 22);

        // Garis pemisah.
        g2.setColor(new Color(100, 220, 255, 150));
        g2.setStroke(new BasicStroke(2));
        g2.drawLine(half, 15, half, h - 15);

        if (player != null) {
            drawLocalPlayer(g2, player, 0, half);
            drawOpponent(g2, opponent, half, half);
        }

        // Countdown.
        if (!gameStarted) {
            drawCountdown(g2);
        }

        g2.dispose();
    }

    private void drawLocalPlayer(
            Graphics2D g,
            RhythmGame.GameEngine engine,
            int offsetX,
            int width) {

        drawBattleSide(
                g,
                engine,
                offsetX,
                width,
                "PLAYER 1",
                new Color(0, 220, 255),
                true
        );
    }

    private void drawOpponent(
            Graphics2D g,
            RhythmGame.GameEngine engine,
            int offsetX,
            int width) {

        drawBattleSide(
                g,
                engine,
                offsetX,
                width,
                opponentName,
                new Color(255, 80, 180),
                false
        );
    }

    
    private void drawBattleSide(
            Graphics2D g,
            RhythmGame.GameEngine engine,
            int offsetX,
            int width,
            String playerTitle,
            Color accent,
            boolean localPlayer) {

        int lanes = engine != null ? engine.getLanes() : 4;

        int boardTop = 165;
        int boardBottom = HIT_Y;
        int boardHeight = boardBottom - boardTop;

        long now = System.nanoTime();

        Graphics2D g2 = (Graphics2D) g.create();

        // ==========================================
        // HEADER PEMAIN
        // ==========================================

        g2.setFont(new Font("Arial", Font.BOLD, 23));
        g2.setColor(accent);

        drawCentered(g2, playerTitle, offsetX, 43, width);

        g2.setFont(new Font("Arial", Font.BOLD, 11));

        String status = localPlayer
                ? (networkReady ? "● CONNECTED" : "● CONNECTING")
                : (opponentConnected ? "● CONNECTED" : "● WAITING");

        g2.setColor(localPlayer
                ? (networkReady ? new Color(80, 255, 150) : Color.ORANGE)
                : (opponentConnected ? new Color(80, 255, 150) : Color.ORANGE));

        drawCentered(g2, status, offsetX, 65, width);

        // ==========================================
        // SCORE DAN COMBO
        // ==========================================

        int score = localPlayer
                ? (engine != null ? engine.getScore() : 0)
                : opponentScore;

        int combo = localPlayer
                ? (engine != null ? engine.getCombo() : 0)
                : opponentCombo;

        g2.setFont(new Font("Arial", Font.BOLD, 27));
        g2.setColor(Color.WHITE);

        drawCentered(
                g2,
                String.format("%,d", score),
                offsetX,
                105,
                width
        );

        g2.setFont(new Font("Arial", Font.BOLD, 14));
        g2.setColor(accent);

        drawCentered(
                g2,
                combo + " COMBO",
                offsetX,
                130,
                width
        );

        // ==========================================
        // LANE DIMENSIONS
        // ==========================================

        int laneWidth = Math.min(65, (width - 36) / lanes);

        int startX = offsetX + (width - laneWidth * lanes) / 2;

        // Batasi gambar agar note tidak keluar dari area permainan.
        g2.clipRect(
                offsetX + 8,
                boardTop,
                width - 16,
                boardHeight + 45
        );

        // ==========================================
        // BACKGROUND LANE
        // ==========================================

        for (int i = 0; i < lanes; i++) {

            int x = startX + i * laneWidth;

            Color laneColor = laneColors[i % laneColors.length];

            boolean held = localPlayer
                    ? (i < playerHeld.length && playerHeld[i])
                    : (i < opponentHeld.length && opponentHeld[i]);

            long flashUntil = localPlayer
                    ? playerLaneFlash[i]
                    : opponentLaneFlash[i];

            boolean flashing = now < flashUntil;

            // Warna dasar lane.
            g2.setColor(new Color(255, 255, 255, 12));

            g2.fillRoundRect(
                    x + 2,
                    boardTop,
                    laneWidth - 4,
                    boardHeight,
                    8,
                    8
            );

            // Efek saat tombol ditekan.
            if (held || flashing) {

                int alpha = held ? 75 : 110;

                g2.setColor(new Color(
                        laneColor.getRed(),
                        laneColor.getGreen(),
                        laneColor.getBlue(),
                        alpha
                ));

                g2.fillRoundRect(
                        x + 2,
                        boardTop,
                        laneWidth - 4,
                        boardHeight,
                        8,
                        8
                );
            }

            // Garis pembatas lane.
            g2.setColor(new Color(
                    laneColor.getRed(),
                    laneColor.getGreen(),
                    laneColor.getBlue(),
                    110
            ));

            g2.setStroke(new BasicStroke(1.2f));

            g2.drawRoundRect(
                    x + 2,
                    boardTop,
                    laneWidth - 4,
                    boardHeight,
                    8,
                    8
            );
        }

        // ==========================================
        // NOTE RENDERING
        // ==========================================

        if (engine != null && gameStarted) {

            double currentTime = engine.getAudioTime();
            double approachTime = engine.getApproachTime();

            if (approachTime > 0) {

                double speed = boardHeight / approachTime;

                for (RhythmGame.Note note : engine.getNotes()) {

                    if (note.isMissed() || note.isHit()) {
                        continue;
                    }

                    int lane = note.getLane();

                    if (lane < 0 || lane >= lanes) {
                        continue;
                    }

                    double timeDiff = note.getTime() - currentTime;

                    if (!(note instanceof RhythmGame.HoldNote)
                            && (timeDiff > approachTime || timeDiff < -1.0)) {
                        continue;
                    }

                    int x = startX + lane * laneWidth;

                    int y = (int) (HIT_Y - timeDiff * speed);

                    Color noteColor = laneColors[lane % laneColors.length];

                    // ==================================
                    // HOLD NOTE
                    // ==================================

                    if (note instanceof RhythmGame.HoldNote) {

                        RhythmGame.HoldNote hold =
                                (RhythmGame.HoldNote) note;

                        int tailLength = (int) (hold.getLength() * speed);

                        int tailY = y - tailLength;

                        // Jika sedang ditahan, kepala note
                        // tetap berada di garis judgement.
                        if (hold.isHolding) {

                            y = HIT_Y;

                            double endTime =
                                    hold.getTime() + hold.getLength();

                            double remainingTime = endTime - currentTime;

                            tailLength = Math.max(
                                    0,
                                    (int) (remainingTime * speed)
                            );

                            tailY = y - tailLength;
                        }

                        // Badan Hold Note.
                        if (tailLength > 0) {

                            // Glow badan Hold Note.
                            g2.setColor(new Color(
                                    noteColor.getRed(),
                                    noteColor.getGreen(),
                                    noteColor.getBlue(),
                                    65
                            ));

                            g2.fillRoundRect(
                                    x + 9,
                                    tailY - 3,
                                    laneWidth - 18,
                                    tailLength + 6,
                                    12,
                                    12
                            );

                            // Badan utama.
                            g2.setColor(noteColor.darker());

                            g2.fillRoundRect(
                                    x + 13,
                                    tailY,
                                    laneWidth - 26,
                                    tailLength,
                                    8,
                                    8
                            );

                            // Garis badan.
                            g2.setColor(noteColor);

                            g2.setStroke(new BasicStroke(2));

                            g2.drawRoundRect(
                                    x + 13,
                                    tailY,
                                    laneWidth - 26,
                                    tailLength,
                                    8,
                                    8
                            );
                        }
                    }

                    // ==================================
                    // GLOW KEPALA NOTE
                    // ==================================

                    g2.setColor(new Color(
                            noteColor.getRed(),
                            noteColor.getGreen(),
                            noteColor.getBlue(),
                            75
                    ));

                    g2.fillRoundRect(
                            x,
                            y - 15,
                            laneWidth,
                            30,
                            12,
                            12
                    );

                    // ==================================
                    // KEPALA NOTE
                    // ==================================

                    g2.setColor(noteColor);

                    g2.fillRoundRect(
                            x + 7,
                            y - 9,
                            laneWidth - 14,
                            18,
                            8,
                            8
                    );

                    g2.setColor(Color.WHITE);

                    g2.setStroke(new BasicStroke(1.5f));

                    g2.drawRoundRect(
                            x + 7,
                            y - 9,
                            laneWidth - 14,
                            18,
                            8,
                            8
                    );
                }
            }
        }

        // ==========================================
        // JUDGEMENT LINE
        // ==========================================

        g2.setColor(new Color(
                accent.getRed(),
                accent.getGreen(),
                accent.getBlue(),
                70
        ));

        g2.fillRoundRect(
                startX,
                HIT_Y - 5,
                laneWidth * lanes,
                10,
                8,
                8
        );

        g2.setColor(accent);

        g2.setStroke(new BasicStroke(2.5f));

        g2.drawLine(
                startX,
                HIT_Y,
                startX + laneWidth * lanes,
                HIT_Y
        );

        // ==========================================
        // KEY INDICATOR
        // ==========================================

        String[] keys = {"S", "D", "J", "K", "L"};

        for (int i = 0; i < lanes; i++) {

            int x = startX + i * laneWidth;

            boolean held = localPlayer
                    ? (i < playerHeld.length && playerHeld[i])
                    : (i < opponentHeld.length && opponentHeld[i]);

            g2.setColor(held ? accent : new Color(35, 40, 55));

            g2.fillRoundRect(
                    x + 7,
                    HIT_Y + 12,
                    laneWidth - 14,
                    28,
                    8,
                    8
            );

            g2.setColor(held ? Color.WHITE : accent);

            g2.setFont(new Font("Arial", Font.BOLD, 14));

            drawCentered(
                    g2,
                    keys[i],
                    x,
                    HIT_Y + 32,
                    laneWidth
            );
        }

        g2.dispose();
    }


    private void drawCountdown(Graphics2D g) {

        if (!networkReady) {
            return;
        }

        double elapsed = (System.currentTimeMillis() - countdownStart) / 1000.0;

        int number = 3 - (int) elapsed;

        String text = number > 0
                ? String.valueOf(number)
                : "START!";

        g.setFont(new Font("Arial", Font.BOLD, 90));
        g.setColor(Color.YELLOW);

        drawCentered(g, text, 0, 300, getWidth());
    }

    private void drawCentered(
            Graphics2D g,
            String text,
            int x,
            int y,
            int width) {

        FontMetrics fm = g.getFontMetrics();

        int textX = x + (width - fm.stringWidth(text)) / 2;

        g.drawString(text, textX, y);
    }
}