package ambatusong.ui.game;

import ambatusong.game.PlayStats;
import ambatusong.game.multiplayer.BattleResult;
import ambatusong.game.multiplayer.BattleSession;
import ambatusong.ui.common.Components;
import ambatusong.ui.common.Theme;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

class BattleOverlay {

    private static final int CARD_WIDTH = 520;
    private static final Color CARD_FILL = new Color(14, 18, 36, 240);
    private static final Color TEXT_DIM = new Color(190, 195, 215);
    private static final Color GOLD = new Color(255, 215, 80);
    private static final Color LOSE = new Color(255, 110, 110);

    void render(Graphics2D g, BattleSession session, int w, int h, boolean exitArmed) {
        long elapsed = session.getPhaseElapsedMs();

        switch (session.getPhase()) {
            case CONNECTING -> drawNotice(g, w, h,
                    "MENGHUBUNGKAN" + dots(elapsed),
                    "Membuka kanal UDP ke server");
            case WAITING_OPPONENT -> drawNotice(g, w, h,
                    "MENUNGGU LAWAN" + dots(elapsed),
                    session.getOpponentName() + " belum terhubung  ·  " + elapsed / 1000 + " dtk");
            case COUNTDOWN -> drawIntro(g, session, w, h, elapsed);
            case WAITING_RESULT -> drawBanner(g, w, 400, "Menunggu skor akhir lawan" + dots(elapsed));
            case FINISHED -> drawResult(g, session.getResult(), w, h);
            case FAILED -> drawFailure(g, session.getFailureReason(), w, h);
            default -> {
            }
        }

        if (exitArmed) {
            drawBanner(g, w, 450, "Tekan ESC sekali lagi untuk menyerah dan keluar");
        }
    }

    private void drawNotice(Graphics2D g, int w, int h, String title, String subtitle) {
        dim(g, w, h, 150);
        int y = drawCard(g, w, h, 150, BattleRenderer.PLAYER_ACCENT);

        g.setFont(Theme.bold(30));
        g.setColor(Color.WHITE);
        Components.drawCentered(g, title, 0, y + 65, w);

        g.setFont(Theme.plain(16));
        g.setColor(TEXT_DIM);
        Components.drawCentered(g, subtitle, 0, y + 100, w);

        drawHint(g, w, y + 150 + 28, "ESC  batal");
    }

    // intro AMBA TU SONG + nama kedua pemain
    private void drawIntro(Graphics2D g, BattleSession session, int w, int h, long elapsed) {
        dim(g, w, h, 80);
        SinglePlayerRenderer.drawIntro(g, elapsed / 1000.0, w, h);

        g.setFont(Theme.bold(20));
        g.setColor(BattleRenderer.PLAYER_ACCENT);
        String player = session.getPlayerName();
        int gap = 30;
        g.drawString(player, w / 2 - gap - g.getFontMetrics().stringWidth(player), h - 110);

        g.setColor(BattleRenderer.OPPONENT_ACCENT);
        g.drawString(session.getOpponentName(), w / 2 + gap, h - 110);

        g.setFont(Theme.bold(16));
        g.setColor(Color.WHITE);
        Components.drawCentered(g, "VS", 0, h - 111, w);
    }

    // hasil akhir battle
    private void drawResult(Graphics2D g, BattleResult result, int w, int h) {
        dim(g, w, h, 170);

        Color headlineColor = switch (result.outcome()) {
            case WIN -> GOLD;
            case LOSE -> LOSE;
            case DRAW -> Color.WHITE;
        };

        int cardHeight = 300;
        int y = drawCard(g, w, h, cardHeight, headlineColor);
        int left = (w - CARD_WIDTH) / 2;
        int column = CARD_WIDTH / 2;

        g.setFont(Theme.bold(40));
        g.setColor(headlineColor);
        Components.drawCentered(g, result.headline(), 0, y + 62, w);

        drawScoreColumn(g, left, y + 115, column,
                result.playerName(), result.playerScore(), BattleRenderer.PLAYER_ACCENT);
        drawScoreColumn(g, left + column, y + 115, column,
                result.opponentName(), result.opponentScore(), BattleRenderer.OPPONENT_ACCENT);

        g.setColor(new Color(255, 255, 255, 50));
        g.setStroke(new BasicStroke(1));
        g.drawLine(w / 2, y + 95, w / 2, y + 175);

        PlayStats stats = result.playerStats();
        g.setFont(Theme.plain(13));
        g.setColor(TEXT_DIM);
        Components.drawCentered(g, String.format(
                "PERFECT %d  ·  GOOD %d  ·  MISS %d  ·  MAX COMBO %d  ·  AKURASI %.1f%%",
                stats.perfect(), stats.good(), stats.miss(), stats.maxCombo(), stats.accuracy()
        ), 0, y + 212, w);

        String remark = result.remark();
        if (!remark.isEmpty()) {
            g.setFont(Theme.plain(13));
            g.setColor(Color.ORANGE);
            Components.drawCentered(g, remark, 0, y + 240, w);
        }

        drawHint(g, w, y + cardHeight - 22, "ENTER  kembali ke lobby");
    }

    private void drawScoreColumn(Graphics2D g, int x, int y, int width,
                                 String name, int score, Color accent) {
        g.setFont(Theme.bold(18));
        g.setColor(accent);
        Components.drawCentered(g, name, x, y, width);

        g.setFont(Theme.bold(34));
        g.setColor(Color.WHITE);
        Components.drawCentered(g, String.format("%,d", score), x, y + 48, width);
    }

    private void drawFailure(Graphics2D g, String reason, int w, int h) {
        dim(g, w, h, 170);
        int y = drawCard(g, w, h, 170, LOSE);

        g.setFont(Theme.bold(30));
        g.setColor(LOSE);
        Components.drawCentered(g, "PERTANDINGAN BATAL", 0, y + 62, w);

        g.setFont(Theme.plain(15));
        g.setColor(TEXT_DIM);
        Components.drawCentered(g, reason, 0, y + 100, w);

        drawHint(g, w, y + 170 - 22, "ENTER  kembali ke lobby");
    }

    private void drawBanner(Graphics2D g, int w, int y, String text) {
        int width = 460;
        int x = (w - width) / 2;

        g.setColor(new Color(0, 0, 0, 190));
        g.fillRoundRect(x, y, width, 40, 20, 20);

        g.setFont(Theme.bold(15));
        g.setColor(Color.WHITE);
        Components.drawCentered(g, text, x, y + 26, width);
    }

    private int drawCard(Graphics2D g, int w, int h, int height, Color border) {
        int x = (w - CARD_WIDTH) / 2;
        int y = (h - height) / 2;

        g.setColor(CARD_FILL);
        g.fillRoundRect(x, y, CARD_WIDTH, height, 24, 24);

        g.setColor(Theme.withAlpha(border, 200));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(x, y, CARD_WIDTH, height, 24, 24);
        return y;
    }

    private void drawHint(Graphics2D g, int w, int y, String text) {
        g.setFont(Theme.bold(13));
        g.setColor(new Color(150, 155, 175));
        Components.drawCentered(g, text, 0, y, w);
    }

    private void dim(Graphics2D g, int w, int h, int alpha) {
        g.setColor(new Color(0, 0, 0, alpha));
        g.fillRect(0, 0, w, h);
    }

    private static String dots(long elapsedMs) {
        return ".".repeat((int) (elapsedMs / 400 % 4));
    }
}
