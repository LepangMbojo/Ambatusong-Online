package ambatusong.game.multiplayer;

import ambatusong.audio.Sfx;
import ambatusong.audio.SoundEffects;
import ambatusong.game.GameEngine;
import ambatusong.game.PlayStats;
import ambatusong.network.GameEvent;
import ambatusong.network.Protocol;
import ambatusong.network.UdpClient;
import ambatusong.service.RoomService;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.Executor;

public class BattleSession {

    public static final int MAX_LANES = 5;
    public static final long COUNTDOWN_MS = 3000;

    private static final long STATE_INTERVAL_MS = 250;
    private static final long OPPONENT_WAIT_TIMEOUT_MS = 15_000;
    private static final long LAG_THRESHOLD_MS = 1_500;
    private static final long LOST_THRESHOLD_MS = 5_000;
    private static final long RESULT_GRACE_MS = 3_000;

    private final RoomService roomService;
    private final Executor uiExecutor;

    private GameEngine player;
    private GameEngine opponent;
    private UdpClient udp;
    private int generation = 0;

    private BattlePhase phase = BattlePhase.CONNECTING;
    private long phaseStartedAt;
    private String failureReason = "";

    private String playerName = "";
    private String opponentName = "";
    private int opponentScore;
    private int opponentCombo;
    private String opponentState = "";
    private long opponentLastSeen;

    private String lastStateSent = "";
    private long lastStateSentAt;

    private final LaneActivity playerLanes = new LaneActivity(MAX_LANES);
    private final LaneActivity opponentLanes = new LaneActivity(MAX_LANES);

    public BattleSession(RoomService roomService, Executor uiExecutor) {
        this.roomService = roomService;
        this.uiExecutor = uiExecutor;
    }

    // siapin 2 engine (kita & lawan) terus mulai connect UDP
    public void start(String beatmapPath, String playerName, String opponentName)
            throws Exception {

        stop();

        player = new GameEngine();
        player.loadBeatmap(beatmapPath);

        opponent = new GameEngine();
        opponent.loadBeatmap(beatmapPath);
        opponent.setSoundEnabled(false);
        opponent.setSharedClock(player);

        this.playerName = playerName;
        this.opponentName = opponentName;
        opponentScore = 0;
        opponentCombo = 0;
        opponentState = "";
        opponentLastSeen = 0;

        lastStateSent = "";
        lastStateSentAt = 0;
        failureReason = "";

        playerLanes.clear();
        opponentLanes.clear();

        enter(BattlePhase.CONNECTING);
        connect();
    }

    // buka UDP di thread lain biar UI ga nge-freeze
    private void connect() {
        final int myGeneration = generation;

        Thread thread = new Thread(() -> {
            try {
                UdpClient client = roomService.openUdpChannel(message ->
                        uiExecutor.execute(() -> {
                            if (generation == myGeneration) {
                                onMessage(message);
                            }
                        }));

                uiExecutor.execute(() -> onConnected(client, myGeneration));

            } catch (IOException e) {
                uiExecutor.execute(() -> {
                    if (generation == myGeneration) {
                        fail("Gagal menghubungkan UDP: " + e.getMessage());
                    }
                });
            }
        }, "Battle-UDP-Connect");

        thread.setDaemon(true);
        thread.start();
    }

    // UDP siap, tinggal nunggu lawan
    private void onConnected(UdpClient client, int myGeneration) {
        if (generation != myGeneration || player == null) {
            client.disconnect();
            return;
        }

        udp = client;
        enter(BattlePhase.WAITING_OPPONENT);
        sendState(true);

        // paket lawan bisa nyampe duluan sebelum callback ini jalan
        if (opponentLastSeen > 0) {
            startCountdown();
        }
    }

    // dipanggil tiap frame, isinya tergantung fase battle sekarang
    public void tick() {
        long now = now();

        switch (phase) {
            case WAITING_OPPONENT -> {
                sendState(false);
                if (now - phaseStartedAt >= OPPONENT_WAIT_TIMEOUT_MS) {
                    fail("Lawan tidak merespons. Coba mulai lagi dari lobby.");
                }
            }
            case COUNTDOWN -> {
                sendState(false);
                if (now - phaseStartedAt >= COUNTDOWN_MS) {
                    player.start();
                    opponent.start();
                    enter(BattlePhase.PLAYING);
                }
            }
            case PLAYING -> {
                player.update();
                opponent.update();
                if (player.isFinished()) {
                    playerLanes.clear();
                    enter(BattlePhase.WAITING_RESULT);
                }
                sendState(false);
            }
            case WAITING_RESULT -> {
                sendState(false);
                if (isOpponentDone() || now - phaseStartedAt >= RESULT_GRACE_MS) {
                    enter(BattlePhase.FINISHED);
                }
            }
            case FINISHED -> sendState(false);
            default -> {
            }
        }
    }

