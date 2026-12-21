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

public class GameEngine {

    // lagu dianggap selesai kalau udah ga bunyi lewat dari detik ini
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

    private volatile Judgement lastJudgement;
    private volatile long lastJudgementAt;

    // load beatmap + lagunya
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

    public void setSharedClock(GameEngine clock) {
        this.sharedClock = clock;
    }

    public void setSoundEnabled(boolean enabled) {
        this.soundEnabled = enabled;
    }

    public void setOnFinished(Consumer<GameEngine> listener) {
        this.onFinished = listener;
    }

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

    // lagu selesai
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

    public void handlePress(int lane, boolean isFirstPress) {
        handlePress(lane, isFirstPress, getAudioTime());
    }

    public void handlePress(int lane, boolean isFirstPress, double at) {
        if (!running) {
            return;
        }

        if (isFirstPress) {
            playSound(Sfx.HIT_NORMAL);
        }

        Note closest = findClosestNote(lane, at);

        if (closest != null
                && Math.abs(closest.getTime() - at) <= Judgement.MISS.getWindow()) {

            Judgement j = closest.press(closest.getTime() - at);
            if (j != null) {
                record(j);
            }

        } else if (isFirstPress) {
            applyJudgement(Judgement.MISS);
        }
    }

    public void handleRelease(int lane) {
        handleRelease(lane, getAudioTime());
    }

    public void handleRelease(int lane, double at) {
        if (!running) {
            return;
        }

        for (Note note : notes) {
            if (note.getLane() != lane || !(note instanceof HoldNote)) {
                continue;
            }

            Judgement j = note.release(at);

            if (j == Judgement.PERFECT) {
                record(j);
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

    private void applyJudgement(Judgement j) {
        record(j);

        if (j == Judgement.MISS) {
            playSound(Sfx.MISS);
        }
    }

    private void record(Judgement j) {
        scoreManager.add(j);
        lastJudgement = j;
        lastJudgementAt = System.nanoTime();
    }

    private void playSound(Sfx sfx) {
        if (soundEnabled) {
            SoundEffects.play(sfx);
        }
    }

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

    public int getMaxCombo() {
        return scoreManager.getMaxCombo();
    }

    public PlayStats getStats() {
        return scoreManager.getStats();
    }

    public Judgement getLastJudgement() {
        return lastJudgement;
    }

    public long getLastJudgementAt() {
        return lastJudgementAt;
    }

    public double getDuration() {
        double length = music.getLength();
        if (length > 0) {
            return length;
        }

        double lastNote = 0;
        for (Note note : notes) {
            double end = note instanceof HoldNote hold ? hold.getEndTime() : note.getTime();
            lastNote = Math.max(lastNote, end);
        }
        return lastNote + MIN_PLAY_TIME_BEFORE_FINISH;
    }

    public String getBackgroundPath() {
        return beatmap != null ? beatmap.backgroundPath() : null;
    }

    public String getBeatmapPath() {
        return beatmap != null ? beatmap.sourcePath() : null;
    }
}
