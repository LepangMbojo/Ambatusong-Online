package ambatusong.ui.game;

import ambatusong.game.GameEngine;
import ambatusong.game.multiplayer.BattlePhase;
import ambatusong.game.multiplayer.BattleSession;
import ambatusong.game.multiplayer.LaneActivity;
import ambatusong.game.multiplayer.OpponentStatus;
import ambatusong.game.note.HoldNote;
import ambatusong.game.note.Judgement;
import ambatusong.game.note.Note;
import ambatusong.ui.common.Components;
import ambatusong.ui.common.Theme;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

public class BattleRenderer {

    static final Color PLAYER_ACCENT = new Color(0, 220, 255);
    static final Color OPPONENT_ACCENT = new Color(255, 80, 180);

    private static final int HIT_Y = 480;
    private static final int BOARD_TOP = 165;
    private static final int MAX_LANE_WIDTH = 65;
    private static final int LEAD_BAR_WIDTH = 220;
    private static final long JUDGEMENT_VISIBLE_NANOS = 450_000_000L;

    private static final Color ONLINE = new Color(80, 255, 150);
    private static final Color WARNING = new Color(255, 170, 60);
    private static final Color OFFLINE = new Color(255, 90, 90);
    private static final Color MUTED = new Color(150, 160, 180);

    private final BattleOverlay overlay = new BattleOverlay();

    private String backgroundPath;
    private Image background;

    private record Side(
            GameEngine engine,
            LaneActivity lanes,
            String name,
            Color accent,
            String status,
            Color statusColor,
            int score,
            int combo
    ) {
    }

    public void render(Graphics2D g, BattleSession session, int w, int h, boolean exitArmed) {
        GameEngine player = session.getPlayer();
        int half = w / 2;

        drawBackground(g, player, w, h, half);

        if (player == null) {
            return;
        }

        long now = System.nanoTime();
        BattlePhase phase = session.getPhase();
        boolean showNotes = phase == BattlePhase.PLAYING
                || phase == BattlePhase.WAITING_RESULT
                || phase == BattlePhase.FINISHED;

        drawSide(g, 0, half, playerSide(session), showNotes, now);
        drawSide(g, half, half, opponentSide(session), showNotes, now);
        drawLeadBar(g, player.getScore(), session.getOpponentScore(), w);

        if (showNotes) {
            drawProgress(g, player, w);
        }

        overlay.render(g, session, w, h, exitArmed);
    }

    private Side playerSide(BattleSession session) {
        GameEngine player = session.getPlayer();
        boolean connecting = session.getPhase() == BattlePhase.CONNECTING;

        return new Side(
                player,
                session.getPlayerLanes(),
                session.getPlayerName(),
                PLAYER_ACCENT,
                connecting ? "● MENGHUBUNGKAN" : "● KAMU",
                connecting ? WARNING : ONLINE,
                player.getScore(),
                player.getCombo()
        );
    }

    private Side opponentSide(BattleSession session) {
        OpponentStatus status = session.getOpponentStatus();

        return new Side(
                session.getOpponent(),
                session.getOpponentLanes(),
                session.getOpponentName(),
                OPPONENT_ACCENT,
                "● " + status.label(),
                statusColor(status),
                session.getOpponentScore(),
                session.getOpponentCombo()
        );
    }

    private static Color statusColor(OpponentStatus status) {
        return switch (status) {
            case ONLINE -> ONLINE;
            case LAGGING -> WARNING;
            case LOST, LEFT -> OFFLINE;
            case FINISHED -> PLAYER_ACCENT;
            case UNKNOWN -> MUTED;
        };
    }

