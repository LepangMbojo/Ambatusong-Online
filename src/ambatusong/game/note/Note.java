package ambatusong.game.note;

public abstract class Note {

    protected final int lane;
    protected final double time;
    protected boolean hit = false;
    protected boolean missed = false;

    protected Note(int lane, double time) {
        this.lane = lane;
        this.time = time;
    }

    public int getLane() {
        return lane;
    }

    public double getTime() {
        return time;
    }

    public boolean isHit() {
        return hit;
    }

    public boolean isMissed() {
        return missed;
    }

    public boolean isActive() {
        return !hit && !missed;
    }

    public abstract Judgement checkExpired(double currentTime);

    public abstract Judgement press(double diff);

    public Judgement release(double currentTime) {
        return null;
    }
}
