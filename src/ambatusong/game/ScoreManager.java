package ambatusong.game;

import ambatusong.game.note.Judgement;

public class ScoreManager {

    private int score = 0;
    private int combo = 0;
    private int maxCombo = 0;
    private int perfect = 0;
    private int good = 0;
    private int miss = 0;

    // tambah skor & combo dari satu judgement
    public void add(Judgement judgement) {
        switch (judgement) {
            case PERFECT -> perfect++;
            case GOOD -> good++;
            case MISS -> miss++;
        }

        if (judgement == Judgement.MISS) {
            combo = 0;
        } else {
            combo++;
            maxCombo = Math.max(maxCombo, combo);
            // multiplier naik 1 tiap 100 combo
            score += judgement.getScore() * (1 + (combo / 100));
        }

        System.out.println(
                "Judgement: " + judgement + " | Score: " + score + " | Combo: " + combo
        );
    }

    public int getScore() {
        return score;
    }

    public int getCombo() {
        return combo;
    }

    public int getMaxCombo() {
        return maxCombo;
    }

    public PlayStats getStats() {
        return new PlayStats(perfect, good, miss, maxCombo);
    }
}
