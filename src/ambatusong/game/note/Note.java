package ambatusong.game.note;

/**
 * Note dalam beatmap. Kelas ini hanya berisi aturan note;
 * skor dan suara diurus oleh GameEngine berdasarkan Judgement yang dikembalikan.
 */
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

    /** Note masih perlu digambar / dinilai. */
    public boolean isActive() {
        return !hit && !missed;
    }

    /** @return MISS bila note baru saja terlewat, selain itu null. */
    public abstract Judgement checkExpired(double currentTime);

    /**
     * @param diff waktu note dikurangi waktu sekarang (detik)
     * @return judgement yang memberi skor, atau null
     */
    public abstract Judgement press(double diff);

    /** @return judgement saat tombol dilepas, atau null */
    public Judgement release(double currentTime) {
        return null;
    }
}
