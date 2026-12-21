package ambatusong.game.multiplayer;

import java.util.Arrays;

public class LaneActivity {

    private static final long FLASH_NANOS = 150_000_000L;

    private final boolean[] held;
    private final long[] flashUntil;

    LaneActivity(int lanes) {
        held = new boolean[lanes];
        flashUntil = new long[lanes];
    }

    boolean press(int lane) {
        if (!isValid(lane)) {
            return false;
        }

        boolean wasHeld = held[lane];
        held[lane] = true;
        flashUntil[lane] = System.nanoTime() + FLASH_NANOS;
        return !wasHeld;
    }

    boolean release(int lane) {
        if (!isValid(lane) || !held[lane]) {
            return false;
        }

        held[lane] = false;
        return true;
    }

    void clear() {
        Arrays.fill(held, false);
        Arrays.fill(flashUntil, 0);
    }

    public boolean isHeld(int lane) {
        return isValid(lane) && held[lane];
    }

    public boolean isFlashing(int lane, long nowNanos) {
        return isValid(lane) && nowNanos < flashUntil[lane];
    }

    private boolean isValid(int lane) {
        return lane >= 0 && lane < held.length;
    }
}
