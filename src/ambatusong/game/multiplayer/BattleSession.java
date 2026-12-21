package ambatusong.game.multiplayer;

import ambatusong.game.GameEngine;
import ambatusong.network.GameEvent;
import ambatusong.network.Protocol;
import ambatusong.network.UdpClient;
import ambatusong.service.RoomService;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * Logika battle 1 lawan 1: dua GameEngine (pemain dan lawan) yang
 * disinkronkan lewat UDP. Tidak menggambar apa pun.
 *
 * Semua method publik dipanggil dari UI thread; event jaringan
 * dipindahkan ke UI thread lewat {@code uiExecutor}.
 */
public class BattleSession {

    public static final int MAX_LANES = 5;
    public static final long COUNTDOWN_MS = 3000;

    /** Lama efek kilat lane setelah ditekan (nanodetik). */
    private static final long HIT_FLASH_DURATION_NS = 150_000_000L;

    private final RoomService roomService;
    private final Executor uiExecutor;

    private GameEngine player;
    private GameEngine opponent;
    private UdpClient udpClient;

    private boolean networkReady = false;
    private boolean gameStarted = false;
    private long countdownStart = 0;
    /** Naik setiap stop(), agar koneksi UDP dari battle lama diabaikan. */
    private int generation = 0;

    private volatile int opponentScore = 0;
    private volatile int opponentCombo = 0;
    private volatile String opponentName = "Menunggu pemain...";
    private volatile boolean opponentConnected = false;

    private int lastSentScore = -1;
    private int lastSentCombo = -1;

    private final boolean[] playerHeld = new boolean[MAX_LANES];
    private final boolean[] opponentHeld = new boolean[MAX_LANES];
    private final long[] playerFlashUntil = new long[MAX_LANES];
    private final long[] opponentFlashUntil = new long[MAX_LANES];

    public BattleSession(RoomService roomService, Executor uiExecutor) {
        this.roomService = roomService;
        this.uiExecutor = uiExecutor;
    }

    // ==========================================
    // LIFECYCLE
    // ==========================================

    /** Memuat beatmap untuk kedua pemain lalu mulai menghubungkan UDP. */
    public void start(String beatmapPath, Consumer<String> onConnectionFailed)
            throws Exception {

        stop();

        player = new GameEngine();
        player.loadBeatmap(beatmapPath);

        opponent = new GameEngine();
        opponent.loadBeatmap(beatmapPath);
        opponent.setSoundEnabled(false);
        // Mengikuti jam lagu pemain lokal; tidak memutar audio dua kali.
        opponent.setSharedClock(player);

        opponentScore = 0;
        opponentCombo = 0;
        opponentName = "Menghubungkan...";
        opponentConnected = false;

        lastSentScore = -1;
        lastSentCombo = -1;

        Arrays.fill(playerHeld, false);
        Arrays.fill(opponentHeld, false);
        Arrays.fill(playerFlashUntil, 0);
        Arrays.fill(opponentFlashUntil, 0);

        countdownStart = 0;

        connectUdp(onConnectionFailed);
    }

    private void connectUdp(Consumer<String> onConnectionFailed) {
        final int myGeneration = generation;

        Thread connectionThread = new Thread(() -> {
            try {
                UdpClient udp = roomService.openUdpChannel(this::onUdpMessage);

                uiExecutor.execute(() -> {
                    if (player == null || generation != myGeneration) {
                        // Battle sudah dihentikan sebelum UDP siap.
                        udp.disconnect();
                        return;
                    }

                    udpClient = udp;
                    networkReady = true;
                    countdownStart = System.currentTimeMillis();
                    System.out.println("[MULTIPLAYER] UDP siap.");
                });

            } catch (Exception e) {
                System.err.println("[MULTIPLAYER] Koneksi UDP gagal: " + e.getMessage());
                uiExecutor.execute(() -> {
                    if (generation == myGeneration) {
                        onConnectionFailed.accept(e.getMessage());
                    }
                });
            }
        }, "UDP-Connection");

        connectionThread.setDaemon(true);
        connectionThread.start();
    }

    /** Satu langkah permainan; dipanggil tiap frame. */
    public void tick() {
        if (!networkReady || player == null) {
            return;
        }

        if (!gameStarted && getCountdownElapsedMs() >= COUNTDOWN_MS) {
            player.start();
            opponent.start();
            gameStarted = true;
            System.out.println("[MULTIPLAYER] Game dimulai.");
        }

        if (gameStarted) {
            player.update();
            opponent.update();
            sendPlayerState();
        }
    }

    public void stop() {
        generation++;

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
    }

    public boolean isFinished() {
        return gameStarted && player != null && player.isFinished();
    }

    public BattleResult getResult() {
        int myScore = player != null ? player.getScore() : 0;
        return new BattleResult(myScore, opponentName, opponentScore);
    }

    // ==========================================
    // INPUT LOKAL
    // ==========================================

