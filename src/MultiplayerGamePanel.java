import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.*;

public class MultiplayerGamePanel extends JPanel {

    private final Main main;

    private RhythmGame.GameEngine player;
    private RhythmGame.GameEngine opponent;
    private Image backgroundImage;

    private final HighwayRenderer playerHighway = new HighwayRenderer();
    private final HighwayRenderer opponentHighway = new HighwayRenderer();

    private UdpClient udpClient;
    private Consumer<String> udpListener;
    private final Timer gameTimer;

    private long countdownStartMs = 0L;
    private volatile boolean networkReady = false;
    private volatile boolean gameStarted = false;
    private volatile boolean resultShown = false;

    private volatile int opponentScore = 0;
    private volatile int opponentCombo = 0;
    private volatile int opponentMaxCombo = 0;
    private volatile String opponentName = "Rival";
    private volatile boolean opponentConnected = false;

    private int lastSentScore = -1;
    private int lastSentCombo = -1;
    private long lastHeartbeatSentMs = 0L;

    private double displayedTugRatio = 0.5;

    private final Map<Integer, Integer> playerKeys = new HashMap<>();
    private final boolean[] playerHeld = new boolean[5];
    private final boolean[] opponentHeld = new boolean[5];

    public MultiplayerGamePanel(Main main) {
        this.main = main;

        setLayout(null);
        setBackground(DarkStageTheme.BG_BOT);
        setFocusable(true);

        gameTimer = new Timer(8, e -> updateBattle());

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

    private void rebuildKeymap(int lanes) {
        playerKeys.clear();
        int[] codes = Session.getKeyCodes(lanes);
        for (int i = 0; i < codes.length && i < lanes; i++) {
            playerKeys.put(codes[i], i);
        }
    }

    public void startBattle(String beatmapPath) {
        stopBattle();

        try {
            playerHighway.reset();
            opponentHighway.reset();

            player = new RhythmGame.GameEngine();
            player.loadBeatmap(beatmapPath, true);
            player.setShowSinglePlayerResult(false);

            opponent = new RhythmGame.GameEngine();
            opponent.loadBeatmap(beatmapPath, false);
            opponent.setShowSinglePlayerResult(false);
            opponent.setSoundEnabled(false);
            opponent.setPassiveVisualMode(true);
            opponent.setSharedClock(player);

            backgroundImage = DarkStageTheme.getDuelStageArt();

            int lanes = player.getLanes();
            rebuildKeymap(lanes);

            player.setJudgementCallback((lane, judgement) -> {
                if (judgement == RhythmGame.Judgement.MISS) {
                    playerHighway.triggerCallout("MISS", DarkStageTheme.RED_TEXT);
                } else {
                    Color rim = DarkStageTheme.FRET_RIM[Math.max(0, lane) % DarkStageTheme.FRET_RIM.length];
                    playerHighway.triggerHitEffect(lane, lanes, judgement.name(), rim);
                }
            });

            gameStarted = false;
            resultShown = false;
            networkReady = false;

            opponentScore = 0;
            opponentCombo = 0;
            opponentMaxCombo = 0;
            displayedTugRatio = 0.5;

            if (Session.opponentUsername != null && !Session.opponentUsername.trim().isEmpty()) {
                opponentName = Session.opponentUsername.trim();
                opponentConnected = true;
            } else {
                opponentName = "Menunggu lawan...";
                opponentConnected = false;
            }

            lastSentScore = -1;
            lastSentCombo = -1;
            lastHeartbeatSentMs = 0L;

            Arrays.fill(playerHeld, false);
            Arrays.fill(opponentHeld, false);

            countdownStartMs = 0L;
            gameTimer.start();
            requestFocusInWindow();

            attachOrConnectUdp();

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(
                    this,
                    "Gagal memuat Multiplayer Battle:\n" + e.getMessage(),
                    "Battle Error",
                    JOptionPane.ERROR_MESSAGE
            );
            stopBattle();
            main.showPanel("ROOM_LOBBY");
        }
    }

    private void attachOrConnectUdp() {
        udpListener = this::handleUdpMessage;

        UdpClient shared = Session.getSharedUdpClient();
        if (shared != null && shared.isRunning()) {
            this.udpClient = shared;
            this.udpClient.addMessageListener(udpListener);
            this.networkReady = true;
            this.countdownStartMs = System.currentTimeMillis();
            RhythmGame.SFXManager.play("start");
            sendHeartbeatForce();
            System.out.println("[MULTIPLAYER] Menggunakan sesi UDP persisten dari Lobby.");
            return;
        }

        Thread connectionThread = new Thread(() -> {
            try {
                TcpClient tcp = TcpClient.getInstance();
                if (!tcp.isConnected()) {
                    throw new IOException("Koneksi TCP terputus.");
                }

                String token = requestUdpToken(tcp);
                UdpClient freshClient = new UdpClient(Session.serverHost, Session.udpPort, token);
                freshClient.addMessageListener(udpListener);

                if (!freshClient.register()) {
                    freshClient.disconnect();
                    throw new IOException("Registrasi UDP ditolak server.");
                }

                Session.setSharedUdpClient(freshClient);

                SwingUtilities.invokeLater(() -> {
                    if (player == null) {
                        return;
                    }
                    this.udpClient = freshClient;
                    this.networkReady = true;
                    this.countdownStartMs = System.currentTimeMillis();
                    RhythmGame.SFXManager.play("start");
                    sendHeartbeatForce();
                    System.out.println("[MULTIPLAYER] UDP baru siap.");
                });

            } catch (Exception e) {
                System.err.println("[MULTIPLAYER] Koneksi UDP gagal: " + e.getMessage());
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(
                            this,
                            "Gagal menghubungkan UDP:\n" + e.getMessage(),
                            "UDP Error",
                            JOptionPane.WARNING_MESSAGE
                    );
                    stopBattle();
                    main.showPanel("ROOM_LOBBY");
                });
            }
        }, "UDP-Battle-Connect");

