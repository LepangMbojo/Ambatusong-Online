package ambatusong.ui.game;

import java.awt.event.KeyEvent;

/** Pemetaan tombol keyboard ke lane: S D J K L. */
public final class LaneKeyBindings {

    private static final int[] KEY_CODES = {
            KeyEvent.VK_S, KeyEvent.VK_D, KeyEvent.VK_J, KeyEvent.VK_K, KeyEvent.VK_L
    };

    private static final String[] LABELS = {"S", "D", "J", "K", "L"};

    private LaneKeyBindings() {
    }

    /** @return nomor lane, atau -1 bila tombol bukan tombol lane yang aktif. */
    public static int laneFor(int keyCode, int laneCount) {
        int max = Math.min(laneCount, KEY_CODES.length);

        for (int lane = 0; lane < max; lane++) {
            if (KEY_CODES[lane] == keyCode) {
                return lane;
            }
        }

        return -1;
    }

    public static String label(int lane) {
        return lane >= 0 && lane < LABELS.length ? LABELS[lane] : "";
    }
}
