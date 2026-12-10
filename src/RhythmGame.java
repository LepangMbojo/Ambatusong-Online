import com.google.gson.Gson;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.sound.sampled.*;
import javax.swing.*;

public class RhythmGame extends JPanel implements Runnable {

    private GameEngine engine;
    private InputController input;
    private Image backgroundImage;
    private volatile Thread gameThread;

    private final HighwayRenderer highway = new HighwayRenderer();

    private long introStartTimeMs = 0L;
    private volatile boolean engineStarted = false;

    public RhythmGame() {
        setPreferredSize(new Dimension(1280, 720));
        setBackground(DarkStageTheme.BG_BOT);
        setFocusable(true);
        engine = new GameEngine();
    }

    public void start(String beatmapPath) {
        stopGame();

        engine = new GameEngine();
        highway.reset();

        try {
            engine.loadBeatmap(beatmapPath, true);
            backgroundImage = DarkStageTheme.getGarageBandArt();

            engine.setJudgementCallback((lane, judgement) -> {
                if (judgement == Judgement.MISS) {
                    highway.triggerCallout("MISS", DarkStageTheme.RED_TEXT);
                } else {
                    Color rim = DarkStageTheme.FRET_RIM[Math.max(0, lane) % DarkStageTheme.FRET_RIM.length];
                    highway.triggerHitEffect(lane, engine.getLanes(), judgement.name(), rim);
                }
            });

            for (KeyListener k : getKeyListeners()) {
                removeKeyListener(k);
            }

            input = new InputController(engine, engine.getLanes());
            addKeyListener(input);

            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                        stopGame();
                        Main.showCard("SONG_SELECT");
                    }
                }
            });

            engineStarted = false;
            introStartTimeMs = System.currentTimeMillis();

            gameThread = new Thread(this, "RhythmGame-Loop");
            gameThread.setDaemon(true);
            gameThread.start();

            requestFocusInWindow();

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(
                    this,
                    "Gagal memuat lagu:\n" + e.getMessage(),
                    "Beatmap Error",
                    JOptionPane.ERROR_MESSAGE
            );
            Main.showCard("SONG_SELECT");
        }
    }

    public void stopGame() {
        Thread moribund = gameThread;
        gameThread = null;
        if (moribund != null) {
            moribund.interrupt();
        }
        if (engine != null) {
            engine.stop();
        }
        engineStarted = false;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        DarkStageTheme.enableQuality(g2);

        int w = getWidth();
        int h = getHeight();

        DarkStageTheme.paintStageBackground(g2, w, h, backgroundImage, 0.26f);

        if (engine == null) {
            g2.dispose();
            return;
        }

        double introElapsed = (System.currentTimeMillis() - introStartTimeMs) / 1000.0;
        double renderTime = engineStarted
                ? engine.getAudioTime()
                : (introElapsed - 3.0);

        int lanes = engine.getLanes();
        int topY = Math.max(72, (int) (h * 0.13));
        int botY = h - Math.max(64, (int) (h * 0.11));
        int botW = Math.min((int) (w * 0.44), lanes == 5 ? 460 : 400);

        boolean[] held = new boolean[lanes];
        if (input != null) {
            for (int i = 0; i < lanes; i++) {
                held[i] = input.isLanePressed(i);
            }
        }

        String[] keyLabels = Session.getKeyLabels(lanes);

        highway.render(
                g2,
                w / 2,
                botW,
                topY,
                botY,
                lanes,
                DarkStageTheme.BLUE_BORDER,
                held,
                keyLabels,
                engine.getNotes(),
                renderTime,
                engine.getApproachTime()
        );

        drawSoloHUD(g2, w, h, renderTime);

        if (!engineStarted && introElapsed < 3.0) {
            drawCountdownOverlay(g2, w, h, introElapsed);
        }

        g2.dispose();
    }

    private void drawSoloHUD(Graphics2D g2, int w, int h, double renderTime) {
        ScoreManager sm = engine.getScoreManager();

        double duration = Math.max(1.0, engine.getDurationSeconds());
        double clampedTime = Math.max(0.0, Math.min(duration, renderTime));
        int progW = (int) ((clampedTime / duration) * w);

        g2.setColor(new Color(0x1A, 0x1E, 0x28));
        g2.fillRect(0, 0, w, 6);
        g2.setColor(DarkStageTheme.BLUE_BORDER);
        g2.fillRect(0, 0, progW, 6);

        String title = engine.getSongTitle();
        String timeInfo = formatTime(clampedTime) + " / " + formatTime(duration);
        g2.setFont(DarkStageTheme.FONT_BODY_BOLD);
        g2.setColor(DarkStageTheme.TEXT_MAIN);
        DarkStageTheme.drawCenteredString(g2, title, 0, 32, w);

        g2.setFont(DarkStageTheme.FONT_MONO_SM);
        g2.setColor(DarkStageTheme.TEXT_MUTED);
        DarkStageTheme.drawCenteredString(g2, timeInfo + "   •   [ESC] SETLIST", 0, 50, w);

        int cardW = 220;
        int cardH = 112;
        DarkStageTheme.drawPlaque(
                g2, 24, 24, cardW, cardH, 9,
                DarkStageTheme.BLUE_FILL, DarkStageTheme.BLUE_BORDER, true
        );

        g2.setFont(DarkStageTheme.FONT_MONO_SM);
        g2.setColor(DarkStageTheme.BLUE_TEXT);
        g2.drawString("STAGE SCORE", 40, 46);

        g2.setFont(DarkStageTheme.FONT_SCORE_XL);
        g2.setColor(DarkStageTheme.TEXT_MAIN);
        g2.drawString(String.format("%,d", sm.getScore()), 40, 80);

        g2.setFont(DarkStageTheme.FONT_MONO_SM);
        g2.setColor(DarkStageTheme.TEXT_SUB);
        g2.drawString(
                String.format("ACC %.1f%%  •  RANK %s", sm.getAccuracy(), sm.computeGrade()),
                40, 106
        );

        DarkStageTheme.drawPlaque(
                g2, 24, 148, cardW, 38, 6,
                DarkStageTheme.CARD_BG, DarkStageTheme.CARD_BORDER, false
        );
        g2.setFont(DarkStageTheme.FONT_MONO_SM);
        g2.setColor(DarkStageTheme.BLUE_TEXT);
        g2.drawString("P:" + sm.getPerfectCount(), 38, 172);
        g2.setColor(DarkStageTheme.GREEN_TEXT);
        g2.drawString("G:" + sm.getGoodCount(), 104, 172);
        g2.setColor(DarkStageTheme.RED_TEXT);
        g2.drawString("M:" + sm.getMissCount(), 170, 172);

        int rx = w - cardW - 24;
        int mult = sm.getMultiplier();
        Color rightFill = mult >= 4 ? DarkStageTheme.BLUE_FILL : DarkStageTheme.CARD_BG;
        Color rightBorder = mult >= 2 ? DarkStageTheme.BLUE_BORDER : DarkStageTheme.CARD_BORDER;

        DarkStageTheme.drawPlaque(
                g2, rx, 24, cardW, cardH, 9,
                rightFill, rightBorder, true
        );

        g2.setFont(new Font("SansSerif", Font.BOLD, 28));
        g2.setColor(DarkStageTheme.BLUE_TEXT);
        String multStr = mult + "X STREAK";
        FontMetrics fmM = g2.getFontMetrics();
        g2.drawString(multStr, rx + cardW - 18 - fmM.stringWidth(multStr), 56);

        g2.setFont(DarkStageTheme.FONT_MONO_LG);
        g2.setColor(DarkStageTheme.TEXT_MAIN);
        String comboStr = sm.getCombo() + " COMBO";
        FontMetrics fmC = g2.getFontMetrics();
        g2.drawString(comboStr, rx + cardW - 18 - fmC.stringWidth(comboStr), 88);

        int barX = rx + 18;
        int barW = cardW - 36;
        int barY = 104;
        g2.setColor(new Color(0x0E, 0x10, 0x15));
        g2.fillRect(barX, barY, barW, 8);
        double subProg = mult >= 4 ? 1.0 : (sm.getCombo() % 10) / 10.0;
        g2.setColor(DarkStageTheme.BLUE_BORDER);
        g2.fillRect(barX, barY, (int) (barW * subProg), 8);
    }

    private void drawCountdownOverlay(Graphics2D g2, int w, int h, double elapsed) {
        int num = 3 - (int) elapsed;
        String label = num > 0 ? String.valueOf(num) : "ROCK!";

        int boxW = 170;
        int boxH = 88;
        int bx = (w - boxW) / 2;
        int by = h / 2 - 70;

        DarkStageTheme.drawPlaque(
                g2, bx, by, boxW, boxH, 10,
                new Color(18, 22, 30, 230), DarkStageTheme.BLUE_BORDER, true
        );

        g2.setFont(new Font("Monospaced", Font.BOLD, 48));
        g2.setColor(DarkStageTheme.TEXT_MAIN);
        DarkStageTheme.drawCenteredString(g2, label, bx, by + 60, boxW);
    }

    private static String formatTime(double sec) {
        int total = Math.max(0, (int) sec);
        return String.format("%d:%02d", total / 60, total % 60);
    }

    @Override
    public void run() {
        boolean soundIntroPlayed = false;

        while (Thread.currentThread() == gameThread) {
            double elapsed = (System.currentTimeMillis() - introStartTimeMs) / 1000.0;

            if (!soundIntroPlayed) {
                SFXManager.play("start");
                soundIntroPlayed = true;
            }

            if (elapsed >= 3.0 && !engineStarted) {
                if (engine != null) {
                    engine.start();
                }
                engineStarted = true;
            }

            if (engine != null && engineStarted) {
                engine.update();
                if (engine.isFinished()) {
                    break;
                }
            }

            repaint();

            try {
                Thread.sleep(8);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    static class SFXManager {

        private static final Map<String, List<Clip>> soundPools = new HashMap<>();
        private static final int POOL_SIZE = 4;
        private static volatile boolean initialized = false;

        public static synchronized void loadSounds() {
            if (initialized) {
                return;
            }
            initialized = true;
            load("normal", "sfx/soft-hitnormal.wav");
            load("clap", "sfx/soft-hitclap.wav");
            load("finish", "sfx/soft-hitfinish.wav");
            load("failed", "sfx/combobreak.wav");
            load("start", "sfx/ambatukams.wav");
        }

        private static void load(String name, String path) {
            File f = new File(path);
            if (!f.exists()) {
                return;
            }
            try (AudioInputStream ais = AudioSystem.getAudioInputStream(f)) {
                AudioFormat format = ais.getFormat();
                DataLine.Info info = new DataLine.Info(Clip.class, format);
                byte[] audioBytes = ais.readAllBytes();

                List<Clip> pool = new ArrayList<>();
                for (int i = 0; i < POOL_SIZE; i++) {
                    Clip clip = (Clip) AudioSystem.getLine(info);
                    clip.open(format, audioBytes, 0, audioBytes.length);
                    pool.add(clip);
                }
                soundPools.put(name, pool);
            } catch (Exception e) {
                System.err.println("Error loading SFX " + name + ": " + e.getMessage());
            }
        }

        public static void play(String name) {
            List<Clip> pool = soundPools.get(name);
            if (pool != null && !pool.isEmpty()) {
                for (Clip c : pool) {
                    if (!c.isRunning()) {
                        c.setFramePosition(0);
                        c.start();
                        return;
                    }
                }
                Clip c = pool.get(0);
                c.stop();
                c.setFramePosition(0);
                c.start();
            }
        }
    }

    public interface JudgementCallback {
        void onJudgement(int lane, Judgement judgement);
    }

    public enum Judgement {
        PERFECT(300, 0.06),
        GOOD(100, 0.135),
        MISS(0, 0.28);

        public final int score;
        public final double window;

        Judgement(int score, double window) {
            this.score = score;
            this.window = window;
        }
    }

    public static class BeatmapData {
        public String title;
        public String audioFile;
        public String background;
        public int lanes = 4;
        public double approachTime = 1.6;
        public List<NoteJSON> notes;
    }

    public static class NoteJSON {
        public double time;
        public int lane;
        public String type;
        public double length;
    }

    public abstract static class Note {
        protected final int lane;
        protected final double time;
        protected volatile boolean isHit = false;
        protected volatile boolean isMissed = false;
        protected boolean soundEnabled = true;

        public Note(int lane, double time) {
            this.lane = lane;
            this.time = time;
        }

        public int getLane() {
            return lane;
        }

        public double getTime() {
            return time;
        }

        public void setSoundEnabled(boolean enabled) {
            this.soundEnabled = enabled;
        }

        public boolean isHit() {
            return isHit;
        }

        public boolean isMissed() {
            return isMissed;
        }

        public void markHitExternally() {
            this.isHit = true;
            this.isMissed = false;
            if (this instanceof HoldNote) {
                ((HoldNote) this).completed = true;
                ((HoldNote) this).isHolding = false;
            }
        }

        public void markMissedExternally() {
            this.isMissed = true;
            if (this instanceof HoldNote) {
                ((HoldNote) this).isHolding = false;
            }
        }

        public abstract void update(double currentTime, ScoreManager scoreManager);

        public abstract void onKeyPressed(double diff, ScoreManager scoreManager);

        public abstract void onKeyReleased(double currentTime, ScoreManager scoreManager);
    }

    public static class TapNote extends Note {
        public TapNote(int lane, double time) {
            super(lane, time);
        }

        @Override
        public void update(double currentTime, ScoreManager sm) {
            if (!isHit && !isMissed && currentTime > time + Judgement.GOOD.window + 0.05) {
                isMissed = true;
                sm.addScore(lane, Judgement.MISS);
                if (soundEnabled) {
                    SFXManager.play("failed");
                }
            }
        }

        @Override
        public void onKeyPressed(double diff, ScoreManager sm) {
            double abs = Math.abs(diff);
            if (abs <= Judgement.PERFECT.window) {
                isHit = true;
                sm.addScore(lane, Judgement.PERFECT);
            } else if (abs <= Judgement.GOOD.window) {
                isHit = true;
                sm.addScore(lane, Judgement.GOOD);
            } else if (abs <= Judgement.MISS.window) {

                isMissed = true;
                sm.addScore(lane, Judgement.MISS);
                if (soundEnabled) {
                    SFXManager.play("failed");
                }
            }
        }

        @Override
        public void onKeyReleased(double t, ScoreManager s) {
        }
    }

    public static class HoldNote extends Note {
        private final double length;
        public volatile boolean isHolding = false;
        public volatile boolean completed = false;
        private boolean headScored = false;
        private double lastTickTime = 0.0;

        public HoldNote(int lane, double time, double length) {
            super(lane, time);
            this.length = Math.max(0.05, length);
        }

        public double getLength() {
            return length;
        }

        @Override
        public void update(double currentTime, ScoreManager sm) {
            if (completed || isMissed) {
                return;
            }

            if (isHolding) {

                if (currentTime - lastTickTime >= 0.10 && currentTime <= time + length) {
                    lastTickTime = currentTime;
                    sm.addHoldTick(25);
                }

                if (currentTime >= time + length - 0.08) {
                    completed = true;
                    isHit = true;
                    isHolding = false;
                    sm.addScore(lane, Judgement.PERFECT);
                    if (soundEnabled) {
                        SFXManager.play("finish");
                    }
                }
            } else if (!isHit && currentTime > time + Judgement.GOOD.window + 0.06) {
                isMissed = true;
                sm.addScore(lane, Judgement.MISS);
                if (soundEnabled) {
                    SFXManager.play("failed");
                }
            }
        }

        @Override
        public void onKeyPressed(double diff, ScoreManager sm) {
            double abs = Math.abs(diff);
            if (abs <= Judgement.MISS.window) {
                isHolding = true;
                lastTickTime = time;
                if (!headScored) {
                    headScored = true;
                    Judgement headJ = abs <= Judgement.PERFECT.window ? Judgement.PERFECT : Judgement.GOOD;
                    sm.addScore(lane, headJ);
                }
            }
        }

        @Override
        public void onKeyReleased(double currentTime, ScoreManager sm) {
            if (isHolding && !completed && !isMissed) {
                if (currentTime >= time + length - 0.20) {
                    completed = true;
                    isHit = true;
                    sm.addScore(lane, Judgement.PERFECT);
                    if (soundEnabled) {
                        SFXManager.play("finish");
                    }
                } else {
                    isMissed = true;
                    sm.addScore(lane, Judgement.MISS);
                    if (soundEnabled) {
                        SFXManager.play("failed");
                    }
                }
                isHolding = false;
            }
        }
    }

    public static class AudioController {
        private Clip clip;

        public void load(String path) throws Exception {
            close();
            File audioFile = new File(path);
            if (!audioFile.exists()) {
                throw new FileNotFoundException("Audio tidak ditemukan: " + path);
            }
            AudioInputStream ais = AudioSystem.getAudioInputStream(audioFile);
            clip = AudioSystem.getClip();
            clip.open(ais);
        }

        public void play() {
            if (clip != null) {
                clip.setFramePosition(0);
                clip.start();
            }
        }

        public void stop() {
            if (clip != null && clip.isRunning()) {
                clip.stop();
            }
        }

        public double getPosition() {
            return (clip == null) ? 0.0 : clip.getMicrosecondPosition() / 1_000_000.0;
        }

        public double getDurationSeconds() {
            return (clip == null) ? 0.0 : clip.getMicrosecondLength() / 1_000_000.0;
        }

        public boolean isLoaded() {
            return clip != null && clip.isOpen();
        }

        public boolean isPlaying() {
            return clip != null && clip.isRunning();
        }

        public void close() {
            if (clip != null) {
                try {
                    if (clip.isRunning()) {
                        clip.stop();
                    }
                    clip.flush();
                    clip.close();
                } catch (Exception ignored) {
                } finally {
                    clip = null;
                }
            }
        }
    }

    public static class ScoreManager {
        private int score = 0;
        private int combo = 0;
        private int maxCombo = 0;
        private int perfectCount = 0;
        private int goodCount = 0;
        private int missCount = 0;
        private JudgementCallback callback;

        public void setCallback(JudgementCallback callback) {
            this.callback = callback;
        }

        public synchronized void addScore(int lane, Judgement j) {
            if (j == Judgement.MISS) {
                combo = 0;
                missCount++;
            } else {
                combo++;
                if (combo > maxCombo) {
                    maxCombo = combo;
                }
                if (j == Judgement.PERFECT) {
                    perfectCount++;
                } else if (j == Judgement.GOOD) {
                    goodCount++;
                }
                int mult = getMultiplier();
                score += j.score * mult;
            }
            if (callback != null) {
                callback.onJudgement(lane, j);
            }
        }

        public synchronized void addHoldTick(int pts) {
            score += pts * getMultiplier();
        }

        public int getMultiplier() {
            return Math.min(4, 1 + (combo / 10));
        }

        public synchronized int getScore() {
            return score;
        }

        public synchronized int getCombo() {
            return combo;
        }

        public synchronized int getMaxCombo() {
            return Math.max(maxCombo, combo);
        }

        public synchronized int getPerfectCount() {
            return perfectCount;
        }

        public synchronized int getGoodCount() {
            return goodCount;
        }

        public synchronized int getMissCount() {
            return missCount;
        }

        public synchronized double getAccuracy() {
            int total = perfectCount + goodCount + missCount;
            if (total == 0) {
                return 100.0;
            }
            double weighted = perfectCount * 1.0 + goodCount * 0.65;
            return (weighted / total) * 100.0;
        }

        public synchronized String computeGrade() {
            int total = perfectCount + goodCount + missCount;
            if (total == 0) {
                return "S";
            }
            double acc = getAccuracy();
            if (acc >= 93.0) {
                return "S";
            }
            if (acc >= 84.0) {
                return "A";
            }
            if (acc >= 72.0) {
                return "B";
            }
            return "C";
        }
    }

    public static class InputController implements KeyListener {
        private final GameEngine engine;
        private final Map<Integer, Integer> keyToLaneMap;
        private final boolean[] keysHeld;

        public InputController(GameEngine engine, int lanes) {
            this.engine = engine;
            this.keysHeld = new boolean[lanes];
            this.keyToLaneMap = new HashMap<>();
            int[] codes = Session.getKeyCodes(lanes);
            for (int i = 0; i < codes.length && i < lanes; i++) {
                keyToLaneMap.put(codes[i], i);
            }
        }

        @Override
        public void keyPressed(KeyEvent e) {
            Integer lane = keyToLaneMap.get(e.getKeyCode());
            if (lane != null) {
                boolean isFirstPress = !keysHeld[lane];
                keysHeld[lane] = true;
                if (isFirstPress) {
                    engine.handlePress(lane, true);
                }
            }
        }

        @Override
        public void keyReleased(KeyEvent e) {
            Integer lane = keyToLaneMap.get(e.getKeyCode());
            if (lane != null) {
                keysHeld[lane] = false;
                engine.handleRelease(lane);
            }
        }

        @Override
        public void keyTyped(KeyEvent e) {
        }

        public boolean isLanePressed(int lane) {
            return lane >= 0 && lane < keysHeld.length && keysHeld[lane];
        }
    }

    public static class GameEngine {
        private final List<Note> notes = new CopyOnWriteArrayList<>();
        private final AudioController audio = new AudioController();
        private final ScoreManager scoreManager = new ScoreManager();

        private volatile boolean running = false;
        private volatile boolean finished = false;

        private long startNano = 0L;
        private double clockDriftOffset = 0.0;

        private int lanes = 4;
        private double approachTime = 1.6;
        private double durationSeconds = 60.0;
        private String songTitle = "";
        private String backgroundPath;
        private String currentJsonPath;

        private GameEngine sharedClock;
        private boolean showSinglePlayerResult = true;
        private boolean soundEnabled = true;
        private boolean passiveVisualMode = false;

        public void setSoundEnabled(boolean enabled) {
            soundEnabled = enabled;
            for (Note note : notes) {
                note.setSoundEnabled(enabled);
            }
        }

        public void setPassiveVisualMode(boolean passive) {
            this.passiveVisualMode = passive;
        }

        public void setJudgementCallback(JudgementCallback cb) {
            scoreManager.setCallback(cb);
        }

        public void setShowSinglePlayerResult(boolean value) {
            this.showSinglePlayerResult = value;
        }

        public boolean isFinished() {
            return finished;
        }

        public void setSharedClock(GameEngine clock) {
            this.sharedClock = clock;
        }

        public void loadBeatmap(String jsonPath) throws Exception {
            loadBeatmap(jsonPath, true);
        }

        public void loadBeatmap(String jsonPath, boolean shouldLoadAudio) throws Exception {
            this.currentJsonPath = jsonPath;

            SFXManager.loadSounds();
            Gson g = new Gson();
            File jf = new File(jsonPath);

            BeatmapData bm;
            try (Reader reader = new InputStreamReader(new FileInputStream(jf), StandardCharsets.UTF_8)) {
                bm = g.fromJson(reader, BeatmapData.class);
            }

            if (bm == null || bm.notes == null || bm.notes.isEmpty()) {
                throw new IllegalArgumentException("Format file beatmap tidak valid atau kosong.");
            }
            if (shouldLoadAudio && (bm.audioFile == null || bm.audioFile.trim().isEmpty())) {
                throw new IllegalArgumentException("Beatmap tidak memiliki referensi audioFile.");
            }

            this.lanes = Math.max(4, Math.min(5, bm.lanes > 0 ? bm.lanes : 4));
            this.approachTime = bm.approachTime > 0.2 ? bm.approachTime : 1.5;
            this.songTitle = (bm.title != null && !bm.title.trim().isEmpty())
                    ? bm.title.trim()
                    : jf.getName().replace(".json", "");

            if (shouldLoadAudio) {
                File audioFile = new File(jf.getParent(), bm.audioFile);
                audio.load(audioFile.getAbsolutePath());
            }

            notes.clear();
            double maxNoteEnd = 0.0;
            for (NoteJSON n : bm.notes) {
                if (n.lane < 0) {
                    continue;
                }
                int clampedLane = Math.min(this.lanes - 1, n.lane);
                if ("hold".equalsIgnoreCase(n.type) && n.length > 0.05) {
                    notes.add(new HoldNote(clampedLane, n.time, n.length));
                    maxNoteEnd = Math.max(maxNoteEnd, n.time + n.length);
                } else {
                    notes.add(new TapNote(clampedLane, n.time));
                    maxNoteEnd = Math.max(maxNoteEnd, n.time);
                }
            }

            double audioDur = audio.getDurationSeconds();
            this.durationSeconds = Math.max(audioDur, maxNoteEnd + 2.0);

            if (bm.background != null && !bm.background.isEmpty()) {
                String lower = bm.background.toLowerCase();
                if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                    File bgFile = new File(jf.getParent(), bm.background);
                    this.backgroundPath = bgFile.exists() ? bgFile.getAbsolutePath() : null;
                } else {
                    this.backgroundPath = null;
                }
            } else {
                this.backgroundPath = null;
            }

            setSoundEnabled(soundEnabled);
        }

        public void start() {
            running = true;
            finished = false;
            clockDriftOffset = 0.0;

            if (sharedClock == null && audio.isLoaded()) {
                audio.play();
            }
            startNano = System.nanoTime();
        }

        public void update() {
            if (!running) {
                return;
            }

            double currentTime = getAudioTime();
            boolean shouldFinish;

            if (sharedClock != null) {
                shouldFinish = sharedClock.isFinished();
            } else if (audio.isLoaded()) {
                shouldFinish = (!audio.isPlaying() && currentTime > 2.0)
                        || (durationSeconds > 3.0 && currentTime >= durationSeconds + 0.5);
            } else {
                shouldFinish = currentTime >= durationSeconds + 0.5;
            }

            if (shouldFinish) {
                running = false;
                finished = true;
                audio.close();

                if (showSinglePlayerResult) {
                    SwingUtilities.invokeLater(() -> Main.showResult(
                            scoreManager.getScore(),
                            scoreManager.getMaxCombo(),
                            scoreManager.getPerfectCount(),
                            scoreManager.getGoodCount(),
                            scoreManager.getMissCount(),
                            scoreManager.getAccuracy(),
                            scoreManager.computeGrade(),
                            currentJsonPath
                    ));
                }
                return;
            }

            if (passiveVisualMode) {
                for (Note n : notes) {
                    if (!n.isHit() && !n.isMissed()) {
                        double endT = (n instanceof HoldNote)
                                ? n.getTime() + ((HoldNote) n).getLength()
                                : n.getTime();
                        if (currentTime > endT + 0.75) {
                            n.markMissedExternally();
                        }
                    }
                }
            } else {
                for (Note n : notes) {
                    n.update(currentTime, scoreManager);
                }
            }
        }

        public void stop() {
            running = false;
            audio.close();
        }

        public void handlePress(int lane, boolean isFirstPress) {
            if (!running) {
                return;
            }
            if (isFirstPress && soundEnabled) {
                SFXManager.play("normal");
            }

            double now = getAudioTime();
            Note closest = null;
            double minDiff = Double.MAX_VALUE;

            for (Note n : notes) {
                if (n.lane == lane && !n.isHit && !n.isMissed) {
                    if (n instanceof HoldNote && ((HoldNote) n).isHolding) {
                        continue;
                    }
                    double diff = Math.abs(n.time - now);
                    if (diff < minDiff) {
                        minDiff = diff;
                        closest = n;
                    }
                }
            }

            if (closest != null && minDiff <= Judgement.MISS.window) {
                closest.onKeyPressed(closest.time - now, scoreManager);
            }
        }

        public void handleRelease(int lane) {
            if (!running) {
                return;
            }
            double now = getAudioTime();
            for (Note n : notes) {
                if (n.lane == lane && n instanceof HoldNote) {
                    n.onKeyReleased(now, scoreManager);
                }
            }
        }

        public double getAudioTime() {
            if (sharedClock != null) {
                return sharedClock.getAudioTime();
            }
            if (!running) {
                return 0.0;
            }
            double nanoSec = (System.nanoTime() - startNano) / 1_000_000_000.0;
            if (audio.isPlaying()) {
                double clipSec = audio.getPosition();
                double targetOffset = clipSec - nanoSec;

                if (Math.abs(targetOffset - clockDriftOffset) > 0.25) {
                    clockDriftOffset = targetOffset;
                } else {
                    clockDriftOffset += (targetOffset - clockDriftOffset) * 0.12;
                }
            }
            return Math.max(0.0, nanoSec + clockDriftOffset);
        }

        public boolean isRunning() {
            return running;
        }

        public List<Note> getNotes() {
            return notes;
        }

        public int getLanes() {
            return lanes;
        }

        public double getApproachTime() {
            return approachTime;
        }

        public double getDurationSeconds() {
            return durationSeconds;
        }

        public String getSongTitle() {
            return songTitle;
        }

        public ScoreManager getScoreManager() {
            return scoreManager;
        }

        public int getScore() {
            return scoreManager.getScore();
        }

        public int getCombo() {
            return scoreManager.getCombo();
        }

        public String getBackgroundPath() {
            return backgroundPath;
        }

        public String getCurrentJsonPath() {
            return currentJsonPath;
        }
    }
}
