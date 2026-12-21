package ambatusong.game;

import ambatusong.audio.MusicPlayer;
import ambatusong.audio.Sfx;
import ambatusong.audio.SoundEffects;
import ambatusong.game.beatmap.Beatmap;
import ambatusong.game.beatmap.BeatmapLoader;
import ambatusong.game.note.HoldNote;
import ambatusong.game.note.Judgement;
import ambatusong.game.note.Note;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Logika satu permainan: jam lagu, penilaian input, skor.
 * Tidak tahu apa-apa tentang tampilan; UI mendengarkan lewat {@link #setOnFinished}.
 */
public class GameEngine {

    /** Lagu dianggap selesai bila tidak diputar lagi setelah detik ini. */
    private static final double MIN_PLAY_TIME_BEFORE_FINISH = 2.0;

    private final List<Note> notes = new CopyOnWriteArrayList<>();
    private final MusicPlayer music = new MusicPlayer();
    private final ScoreManager scoreManager = new ScoreManager();

    private Beatmap beatmap;
    private volatile boolean running = false;
    private volatile boolean finished = false;
    private double startTime = 0;

    private GameEngine sharedClock;
    private boolean soundEnabled = true;
    private Consumer<GameEngine> onFinished;

    // ==========================================
    // SETUP
    // ==========================================

    public void loadBeatmap(String jsonPath) throws Exception {
        SoundEffects.loadAll();

        beatmap = BeatmapLoader.load(jsonPath);

        if (beatmap.audioPath() != null) {
            try {
                music.load(beatmap.audioPath());
            } catch (Exception e) {
                System.err.println("Audio gagal dimuat: " + e.getMessage());
            }
        }

        notes.clear();
        notes.addAll(beatmap.notes());
    }

    /** Engine ini memakai jam engine lain dan tidak memutar lagunya sendiri. */
    public void setSharedClock(GameEngine clock) {
        this.sharedClock = clock;
    }

    public void setSoundEnabled(boolean enabled) {
        this.soundEnabled = enabled;
    }

    /** Dipanggil (dari thread game) ketika lagu selesai. */
    public void setOnFinished(Consumer<GameEngine> listener) {
        this.onFinished = listener;
    }

    // ==========================================
    // LIFECYCLE
    // ==========================================

    public void start() {
        running = true;
        finished = false;

        if (sharedClock == null) {
            music.play();
        }

        startTime = System.nanoTime() / 1_000_000_000.0;
    }

    public void update() {
        if (!running) {
            return;
        }

        double now = getAudioTime();

        boolean shouldFinish = sharedClock != null
                ? sharedClock.isFinished()
                : !music.isPlaying() && now > MIN_PLAY_TIME_BEFORE_FINISH;

        if (shouldFinish) {
            finish();
            return;
        }

        for (Note note : notes) {
            Judgement j = note.checkExpired(now);
            if (j != null) {
                applyJudgement(j);
            }
        }
    }

    private void finish() {
        running = false;
        finished = true;

        music.stop();
        music.close();

        if (onFinished != null) {
            onFinished.accept(this);
        }
    }

    public void stop() {
        running = false;
        music.stop();
        music.close();
    }

    // ==========================================
    // INPUT
    // ==========================================

    /**
     * @param isFirstPress false bila event berasal dari key-repeat
     */
    public void handlePress(int lane, boolean isFirstPress) {
        if (!running) {
            return;
        }

        if (isFirstPress) {
            playSound(Sfx.HIT_NORMAL);
        }

        double now = getAudioTime();
        Note closest = findClosestNote(lane, now);

        if (closest != null
                && Math.abs(closest.getTime() - now) <= Judgement.MISS.getWindow()) {

            Judgement j = closest.press(closest.getTime() - now);
            if (j != null) {
                scoreManager.add(j);
            }

        } else if (isFirstPress) {
            applyJudgement(Judgement.MISS);
            System.out.println("Press ignored (out of judgement window).");
        }
    }

    public void handleRelease(int lane) {
        if (!running) {
            return;
        }

        double now = getAudioTime();

        for (Note note : notes) {
            if (note.getLane() != lane || !(note instanceof HoldNote)) {
                continue;
            }

            Judgement j = note.release(now);

            if (j == Judgement.PERFECT) {
                scoreManager.add(j);
                playSound(Sfx.HOLD_FINISH);
            } else if (j != null) {
                applyJudgement(j);
            }
        }
    }

    private Note findClosestNote(int lane, double now) {
        Note closest = null;
        double minDiff = Double.MAX_VALUE;

        for (Note note : notes) {
            if (note.getLane() == lane && note.isActive()) {
                double diff = Math.abs(note.getTime() - now);
                if (diff < minDiff) {
                    minDiff = diff;
                    closest = note;
                }
            }
        }

        return closest;
    }

    /** Menambah skor; MISS juga memutar suara combo break. */
    private void applyJudgement(Judgement j) {
        scoreManager.add(j);

        if (j == Judgement.MISS) {
            playSound(Sfx.MISS);
        }
    }

    private void playSound(Sfx sfx) {
        if (soundEnabled) {
            SoundEffects.play(sfx);
        }
    }

    // ==========================================
    // STATE
    // ==========================================

    /** Waktu permainan dalam detik. */
    public double getAudioTime() {
        if (sharedClock != null) {
            return sharedClock.getAudioTime();
        }

        if (music.isPlaying()) {
            return music.getPosition();
        }

        return (System.nanoTime() / 1e9) - startTime;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isFinished() {
        return finished;
    }

    public List<Note> getNotes() {
        return notes;
    }

    public int getLanes() {
        return beatmap != null ? beatmap.lanes() : 4;
    }

    public double getApproachTime() {
        return beatmap != null ? beatmap.approachTime() : 2.0;
    }

    public int getScore() {
        return scoreManager.getScore();
    }

    public int getCombo() {
        return scoreManager.getCombo();
    }

    public String getBackgroundPath() {
        return beatmap != null ? beatmap.backgroundPath() : null;
    }

    public String getBeatmapPath() {
        return beatmap != null ? beatmap.sourcePath() : null;
    }
}