    public void pressLane(int lane) {
        if (!canAcceptInput(lane) || playerHeld[lane]) {
            return;
        }

        playerHeld[lane] = true;
        playerFlashUntil[lane] = System.nanoTime() + HIT_FLASH_DURATION_NS;
        player.handlePress(lane, true);
        sendInput(Protocol.INPUT_PRESS, lane);
    }

    public void releaseLane(int lane) {
        if (!canAcceptInput(lane) || !playerHeld[lane]) {
            return;
        }

        playerHeld[lane] = false;
        player.handleRelease(lane);
        sendInput(Protocol.INPUT_RELEASE, lane);
    }

    private boolean canAcceptInput(int lane) {
        return gameStarted && player != null
                && lane >= 0 && lane < MAX_LANES;
    }

    // ==========================================
    // JARINGAN
    // ==========================================

    private void sendInput(String action, int lane) {
        sendEvent(Protocol.message(Protocol.EVENT_INPUT, action, lane),
                "input");
    }

    private void sendPlayerState() {
        int score = player.getScore();
        int combo = player.getCombo();

        if (score == lastSentScore && combo == lastSentCombo) {
            return;
        }

        lastSentScore = score;
        lastSentCombo = combo;

        sendEvent(Protocol.message(Protocol.EVENT_STATE, score, combo),
                "status");
    }

    private void sendEvent(String payload, String label) {
        if (udpClient == null || !udpClient.isRunning()) {
            return;
        }

        try {
            udpClient.sendGameEvent(payload);
        } catch (IOException e) {
            System.err.println("[UDP] Gagal mengirim " + label + ": " + e.getMessage());
        }
    }

    /** Dipanggil dari thread UDP. */
    private void onUdpMessage(String message) {
        GameEvent event = GameEvent.parse(message);

        if (event == null) {
            return;
        }

        if (event.isType(Protocol.EVENT_STATE)) {
            applyOpponentState(event, message);
        } else if (event.isType(Protocol.EVENT_INPUT)) {
            applyOpponentInput(event, message);
        }
    }

    private void applyOpponentState(GameEvent event, String raw) {
        String[] state = event.payloadParts();

        if (state.length < 2) {
            return;
        }

        try {
            int score = Integer.parseInt(state[0]);
            int combo = Integer.parseInt(state[1]);

            opponentName = event.username();
            opponentScore = score;
            opponentCombo = combo;
            opponentConnected = true;

        } catch (NumberFormatException e) {
            System.err.println("[UDP] Data STATE tidak valid: " + raw);
        }
    }

    private void applyOpponentInput(GameEvent event, String raw) {
        String[] input = event.payloadParts();

        if (input.length < 2) {
            return;
        }

        String action = input[0];
        int lane;

        try {
            lane = Integer.parseInt(input[1]);
        } catch (NumberFormatException e) {
            System.err.println("[UDP] Data INPUT tidak valid: " + raw);
            return;
        }

        uiExecutor.execute(() -> {
            if (!gameStarted || opponent == null) {
                return;
            }

            if (lane < 0 || lane >= opponent.getLanes() || lane >= MAX_LANES) {
                return;
            }

            if (action.equals(Protocol.INPUT_PRESS)) {
                opponentHeld[lane] = true;
                opponentFlashUntil[lane] = System.nanoTime() + HIT_FLASH_DURATION_NS;
                opponent.handlePress(lane, true);

            } else if (action.equals(Protocol.INPUT_RELEASE)) {
                opponentHeld[lane] = false;
                opponent.handleRelease(lane);
            }
        });
    }

    // ==========================================
    // STATE UNTUK TAMPILAN
    // ==========================================

    public GameEngine getPlayer() {
        return player;
    }

    public GameEngine getOpponent() {
        return opponent;
    }

    public boolean isNetworkReady() {
        return networkReady;
    }

    public boolean isGameStarted() {
        return gameStarted;
    }

    public long getCountdownElapsedMs() {
        return System.currentTimeMillis() - countdownStart;
    }

    public String getOpponentName() {
        return opponentName;
    }

    public int getOpponentScore() {
        return opponentScore;
    }

    public int getOpponentCombo() {
        return opponentCombo;
    }

    public boolean isOpponentConnected() {
        return opponentConnected;
    }

    public boolean isPlayerHolding(int lane) {
        return lane >= 0 && lane < MAX_LANES && playerHeld[lane];
    }

    public boolean isOpponentHolding(int lane) {
        return lane >= 0 && lane < MAX_LANES && opponentHeld[lane];
    }

    public boolean isPlayerLaneFlashing(int lane, long nowNanos) {
        return lane >= 0 && lane < MAX_LANES && nowNanos < playerFlashUntil[lane];
    }

    public boolean isOpponentLaneFlashing(int lane, long nowNanos) {
        return lane >= 0 && lane < MAX_LANES && nowNanos < opponentFlashUntil[lane];
    }
}
