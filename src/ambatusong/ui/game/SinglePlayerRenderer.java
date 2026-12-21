package ambatusong.ui.game;

import ambatusong.game.GameEngine;
import ambatusong.game.note.HoldNote;
import ambatusong.game.note.Note;
import ambatusong.ui.common.Theme;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.function.IntPredicate;

/** Menggambar layar permainan single player. */
public class SinglePlayerRenderer {

    public static final double INTRO_SECONDS = 3.0;

    private static final int NOTE_WIDTH = 60;

    private static final String[] INTRO_TEXT = {"AMBA", "TU", "SONG"};
    private static final Color[] INTRO_COLORS = {Color.CYAN, Color.YELLOW, Color.MAGENTA};

    private final int width;
    private final int height;
    private final int hitY;

    public SinglePlayerRenderer(int width, int height) {
        this.width = width;
        this.height = height;
        this.hitY = height - 90;
    }

    /**
     * @param lanePressed  lane yang sedang ditekan pemain
     * @param showNotes    false selama intro
     * @param introElapsed detik sejak intro dimulai
     */
    public void render(Graphics2D g, GameEngine engine, IntPredicate lanePressed,
                       boolean showNotes, double introElapsed,
                       int panelWidth, int panelHeight) {

        drawLanes(g, engine.getLanes(), lanePressed);

        if (showNotes) {
            drawNotes(g, engine);
        }

        drawScore(g, engine);
        drawIntro(g, introElapsed, panelWidth, panelHeight);
    }

    private int startX(int lanes) {
        return (width - lanes * NOTE_WIDTH) / 2;
    }

    private void drawLanes(Graphics2D g, int lanes, IntPredicate lanePressed) {
        int startX = startX(lanes);

        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(3));
        g.drawLine(startX, hitY, startX + lanes * NOTE_WIDTH, hitY);

        for (int i = 0; i < lanes; i++) {
            int x = startX + i * NOTE_WIDTH;

            g.setColor(new Color(30, 30, 30, 100));
            g.fillRect(x, 0, NOTE_WIDTH, height);
            g.setColor(Color.GRAY);
            g.drawRect(x, 0, NOTE_WIDTH, height);

            if (lanePressed.test(i)) {
                g.setColor(new Color(255, 255, 255, 50));
                g.fillRect(x, 0, NOTE_WIDTH, height);
                g.setColor(Theme.laneColor(i));
                g.fillOval(x + 5, hitY - 10, NOTE_WIDTH - 10, 20);
            }
        }
    }

    private void drawNotes(Graphics2D g, GameEngine engine) {
        double currentTime = engine.getAudioTime();
        double approachTime = engine.getApproachTime();
        int startX = startX(engine.getLanes());
        double speed = hitY / approachTime;

        for (Note note : engine.getNotes()) {
            if (!NoteGeometry.isVisible(note, currentTime, approachTime)) {
                continue;
            }

            NoteGeometry geo = NoteGeometry.of(note, currentTime, hitY, speed);
            int x = startX + note.getLane() * NOTE_WIDTH;
            Color c = Theme.laneColor(note.getLane());

            if (note instanceof HoldNote) {
                g.setColor(c.darker());
                g.fillRect(x + 15, geo.tailY(), NOTE_WIDTH - 30, geo.tailLength());
                g.setColor(c);
                g.drawRect(x + 15, geo.tailY(), NOTE_WIDTH - 30, geo.tailLength());
            }

            g.setColor(c);
            g.fillRoundRect(x + 5, geo.headY() - 10, NOTE_WIDTH - 10, 20, 10, 10);

            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2));
            g.drawRoundRect(x + 5, geo.headY() - 10, NOTE_WIDTH - 10, 20, 10, 10);
        }
    }

    private void drawScore(Graphics2D g, GameEngine engine) {
        g.setColor(Color.WHITE);
        g.setFont(Theme.bold(20));
        g.drawString("Score: " + engine.getScore(), 20, 30);
        g.drawString("Combo: " + engine.getCombo(), 20, 60);
    }

    /** Teks "AMBA" - "TU" - "SONG", masing-masing satu detik. */
    private void drawIntro(Graphics2D g, double elapsed, int w, int h) {
        if (elapsed < 0 || elapsed >= INTRO_SECONDS) {
            return;
        }

        int index = (int) elapsed;
        String text = INTRO_TEXT[index];

        g.setFont(new Font(Theme.BODY_FONT, Font.BOLD, 150));
        FontMetrics fm = g.getFontMetrics();

        int x = (w - fm.stringWidth(text)) / 2;
        int y = (h + fm.getAscent()) / 2 - 20;

        g.setColor(Color.BLACK);
        g.drawString(text, x + 5, y + 5);
        g.setColor(INTRO_COLORS[index]);
        g.drawString(text, x, y);
    }
}
