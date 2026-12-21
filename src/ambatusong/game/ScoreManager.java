package ambatusong.game;

import ambatusong.game.note.Judgement;

/** Menghitung skor dan combo. Multiplier = 1 + (combo / 100). */
public class ScoreManager {

    private int score = 0;
    private int combo = 0;

    public void add(Judgement judgement) {
        if (judgement == Judgement.MISS) {
            combo = 0;
        } else {
            combo++;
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
}
