package ambatusong.game.note;

/** Penilaian ketepatan menekan note (window dalam detik). */
public enum Judgement {
    PERFECT(300, 0.05),
    GOOD(100, 0.12),
    MISS(0, 0.5);

    private final int score;
    private final double window;

    Judgement(int score, double window) {
        this.score = score;
        this.window = window;
    }

    public int getScore() {
        return score;
    }

    public double getWindow() {
        return window;
    }
}
