package ambatusong.game;

public enum Grade {
    S(50_000),
    A(30_000),
    B(20_000),
    C(0);

    private final int minScore;

    Grade(int minScore) {
        this.minScore = minScore;
    }

    // skor -> grade S/A/B/C
    public static Grade fromScore(int score) {
        for (Grade grade : values()) {
            if (score >= grade.minScore) {
                return grade;
            }
        }
        return C;
    }
}