    // keluar pas lagi main
    public void forfeit() {
        if (udp != null && !phase.isOver()) {
            // dikirim 2x, jaga-jaga paketnya hilang
            String payload = statePayload(Protocol.PEER_LEFT);
            send(payload);
            send(payload);
        }
        stop();
    }

    // matiin semuanya: engine, lagu, UDP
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

        disconnect();
        phase = BattlePhase.CONNECTING;
    }

    // battle gagal
    private void fail(String reason) {
        System.err.println("[BATTLE] " + reason);
        failureReason = reason;

        if (player != null) {
            player.stop();
        }
        if (opponent != null) {
            opponent.stop();
        }

        disconnect();
        enter(BattlePhase.FAILED);
    }

    private void disconnect() {
        if (udp != null) {
            udp.disconnect();
            udp = null;
        }
    }

    // ganti fase
    private void enter(BattlePhase next) {
        phase = next;
        phaseStartedAt = now();
        System.out.println("[BATTLE] " + next);
    }

    public void pressLane(int lane) {
        if (!acceptsInput(lane) || playerLanes.isHeld(lane)) {
            return;
        }

        double at = player.getAudioTime();
        playerLanes.press(lane);
        player.handlePress(lane, true, at);
        sendInput(Protocol.INPUT_PRESS, lane, at);
    }

    public void releaseLane(int lane) {
        if (!acceptsInput(lane) || !playerLanes.isHeld(lane)) {
            return;
        }

        double at = player.getAudioTime();
        playerLanes.release(lane);
        player.handleRelease(lane, at);
        sendInput(Protocol.INPUT_RELEASE, lane, at);
    }

    public void releaseAll() {
        for (int lane = 0; lane < MAX_LANES; lane++) {
            releaseLane(lane);
        }
    }

    private boolean acceptsInput(int lane) {
        return phase == BattlePhase.PLAYING
                && lane >= 0
                && lane < Math.min(player.getLanes(), MAX_LANES);
    }

    private void sendInput(String action, int lane, double at) {
        send(Protocol.message(Protocol.EVENT_INPUT, action, lane, formatTime(at)));
    }

    // STATE dikirim tiap berubah + tiap 250ms
    private void sendState(boolean force) {
        String payload = statePayload(localPeerState());
        long now = now();

        if (!force && payload.equals(lastStateSent)
                && now - lastStateSentAt < STATE_INTERVAL_MS) {
            return;
        }

        lastStateSent = payload;
        lastStateSentAt = now;
        send(payload);
    }

    private String statePayload(String peerState) {
        int score = player != null ? player.getScore() : 0;
        int combo = player != null ? player.getCombo() : 0;
        return Protocol.message(Protocol.EVENT_STATE, score, combo, peerState);
    }

    private String localPeerState() {
        return switch (phase) {
            case PLAYING -> Protocol.PEER_PLAYING;
            case WAITING_RESULT, FINISHED -> Protocol.PEER_FINISHED;
            default -> Protocol.PEER_READY;
        };
    }

    private void send(String payload) {
        if (udp == null || !udp.isRunning()) {
            return;
        }

        try {
            udp.sendGameEvent(payload);
        } catch (IOException e) {
            System.err.println("[BATTLE] Gagal mengirim paket: " + e.getMessage());
        }
    }

    // paket UDP masuk
    private void onMessage(String raw) {
        GameEvent event = GameEvent.parse(raw);

        if (event == null || event.username().equals(playerName)) {
            return;
        }

        if (event.isType(Protocol.EVENT_STATE)) {
            onOpponentState(event);
        } else if (event.isType(Protocol.EVENT_INPUT)) {
            onOpponentInput(event);
        }
    }

    // update skor, combo, sama status lawan
    private void onOpponentState(GameEvent event) {
        String[] parts = event.payloadParts();

        if (parts.length < 2) {
            return;
        }

        try {
            opponentScore = Integer.parseInt(parts[0]);
            opponentCombo = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            System.err.println("[BATTLE] STATE tidak valid: " + event.payload());
            return;
        }

        opponentState = parts.length >= 3 ? parts[2] : Protocol.PEER_PLAYING;
        markOpponentSeen(event);
    }

    private void onOpponentInput(GameEvent event) {
        String[] parts = event.payloadParts();

        if (parts.length < 2) {
            return;
        }

        int lane;
        try {
            lane = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            System.err.println("[BATTLE] INPUT tidak valid: " + event.payload());
            return;
        }

        markOpponentSeen(event);

        if (phase != BattlePhase.PLAYING
                || lane < 0 || lane >= Math.min(opponent.getLanes(), MAX_LANES)) {
            return;
        }

        double at = parts.length >= 3 ? parseTime(parts[2]) : opponent.getAudioTime();

        if (parts[0].equals(Protocol.INPUT_PRESS)) {
            opponentLanes.press(lane);
            opponent.handlePress(lane, true, at);
        } else if (parts[0].equals(Protocol.INPUT_RELEASE)) {
            opponentLanes.release(lane);
            opponent.handleRelease(lane, at);
        }
    }

    private void markOpponentSeen(GameEvent event) {
        if (!event.username().isBlank()) {
            opponentName = event.username();
        }
        opponentLastSeen = now();

        boolean beforeStart = phase == BattlePhase.WAITING_OPPONENT
                || phase == BattlePhase.COUNTDOWN;

        if (beforeStart && Protocol.PEER_LEFT.equals(opponentState)) {
            fail(opponentName + " keluar sebelum pertandingan dimulai.");
            return;
        }

        // langsung bales biar countdown lawan mulainya barengan
        if (phase == BattlePhase.WAITING_OPPONENT) {
            startCountdown();
            sendState(true);
        }
    }

    // mulai intro AMBA TU SONG + suaranya
    private void startCountdown() {
        enter(BattlePhase.COUNTDOWN);
        SoundEffects.play(Sfx.INTRO);
    }

    private boolean isOpponentDone() {
        OpponentStatus status = getOpponentStatus();
        return status == OpponentStatus.FINISHED
                || status == OpponentStatus.LEFT
                || status == OpponentStatus.LOST;
    }

    private static String formatTime(double seconds) {
        return String.format(Locale.ROOT, "%.3f", seconds);
    }

    private double parseTime(String value) {
        try {
            double at = Double.parseDouble(value);
            if (Double.isFinite(at)) {
                return at;
            }
        } catch (NumberFormatException ignored) {
        }
        return opponent.getAudioTime();
    }

    private static long now() {
        return System.nanoTime() / 1_000_000L;
    }

    public BattlePhase getPhase() {
        return phase;
    }

    public long getPhaseElapsedMs() {
        return now() - phaseStartedAt;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public GameEngine getPlayer() {
        return player;
    }

    public GameEngine getOpponent() {
        return opponent;
    }

    public LaneActivity getPlayerLanes() {
        return playerLanes;
    }

    public LaneActivity getOpponentLanes() {
        return opponentLanes;
    }

    public String getPlayerName() {
        return playerName;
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

    // status lawan
    public OpponentStatus getOpponentStatus() {
        if (opponentLastSeen == 0) {
            return OpponentStatus.UNKNOWN;
        }
        if (Protocol.PEER_LEFT.equals(opponentState)) {
            return OpponentStatus.LEFT;
        }
        if (Protocol.PEER_FINISHED.equals(opponentState)) {
            return OpponentStatus.FINISHED;
        }

        long silence = now() - opponentLastSeen;

        if (silence >= LOST_THRESHOLD_MS) {
            return OpponentStatus.LOST;
        }
        if (silence >= LAG_THRESHOLD_MS) {
            return OpponentStatus.LAGGING;
        }
        return OpponentStatus.ONLINE;
    }

    public BattleResult getResult() {
        boolean left = Protocol.PEER_LEFT.equals(opponentState);
        boolean confirmed = left || Protocol.PEER_FINISHED.equals(opponentState);

        return new BattleResult(
                playerName,
                player != null ? player.getScore() : 0,
                player != null ? player.getStats() : new PlayStats(0, 0, 0, 0),
                opponentName,
                opponentScore,
                confirmed,
                left
        );
    }
}
