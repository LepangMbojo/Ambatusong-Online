package ambatusong.game.note;

/** Note biasa: tekan sekali tepat di garis hit. */
public class TapNote extends Note {

    public TapNote(int lane, double time) {
        super(lane, time);
    }

    @Override
    public Judgement checkExpired(double currentTime) {
        if (isActive() && currentTime > time + Judgement.MISS.getWindow()) {
            missed = true;
            return Judgement.MISS;
        }
        return null;
    }

    @Override
    public Judgement press(double diff) {
        double abs = Math.abs(diff);

        if (abs <= Judgement.PERFECT.getWindow()) {
            hit = true;
            return Judgement.PERFECT;
        }

        if (abs <= Judgement.GOOD.getWindow()) {
            hit = true;
            return Judgement.GOOD;
        }

        if (abs <= Judgement.MISS.getWindow()) {
            // Kena tetapi terlalu jauh: note hilang tanpa skor.
            hit = true;
        }

        return null;
    }
}
