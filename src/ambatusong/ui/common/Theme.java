package ambatusong.ui.common;

import java.awt.Color;
import java.awt.Font;

/** Warna dan font yang dipakai bersama oleh semua halaman. */
public final class Theme {

    private Theme() {
    }

    public static final String TITLE_FONT = "Poppins";
    public static final String BODY_FONT = "Arial";

    public static final Color DARK_BACKGROUND = new Color(20, 20, 30);
    public static final Color GREEN = new Color(50, 200, 50);
    public static final Color BLUE = new Color(50, 100, 200);
    public static final Color RED = new Color(200, 50, 50);
    public static final Color LIGHT_RED = new Color(255, 100, 100);

    /** Warna lane 0..4. */
    public static final Color[] LANE_COLORS = {
            Color.RED, Color.CYAN, Color.GREEN, Color.YELLOW, Color.MAGENTA
    };

    public static Color laneColor(int lane) {
        return LANE_COLORS[lane % LANE_COLORS.length];
    }

    public static Font title(int size) {
        return new Font(TITLE_FONT, Font.BOLD, size);
    }

    public static Font bold(int size) {
        return new Font(BODY_FONT, Font.BOLD, size);
    }

    public static Font plain(int size) {
        return new Font(BODY_FONT, Font.PLAIN, size);
    }

    public static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }
}