        connectionThread.setDaemon(true);
        connectionThread.start();
    }

    private String requestUdpToken(TcpClient tcp) throws IOException {
        String response = tcp.sendAndReceive("GET_UDP_TOKEN");
        if (response == null || !response.startsWith("UDP_TOKEN|")) {
            throw new IOException("Token UDP tidak valid: " + response);
        }
        return response.substring("UDP_TOKEN|".length());
    }

    private void sendInputEvent(String action, int lane) {
        if (udpClient == null || !udpClient.isRunning()) {
            return;
        }
        try {

            udpClient.sendGameEvent("INPUT|" + action + "|" + lane);
        } catch (IOException e) {
            System.err.println("[UDP] Gagal mengirim input: " + e.getMessage());
        }
    }

    private void sendHeartbeatForce() {
        if (udpClient == null || !udpClient.isRunning()) {
            return;
        }
        int sc = player != null ? player.getScore() : 0;
        int cb = player != null ? player.getCombo() : 0;
        lastSentScore = sc;
        lastSentCombo = cb;
        lastHeartbeatSentMs = System.currentTimeMillis();
        try {
            udpClient.sendGameEvent("STATE|" + sc + "|" + cb);
        } catch (IOException ignored) {
        }
    }

    private void sendPlayerStatePeriodic() {
        if (udpClient == null || !udpClient.isRunning() || player == null) {
            return;
        }

        int score = player.getScore();
        int combo = player.getCombo();
        long now = System.currentTimeMillis();

        boolean changed = (score != lastSentScore || combo != lastSentCombo);
        boolean heartbeatDue = (now - lastHeartbeatSentMs >= 300L);

        if (!changed && !heartbeatDue) {
            return;
        }

        lastSentScore = score;
        lastSentCombo = combo;
        lastHeartbeatSentMs = now;

        try {
            udpClient.sendGameEvent("STATE|" + score + "|" + combo);
        } catch (IOException e) {
            System.err.println("[UDP] Gagal mengirim STATE: " + e.getMessage());
        }
    }

    private void handleUdpMessage(String message) {
        String[] parts = message.split("\\|", 5);
        if (parts.length < 5 || !parts[0].equals("EVENT")) {
            return;
        }

        String senderUser = parts[2];
        String eventType = parts[3];
        String payload = parts[4];

        if (senderUser != null && senderUser.equalsIgnoreCase(Session.username)) {
            return;
        }

        if (senderUser != null && !senderUser.trim().isEmpty()) {
            opponentName = senderUser.trim();
            Session.opponentUsername = opponentName;
            opponentConnected = true;
        }

        if ("STATE".equals(eventType)) {
            try {
                String[] state = payload.split("\\|");
                if (state.length < 2) {
                    return;
                }
                int newScore = Integer.parseInt(state[0].trim());
                int newCombo = Integer.parseInt(state[1].trim());

                int prevScore = opponentScore;
                int prevCombo = opponentCombo;

                opponentScore = newScore;
                opponentCombo = newCombo;
                if (newCombo > opponentMaxCombo) {
                    opponentMaxCombo = newCombo;
                }

                SwingUtilities.invokeLater(() -> reconcileOpponentState(prevScore, prevCombo, newScore, newCombo));

            } catch (NumberFormatException e) {
                System.err.println("[UDP] Data STATE tidak valid: " + message);
            }
            return;
        }

        if ("INPUT".equals(eventType)) {
            String[] inputData = payload.split("\\|");
            if (inputData.length < 2) {
                return;
            }
            String action = inputData[0].trim();
            try {
                int lane = Integer.parseInt(inputData[1].trim());
                SwingUtilities.invokeLater(() -> applyOpponentVisualInput(action, lane));
            } catch (NumberFormatException e) {
                System.err.println("[UDP] Data INPUT tidak valid: " + message);
            }
        }
    }

    private void applyOpponentVisualInput(String action, int lane) {
        if (opponent == null) {
            return;
        }
        int lanes = opponent.getLanes();
        if (lane < 0 || lane >= lanes) {
            return;
        }

        if ("PRESS".equals(action)) {
            opponentHeld[lane] = true;
            if (!gameStarted) {
                return;
            }

            double now = opponent.getAudioTime();
            RhythmGame.Note best = null;
            double minDiff = Double.MAX_VALUE;

            for (RhythmGame.Note n : opponent.getNotes()) {
                if (n.getLane() == lane && !n.isHit() && !n.isMissed()) {
                    if (n instanceof RhythmGame.HoldNote && ((RhythmGame.HoldNote) n).isHolding) {
                        continue;
                    }
                    double d = Math.abs(n.getTime() - now);
                    if (d < minDiff) {
                        minDiff = d;
                        best = n;
                    }
                }
            }

            if (best != null && minDiff <= 0.85) {
                Color rim = DarkStageTheme.FRET_RIM[lane % DarkStageTheme.FRET_RIM.length];
                String callout = minDiff <= 0.16 ? "PERFECT" : "GOOD";
                if (best instanceof RhythmGame.HoldNote) {
                    ((RhythmGame.HoldNote) best).isHolding = true;
                } else {
                    best.markHitExternally();
                }
                opponentHighway.triggerHitEffect(lane, lanes, callout, rim);
            }

        } else if ("RELEASE".equals(action)) {
            opponentHeld[lane] = false;
            if (!gameStarted) {
                return;
            }
            for (RhythmGame.Note n : opponent.getNotes()) {
                if (n.getLane() == lane && n instanceof RhythmGame.HoldNote) {
                    RhythmGame.HoldNote hn = (RhythmGame.HoldNote) n;
                    if (hn.isHolding) {
                        hn.markHitExternally();
                        Color rim = DarkStageTheme.FRET_RIM[lane % DarkStageTheme.FRET_RIM.length];
                        opponentHighway.triggerHitEffect(lane, lanes, "PERFECT", rim);
                    }
                }
            }
        }
    }

    private void reconcileOpponentState(int prevScore, int prevCombo, int newScore, int newCombo) {
        if (!gameStarted || opponent == null) {
            return;
        }
        if (newCombo == 0 && prevCombo > 0) {
            opponentHighway.triggerCallout("MISS", DarkStageTheme.RED_TEXT);
            return;
        }
        if (newCombo > prevCombo) {
            double now = opponent.getAudioTime();

            RhythmGame.Note candidate = null;
            double bestAbs = Double.MAX_VALUE;
            for (RhythmGame.Note n : opponent.getNotes()) {
                if (!n.isHit() && !n.isMissed()) {
                    double diff = n.getTime() - now;
                    if (diff >= -0.80 && diff <= 0.35 && Math.abs(diff) < bestAbs) {
                        bestAbs = Math.abs(diff);
                        candidate = n;
                    }
                }
            }
            String judge = (newScore - prevScore) >= 250 ? "PERFECT" : "GOOD";
            if (candidate != null) {
                int lane = candidate.getLane();
                if (candidate instanceof RhythmGame.HoldNote) {
                    ((RhythmGame.HoldNote) candidate).isHolding = true;
                } else {
                    candidate.markHitExternally();
                }
                Color rim = DarkStageTheme.FRET_RIM[lane % DarkStageTheme.FRET_RIM.length];
                opponentHighway.triggerHitEffect(lane, opponent.getLanes(), judge, rim);
            } else {
                opponentHighway.triggerCallout(judge, DarkStageTheme.RED_TEXT);
            }
        }
    }

    private void handlePlayerInput(int key, boolean pressed) {
        Integer lane = playerKeys.get(key);
        if (lane == null || lane < 0 || lane >= playerHeld.length) {
            return;
        }

        if (pressed) {
            if (!playerHeld[lane]) {
                playerHeld[lane] = true;
                if (gameStarted && player != null) {
                    player.handlePress(lane, true);
                }
                sendInputEvent("PRESS", lane);
            }
        } else {
            if (playerHeld[lane]) {
                playerHeld[lane] = false;
                if (gameStarted && player != null) {
                    player.handleRelease(lane);
                }
                sendInputEvent("RELEASE", lane);
            }
        }
    }

    private void updateBattle() {
        if (!networkReady || player == null) {
            repaint();
            return;
        }

        long elapsedMs = System.currentTimeMillis() - countdownStartMs;

        if (!gameStarted) {

            sendPlayerStatePeriodic();
            if (elapsedMs >= 3000L) {
                player.start();
                opponent.start();
                gameStarted = true;
                sendHeartbeatForce();
                System.out.println("[MULTIPLAYER] Battle dimulai!");
            }
        }

        if (gameStarted) {
            player.update();
            opponent.update();
            sendPlayerStatePeriodic();

            int diff = player.getScore() - opponentScore;
            double target = Math.max(0.15, Math.min(0.85, 0.5 + (diff / 25000.0)));
            displayedTugRatio += (target - displayedTugRatio) * 0.14;

            if (player.isFinished()) {
                finishBattle();
            }
        }

        repaint();
    }

    private void finishBattle() {
        if (resultShown || player == null) {
            return;
        }
        resultShown = true;
        gameTimer.stop();

        sendHeartbeatForce();
        sendHeartbeatForce();

        RhythmGame.ScoreManager sm = player.getScoreManager();
        int myScore = sm.getScore();
        int myMaxCombo = sm.getMaxCombo();
        int myPerfect = sm.getPerfectCount();
        int myGood = sm.getGoodCount();
        int myMiss = sm.getMissCount();
        double myAcc = sm.getAccuracy();
        String myGrade = sm.computeGrade();
        String songTitle = player.getSongTitle();

        int rivalScore = opponentScore;
        int rivalMaxCombo = Math.max(opponentMaxCombo, opponentCombo);
        String rivalUser = opponentName;

        stopBattle();

        Main.showMultiplayerResult(
                songTitle,
                myScore,
                myMaxCombo,
                myPerfect,
                myGood,
                myMiss,
                myAcc,
                myGrade,
                rivalUser,
                rivalScore,
                rivalMaxCombo
        );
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

        if (udpClient != null && udpListener != null) {
            udpClient.removeMessageListener(udpListener);
        }
        udpListener = null;
        udpClient = null;

        gameStarted = false;
        networkReady = false;
        resultShown = false;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        DarkStageTheme.enableQuality(g2);

        int w = getWidth();
        int h = getHeight();
        int half = w / 2;

        DarkStageTheme.paintStageBackground(g2, w, h, backgroundImage, 0.28f);

        g2.setColor(new Color(0x23, 0x28, 0x34));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawLine(half, 58, half, h - 16);

        if (player != null && opponent != null) {
            double elapsedSec = networkReady
                    ? (System.currentTimeMillis() - countdownStartMs) / 1000.0
                    : 0.0;
            double renderTime = gameStarted
                    ? player.getAudioTime()
                    : (networkReady ? (elapsedSec - 3.0) : -3.0);

            drawTopBattleBar(g2, w, renderTime);

            int lanes = player.getLanes();
            String[] keys = Session.getKeyLabels(lanes);

            int topY = Math.max(122, (int) (h * 0.19));
            int botY = h - Math.max(54, (int) (h * 0.09));
            int botW = Math.min((int) (half * 0.78), lanes == 5 ? 360 : 320);

            drawPlayerHeader(
                    g2,
                    20,
                    54,
                    half - 34,
                    "YOU  •  " + Session.username,
                    networkReady ? "● LIVE" : "● SYNCING",
                    player.getScore(),
                    player.getCombo(),
                    player.getScoreManager().getMultiplier(),
                    true
            );

            playerHighway.render(
                    g2,
                    half / 2,
                    botW,
                    topY,
                    botY,
                    lanes,
                    DarkStageTheme.BLUE_BORDER,
                    playerHeld,
                    keys,
                    player.getNotes(),
                    renderTime,
                    player.getApproachTime()
            );

            drawPlayerHeader(
                    g2,
                    half + 14,
                    54,
                    half - 34,
                    opponentName + "  •  RIVAL",
                    opponentConnected ? "● LIVE" : "● WAITING",
                    opponentScore,
                    opponentCombo,
                    Math.min(4, 1 + (opponentCombo / 10)),
                    false
            );

            opponentHighway.render(
                    g2,
                    half + half / 2,
                    botW,
                    topY,
                    botY,
                    lanes,
                    DarkStageTheme.RED_BORDER,
                    opponentHeld,
                    keys,
                    opponent.getNotes(),
                    renderTime,
                    opponent.getApproachTime()
            );
        }

        if (!gameStarted) {
            drawBattleCountdown(g2, w, h);
        }

        g2.dispose();
    }

    private void drawTopBattleBar(Graphics2D g2, int w, double renderTime) {

        double dur = Math.max(1.0, player.getDurationSeconds());
        double cur = Math.max(0.0, Math.min(dur, renderTime));
        g2.setColor(new Color(0x18, 0x1C, 0x24));
        g2.fillRect(0, 0, w, 4);
        g2.setColor(DarkStageTheme.BLUE_BORDER);
        g2.fillRect(0, 0, (int) ((cur / dur) * w), 4);

        int barW = Math.min(540, w - 48);
        int barX = (w - barW) / 2;
        int barY = 12;
        int barH = 28;

        DarkStageTheme.drawPlaque(
                g2, barX, barY, barW, barH, 7,
                DarkStageTheme.CARD_BG, DarkStageTheme.CARD_BORDER, true
        );

        int innerW = barW - 12;
        int leftW = (int) (innerW * displayedTugRatio);
        int rightW = innerW - leftW;

        g2.setColor(DarkStageTheme.BLUE_BTN);
        g2.fillRect(barX + 6, barY + 6, leftW, barH - 12);

        g2.setColor(DarkStageTheme.RED_BTN);
        g2.fillRect(barX + 6 + leftW, barY + 6, rightW, barH - 12);

        int pinX = barX + 6 + leftW;
        g2.setColor(DarkStageTheme.TEXT_MAIN);
        g2.fillRect(pinX - 2, barY + 3, 4, barH - 6);

        int lead = player.getScore() - opponentScore;
        String leadLabel;
        if (lead > 0) {
            leadLabel = "LEAD +" + String.format("%,d", lead);
        } else if (lead < 0) {
            leadLabel = "BEHIND " + String.format("%,d", lead);
        } else {
            leadLabel = "EVEN MATCH";
        }
        g2.setFont(DarkStageTheme.FONT_MONO_SM);
        g2.setColor(DarkStageTheme.TEXT_MAIN);
        DarkStageTheme.drawCenteredString(g2, leadLabel, barX, barY + 19, barW);
    }

    private void drawPlayerHeader(
            Graphics2D g2,
            int x,
            int y,
            int w,
            String nameLabel,
            String statusText,
            int score,
            int combo,
            int multiplier,
            boolean isLocal) {

        int h = 58;
        Color fill = isLocal ? DarkStageTheme.BLUE_FILL : DarkStageTheme.RED_FILL;
        Color border = isLocal ? DarkStageTheme.BLUE_BORDER : DarkStageTheme.RED_BORDER;
        Color accentText = isLocal ? DarkStageTheme.BLUE_TEXT : DarkStageTheme.RED_TEXT;

        DarkStageTheme.drawPlaque(g2, x, y, w, h, 8, fill, border, true);

        if (isLocal) {
            g2.setFont(DarkStageTheme.FONT_BODY_BOLD);
            g2.setColor(accentText);
            g2.drawString(nameLabel, x + 16, y + 22);

            g2.setFont(DarkStageTheme.FONT_MONO_SM);
            g2.setColor(networkReady ? DarkStageTheme.GREEN_TEXT : DarkStageTheme.AMBER_TEXT);
            g2.drawString(statusText, x + 16, y + 44);

            g2.setFont(DarkStageTheme.FONT_MONO_LG);
            g2.setColor(DarkStageTheme.TEXT_MAIN);
            String scStr = String.format("%,d", score);
            FontMetrics fmS = g2.getFontMetrics();
            g2.drawString(scStr, x + w - 16 - fmS.stringWidth(scStr), y + 26);

            g2.setFont(DarkStageTheme.FONT_MONO_SM);
            g2.setColor(accentText);
            String cbStr = combo + " COMBO  [" + multiplier + "X]";
            FontMetrics fmC = g2.getFontMetrics();
            g2.drawString(cbStr, x + w - 16 - fmC.stringWidth(cbStr), y + 46);
        } else {

            g2.setFont(DarkStageTheme.FONT_MONO_LG);
            g2.setColor(DarkStageTheme.TEXT_MAIN);
            g2.drawString(String.format("%,d", score), x + 16, y + 26);

            g2.setFont(DarkStageTheme.FONT_MONO_SM);
            g2.setColor(accentText);
            g2.drawString("[" + multiplier + "X]  " + combo + " COMBO", x + 16, y + 46);

            g2.setFont(DarkStageTheme.FONT_BODY_BOLD);
            g2.setColor(accentText);
            FontMetrics fmN = g2.getFontMetrics();
            g2.drawString(nameLabel, x + w - 16 - fmN.stringWidth(nameLabel), y + 22);

            g2.setFont(DarkStageTheme.FONT_MONO_SM);
            g2.setColor(opponentConnected ? DarkStageTheme.GREEN_TEXT : DarkStageTheme.AMBER_TEXT);
            FontMetrics fmSt = g2.getFontMetrics();
            g2.drawString(statusText, x + w - 16 - fmSt.stringWidth(statusText), y + 44);
        }
    }

    private void drawBattleCountdown(Graphics2D g2, int w, int h) {
        String label;
        if (!networkReady) {
            label = "SYNCING...";
        } else {
            double elapsed = (System.currentTimeMillis() - countdownStartMs) / 1000.0;
            int number = 3 - (int) elapsed;
            label = number > 0 ? String.valueOf(number) : "BATTLE!";
        }

        int boxW = 220;
        int boxH = 86;
        int bx = (w - boxW) / 2;
        int by = h / 2 - 50;

        DarkStageTheme.drawPlaque(
                g2, bx, by, boxW, boxH, 10,
                new Color(16, 19, 26, 235), DarkStageTheme.BLUE_BORDER, true
        );

        g2.setFont(new Font("Monospaced", Font.BOLD, networkReady ? 44 : 24));
        g2.setColor(DarkStageTheme.TEXT_MAIN);
        DarkStageTheme.drawCenteredString(g2, label, bx, by + (networkReady ? 58 : 52), boxW);
    }
}
