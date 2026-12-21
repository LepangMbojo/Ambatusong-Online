package ambatusong.game.note;

public class TapNote extends Note {

    public TapNote(int lane, double time) {
        super(lane, time);
    }

    // kelewat garis hit kelamaan = MISS
    @Override
    public Judgement checkExpired(double currentTime) {
        if (isActive() && currentTime > time + Judgement.MISS.getWindow()) {
            missed = true;
            return Judgement.MISS;
        }
        return null;
    }

    // diff = waktu note - waktu sekarang, makin kecil makin bagus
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
            // kena tapi kejauhan, note hilang tanpa skor
            hit = true;
        }

        return null;
    }
}
