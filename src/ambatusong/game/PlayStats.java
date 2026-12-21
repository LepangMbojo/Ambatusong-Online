package ambatusong.game;

public record PlayStats(int perfect, int good, int miss, int maxCombo) {

    public double accuracy() {
        int total = perfect + good + miss;
        if (total == 0) {
            return 0;
        }
        // GOOD dihitung sepertiga PERFECT
        return (perfect * 300.0 + good * 100.0) / (total * 300.0) * 100;
    }
}
