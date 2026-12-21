package ambatusong.ui.game;

import ambatusong.game.GameEngine;
import ambatusong.game.multiplayer.BattleSession;
import ambatusong.game.note.HoldNote;
import ambatusong.game.note.Note;
import ambatusong.ui.common.Components;
import ambatusong.ui.common.Theme;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.util.function.IntPredicate;

/** Menggambar layar battle multiplayer (pemain kiri, lawan kanan). */
public class BattleRenderer {

    private static final int HIT_Y = 480;
    private static final int BOARD_TOP = 165;
    private static final int MAX_LANE_WIDTH = 65;

    private static final Color CONNECTED = new Color(80, 255, 150);
    private static final Color PLAYER_ACCENT = new Color(0, 220, 255);
    private static final Color OPPONENT_ACCENT = new Color(255, 80, 180);

    /** Data satu sisi papan yang akan digambar. */
    private record Side(
            GameEngine engine,
            String title,
            Color accent,
            boolean connected,
            String status,
            int score,
            int combo,
            IntPredicate held,
            IntPredicate flashing
    ) {
    }

    public void render(Graphics2D g, BattleSession session, int w, int h) {
        int half = w / 2;

        drawBackground(g, w, h, half);

        GameEngine player = session.getPlayer();

        if (player != null) {
            long now = System.nanoTime();
            boolean ready = session.isNetworkReady();

            drawSide(g, session, 0, half, new Side(
                    player,
                    "PLAYER 1",
                    PLAYER_ACCENT,
                    ready,
                    ready ? "● CONNECTED" : "● CONNECTING",
                    player.getScore(),
                    player.getCombo(),
                    session::isPlayerHolding,
                    lane -> session.isPlayerLaneFlashing(lane, now)
            ));

            boolean opponentConnected = session.isOpponentConnected();

            drawSide(g, session, half, half, new Side(
                    session.getOpponent(),
                    session.getOpponentName(),
                    OPPONENT_ACCENT,
                    opponentConnected,
                    opponentConnected ? "● CONNECTED" : "● WAITING",
                    session.getOpponentScore(),
                    session.getOpponentCombo(),
                    session::isOpponentHolding,
                    lane -> session.isOpponentLaneFlashing(lane, now)
            ));
        }

        if (!session.isGameStarted()) {
            drawCountdown(g, session, w);
        }
    }

    private void drawBackground(Graphics2D g, int w, int h, int half) {
        g.setPaint(new GradientPaint(
                0, 0, new Color(8, 12, 30),
                w, h, new Color(25, 10, 35)
        ));
        g.fillRect(0, 0, w, h);

        g.setColor(new Color(15, 35, 55, 210));
        g.fillRoundRect(12, 12, half - 22, h - 24, 22, 22);

        g.setColor(new Color(50, 20, 50, 210));
        g.fillRoundRect(half + 10, 12, half - 22, h - 24, 22, 22);

        g.setColor(new Color(100, 220, 255, 150));
        g.setStroke(new BasicStroke(2));
        g.drawLine(half, 15, half, h - 15);
    }

    private void drawSide(Graphics2D g, BattleSession session,
                          int offsetX, int width, Side side) {

        Graphics2D g2 = (Graphics2D) g.create();

        int lanes = side.engine() != null ? side.engine().getLanes() : 4;
        int boardHeight = HIT_Y - BOARD_TOP;
        int laneWidth = Math.min(MAX_LANE_WIDTH, (width - 36) / lanes);
        int startX = offsetX + (width - laneWidth * lanes) / 2;

        drawHeader(g2, side, offsetX, width);

        // Batasi gambar agar note tidak keluar dari area permainan.
        g2.clipRect(offsetX + 8, BOARD_TOP, width - 16, boardHeight + 45);

        drawLanes(g2, side, lanes, startX, laneWidth, boardHeight);

        if (side.engine() != null && session.isGameStarted()) {
            drawNotes(g2, side.engine(), lanes, startX, laneWidth, boardHeight);
        }

        drawJudgementLine(g2, side.accent(), startX, laneWidth * lanes);
        drawKeyIndicators(g2, side, lanes, startX, laneWidth);

        g2.dispose();
    }

    private void drawHeader(Graphics2D g, Side side, int offsetX, int width) {
        g.setFont(Theme.bold(23));
        g.setColor(side.accent());
        Components.drawCentered(g, side.title(), offsetX, 43, width);

        g.setFont(Theme.bold(11));
        g.setColor(side.connected() ? CONNECTED : Color.ORANGE);
        Components.drawCentered(g, side.status(), offsetX, 65, width);

        g.setFont(Theme.bold(27));
        g.setColor(Color.WHITE);
        Components.drawCentered(g, String.format("%,d", side.score()), offsetX, 105, width);

        g.setFont(Theme.bold(14));
        g.setColor(side.accent());
        Components.drawCentered(g, side.combo() + " COMBO", offsetX, 130, width);
    }