    // bg lagu digelapin + 2 panel kiri kanan
    private void drawBackground(Graphics2D g, GameEngine engine, int w, int h, int half) {
        Image image = loadBackground(engine != null ? engine.getBackgroundPath() : null);

        if (image != null) {
            // penuhin layar tanpa bikin gambar gepeng
            double scale = Math.max(w / (double) image.getWidth(null),
                    h / (double) image.getHeight(null));
            int drawW = (int) (image.getWidth(null) * scale);
            int drawH = (int) (image.getHeight(null) * scale);
            g.drawImage(image, (w - drawW) / 2, (h - drawH) / 2, drawW, drawH, null);
            g.setColor(new Color(5, 5, 15, 185));
        } else {
            g.setPaint(new GradientPaint(
                    0, 0, new Color(8, 12, 30),
                    w, h, new Color(25, 10, 35)
            ));
        }
        g.fillRect(0, 0, w, h);

        g.setColor(new Color(15, 35, 55, 200));
        g.fillRoundRect(12, 12, half - 22, h - 24, 22, 22);

        g.setColor(new Color(50, 20, 50, 200));
        g.fillRoundRect(half + 10, 12, half - 22, h - 24, 22, 22);

        g.setColor(new Color(100, 220, 255, 150));
        g.setStroke(new BasicStroke(2));
        g.drawLine(half, 15, half, h - 15);
    }

    // gambar bg cuma di-load sekali per lagu
    private Image loadBackground(String path) {
        if (path == null) {
            return null;
        }

        if (!path.equals(backgroundPath)) {
            backgroundPath = path;
            try {
                background = ImageIO.read(new File(path));
            } catch (IOException e) {
                background = null;
            }
        }

        return background;
    }

    // satu sisi: header, lane, note, garis hit, tombol
    private void drawSide(Graphics2D g, int offsetX, int width, Side side,
                          boolean showNotes, long now) {

        Graphics2D g2 = (Graphics2D) g.create();

        int lanes = side.engine() != null ? side.engine().getLanes() : 4;
        int boardHeight = HIT_Y - BOARD_TOP;
        int laneWidth = Math.min(MAX_LANE_WIDTH, (width - 36) / lanes);
        int boardWidth = laneWidth * lanes;
        int startX = offsetX + (width - boardWidth) / 2;

        drawHeader(g2, side, offsetX, width);

        g2.clipRect(offsetX + 8, BOARD_TOP, width - 16, boardHeight + 45);

        drawLanes(g2, side.lanes(), lanes, startX, laneWidth, boardHeight, now);

        if (showNotes && side.engine() != null) {
            drawNotes(g2, side.engine(), lanes, startX, laneWidth, boardHeight);
            drawJudgement(g2, side.engine(), startX, boardWidth, now);
        }

        drawJudgementLine(g2, side.accent(), startX, boardWidth);
        drawKeyIndicators(g2, side, lanes, startX, laneWidth);

        g2.dispose();
    }

    private void drawHeader(Graphics2D g, Side side, int offsetX, int width) {
        g.setFont(Theme.bold(23));
        g.setColor(side.accent());
        Components.drawCentered(g, side.name(), offsetX, 43, width);

        g.setFont(Theme.bold(11));
        g.setColor(side.statusColor());
        Components.drawCentered(g, side.status(), offsetX, 65, width);

        g.setFont(Theme.bold(30));
        g.setColor(Color.WHITE);
        Components.drawCentered(g, String.format("%,d", side.score()), offsetX, 105, width);

        g.setFont(Theme.bold(14));
        g.setColor(side.accent());
        Components.drawCentered(g, side.combo() + " COMBO", offsetX, 130, width);
    }

