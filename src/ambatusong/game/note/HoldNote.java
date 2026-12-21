package ambatusong.game.note;

public class HoldNote extends Note {

    // boleh lepas sedikit lebih awal dari ujung note (detik)
    private static final double RELEASE_TOLERANCE = 0.2;

    private final double length;
    private boolean holding = false;

    public HoldNote(int lane, double time, double length) {
        super(lane, time);
        this.length = length;
    }

    public double getLength() {
        return length;
    }

    public double getEndTime() {
        return time + length;
    }

    public boolean isHolding() {
        return holding;
    }

    // MISS kalau ga pernah ditekan sampai lewat window
    @Override
    public Judgement checkExpired(double currentTime) {
        if (!holding && isActive()
                && currentTime > time + Judgement.MISS.getWindow()) {
            missed = true;
            return Judgement.MISS;
        }
        return null;
    }

    // mulai nahan kalau masih dalam window
    @Override
    public Judgement press(double diff) {
        if (Math.abs(diff) <= Judgement.MISS.getWindow()) {
            holding = true;
        }
        return null;
    }

    // lepas dekat ujung note = PERFECT, kecepetan = MISS
    @Override
    public Judgement release(double currentTime) {
        if (!holding) {
            return null;
        }

        holding = false;

        if (currentTime >= getEndTime() - RELEASE_TOLERANCE) {
            hit = true;
            return Judgement.PERFECT;
        }

        missed = true;
        return Judgement.MISS;
    }
}