    private void drawLanes(Graphics2D g, Side side, int lanes,
                           int startX, int laneWidth, int boardHeight) {

        for (int i = 0; i < lanes; i++) {
            int x = startX + i * laneWidth;
            Color laneColor = Theme.laneColor(i);
            boolean held = side.held().test(i);
            boolean flashing = side.flashing().test(i);

            g.setColor(new Color(255, 255, 255, 12));
            g.fillRoundRect(x + 2, BOARD_TOP, laneWidth - 4, boardHeight, 8, 8);

            if (held || flashing) {
                g.setColor(Theme.withAlpha(laneColor, held ? 75 : 110));
                g.fillRoundRect(x + 2, BOARD_TOP, laneWidth - 4, boardHeight, 8, 8);
            }

            g.setColor(Theme.withAlpha(laneColor, 110));
            g.setStroke(new BasicStroke(1.2f));
            g.drawRoundRect(x + 2, BOARD_TOP, laneWidth - 4, boardHeight, 8, 8);
        }
    }

    private void drawNotes(Graphics2D g, GameEngine engine, int lanes,
                           int startX, int laneWidth, int boardHeight) {

        double currentTime = engine.getAudioTime();
        double approachTime = engine.getApproachTime();

        if (approachTime <= 0) {
            return;
        }

        double speed = boardHeight / approachTime;

        for (Note note : engine.getNotes()) {
            int lane = note.getLane();

            if (lane < 0 || lane >= lanes
                    || !NoteGeometry.isVisible(note, currentTime, approachTime)) {
                continue;
            }

            NoteGeometry geo = NoteGeometry.of(note, currentTime, HIT_Y, speed);
            int x = startX + lane * laneWidth;
            int y = geo.headY();
            Color color = Theme.laneColor(lane);

            if (note instanceof HoldNote && geo.tailLength() > 0) {
                drawHoldBody(g, color, x, laneWidth, geo);
            }

            // Glow kepala note.
            g.setColor(Theme.withAlpha(color, 75));
            g.fillRoundRect(x, y - 15, laneWidth, 30, 12, 12);

            // Kepala note.
            g.setColor(color);
            g.fillRoundRect(x + 7, y - 9, laneWidth - 14, 18, 8, 8);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(1.5f));
            g.drawRoundRect(x + 7, y - 9, laneWidth - 14, 18, 8, 8);
        }
    }

    private void drawHoldBody(Graphics2D g, Color color, int x, int laneWidth,
                              NoteGeometry geo) {
        int tailY = geo.tailY();
        int tailLength = geo.tailLength();

        g.setColor(Theme.withAlpha(color, 65));
        g.fillRoundRect(x + 9, tailY - 3, laneWidth - 18, tailLength + 6, 12, 12);

        g.setColor(color.darker());
        g.fillRoundRect(x + 13, tailY, laneWidth - 26, tailLength, 8, 8);

        g.setColor(color);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(x + 13, tailY, laneWidth - 26, tailLength, 8, 8);
    }

    private void drawJudgementLine(Graphics2D g, Color accent, int startX, int totalWidth) {
        g.setColor(Theme.withAlpha(accent, 70));
        g.fillRoundRect(startX, HIT_Y - 5, totalWidth, 10, 8, 8);

        g.setColor(accent);
        g.setStroke(new BasicStroke(2.5f));
        g.drawLine(startX, HIT_Y, startX + totalWidth, HIT_Y);
    }

    private void drawKeyIndicators(Graphics2D g, Side side, int lanes,
                                   int startX, int laneWidth) {
        g.setFont(Theme.bold(14));

        for (int i = 0; i < lanes; i++) {
            int x = startX + i * laneWidth;
            boolean held = side.held().test(i);

            g.setColor(held ? side.accent() : new Color(35, 40, 55));
            g.fillRoundRect(x + 7, HIT_Y + 12, laneWidth - 14, 28, 8, 8);

            g.setColor(held ? Color.WHITE : side.accent());
            Components.drawCentered(g, LaneKeyBindings.label(i), x, HIT_Y + 32, laneWidth);
        }
    }

    private void drawCountdown(Graphics2D g, BattleSession session, int width) {
        if (!session.isNetworkReady()) {
            return;
        }

        int number = 3 - (int) (session.getCountdownElapsedMs() / 1000);
        String text = number > 0 ? String.valueOf(number) : "START!";

        g.setFont(Theme.bold(90));
        g.setColor(Color.YELLOW);
        Components.drawCentered(g, text, 0, 300, width);
    }
}