    private void drawLanes(Graphics2D g, LaneActivity activity, int lanes,
                           int startX, int laneWidth, int boardHeight, long now) {

        for (int i = 0; i < lanes; i++) {
            int x = startX + i * laneWidth;
            Color laneColor = Theme.laneColor(i);
            boolean held = activity.isHeld(i);
            boolean flashing = activity.isFlashing(i, now);

            g.setColor(new Color(0, 0, 0, 90));
            g.fillRoundRect(x + 2, BOARD_TOP, laneWidth - 4, boardHeight, 8, 8);

            if (held || flashing) {
                g.setPaint(new GradientPaint(
                        0, BOARD_TOP, Theme.withAlpha(laneColor, 0),
                        0, HIT_Y, Theme.withAlpha(laneColor, flashing ? 130 : 90)
                ));
                g.fillRoundRect(x + 2, BOARD_TOP, laneWidth - 4, boardHeight, 8, 8);
            }

            g.setColor(Theme.withAlpha(laneColor, 90));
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

            g.setColor(Theme.withAlpha(color, 70));
            g.fillRoundRect(x + 3, y - 13, laneWidth - 6, 26, 12, 12);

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

        g.setColor(Theme.withAlpha(color, 110));
        g.fillRoundRect(x + 13, tailY, laneWidth - 26, tailLength, 8, 8);

        g.setColor(color);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(x + 13, tailY, laneWidth - 26, tailLength, 8, 8);
    }

    // tulisan PERFECT/GOOD/MISS 
    private void drawJudgement(Graphics2D g, GameEngine engine, int startX,
                               int boardWidth, long now) {

        Judgement judgement = engine.getLastJudgement();
        long age = now - engine.getLastJudgementAt();

        if (judgement == null || age < 0 || age > JUDGEMENT_VISIBLE_NANOS) {
            return;
        }

        float progress = age / (float) JUDGEMENT_VISIBLE_NANOS;
        int alpha = Math.round(255 * (1 - progress * progress));
        int y = HIT_Y - 70 - Math.round(14 * progress);

        g.setFont(Theme.bold(24));
        g.setColor(new Color(0, 0, 0, alpha / 2));
        Components.drawCentered(g, judgement.name(), startX + 2, y + 2, boardWidth);
        g.setColor(Theme.withAlpha(judgementColor(judgement), alpha));
        Components.drawCentered(g, judgement.name(), startX, y, boardWidth);
    }

    private static Color judgementColor(Judgement judgement) {
        return switch (judgement) {
            case PERFECT -> new Color(120, 230, 255);
            case GOOD -> new Color(130, 255, 140);
            case MISS -> OFFLINE;
        };
    }

    private void drawJudgementLine(Graphics2D g, Color accent, int startX, int boardWidth) {
        g.setColor(Theme.withAlpha(accent, 70));
        g.fillRoundRect(startX, HIT_Y - 5, boardWidth, 10, 8, 8);

        g.setColor(accent);
        g.setStroke(new BasicStroke(2.5f));
        g.drawLine(startX, HIT_Y, startX + boardWidth, HIT_Y);
    }

    private void drawKeyIndicators(Graphics2D g, Side side, int lanes,
                                   int startX, int laneWidth) {
        g.setFont(Theme.bold(14));

        for (int i = 0; i < lanes; i++) {
            int x = startX + i * laneWidth;
            boolean held = side.lanes().isHeld(i);

            g.setColor(held ? side.accent() : new Color(35, 40, 55));
            g.fillRoundRect(x + 7, HIT_Y + 12, laneWidth - 14, 28, 8, 8);

            g.setColor(held ? Color.WHITE : side.accent());
            Components.drawCentered(g, LaneKeyBindings.label(i), x, HIT_Y + 32, laneWidth);
        }
    }

    private void drawLeadBar(Graphics2D g, int playerScore, int opponentScore, int w) {
        int total = playerScore + opponentScore;
        double share = total == 0 ? 0.5 : playerScore / (double) total;

        int x = (w - LEAD_BAR_WIDTH) / 2;
        int y = 143;
        int split = (int) Math.round(LEAD_BAR_WIDTH * share);

        g.setColor(new Color(10, 12, 25));
        g.fillRoundRect(x - 2, y - 2, LEAD_BAR_WIDTH + 4, 12, 10, 10);

        g.setColor(PLAYER_ACCENT);
        g.fillRect(x, y, split, 8);
        g.setColor(OPPONENT_ACCENT);
        g.fillRect(x + split, y, LEAD_BAR_WIDTH - split, 8);

        g.setColor(Color.WHITE);
        g.fillRect(x + split - 1, y - 3, 3, 14);

        int diff = playerScore - opponentScore;
        if (diff != 0) {
            g.setFont(Theme.bold(12));
            g.setColor(diff > 0 ? PLAYER_ACCENT : OPPONENT_ACCENT);
            Components.drawCentered(g, String.format("+%,d", Math.abs(diff)),
                    x, y - 8, LEAD_BAR_WIDTH);
        }
    }

    private void drawProgress(Graphics2D g, GameEngine engine, int w) {
        double duration = engine.getDuration();
        if (duration <= 0) {
            return;
        }

        double progress = Math.max(0, Math.min(1, engine.getAudioTime() / duration));

        g.setColor(new Color(255, 255, 255, 30));
        g.fillRect(0, 0, w, 4);
        g.setColor(new Color(255, 230, 90));
        g.fillRect(0, 0, (int) (w * progress), 4);
    }
}
