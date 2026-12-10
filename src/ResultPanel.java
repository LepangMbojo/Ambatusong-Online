import java.awt.*;
import java.io.File;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class ResultPanel extends JPanel {

    private final Main main;
    private boolean battleMode = false;

    private String songTitle = "";
    private String songPath = "";
    private int myScore = 0;
    private int myMaxCombo = 0;
    private int myPerfect = 0;
    private int myGood = 0;
    private int myMiss = 0;
    private double myAccuracy = 100.0;
    private String myGrade = "S";

    private String rivalName = "Rival";
    private int rivalScore = 0;
    private int rivalMaxCombo = 0;

    private final DarkStageTheme.StageButton primaryBtn;
    private final DarkStageTheme.StageButton secondaryBtn;

    public ResultPanel(Main main) {
        this.main = main;
        setLayout(new BorderLayout());
        setBackground(DarkStageTheme.BG_BOT);

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        bottomBar.setOpaque(false);
        bottomBar.setBorder(new EmptyBorder(12, 20, 34, 20));

        primaryBtn = new DarkStageTheme.StageButton("RETRY TRACK");
        primaryBtn.setPreferredSize(new Dimension(220, 48));
        primaryBtn.addActionListener(e -> onPrimaryAction());

        secondaryBtn = DarkStageTheme.StageButton.createSecondary("BACK TO SETLIST");
        secondaryBtn.setPreferredSize(new Dimension(220, 48));
        secondaryBtn.addActionListener(e -> onSecondaryAction());

        bottomBar.add(primaryBtn);
        bottomBar.add(secondaryBtn);
        add(bottomBar, BorderLayout.SOUTH);
    }

    private void onPrimaryAction() {
        if (battleMode) {
            main.showPanel("ROOM_LOBBY");
        } else {
            Main.playGame(Session.currentSongTitle);
        }
    }

    private void onSecondaryAction() {
        if (battleMode) {
            main.showPanel("MENU");
        } else {
            main.goToSongSelect();
        }
    }

    public void showResult(int score, int combo, String songPath) {
        showSoloResult(score, combo, 0, 0, 0, 100.0, score >= 50000 ? "S" : "A", songPath);
    }

    public void showSoloResult(
            int score,
            int maxCombo,
            int perfect,
            int good,
            int miss,
            double accuracy,
            String grade,
            String path) {

        this.battleMode = false;
        Session.currentSongTitle = path;
        this.songPath = path;
        this.songTitle = path != null ? new File(path).getName().replace(".json", "") : "Stage Complete";
        this.myScore = score;
        this.myMaxCombo = maxCombo;
        this.myPerfect = perfect;
        this.myGood = good;
        this.myMiss = miss;
        this.myAccuracy = accuracy;
        this.myGrade = grade != null ? grade : "S";

        primaryBtn.setText("RETRY TRACK ↻");
        primaryBtn.setVisible(true);
        secondaryBtn.setText("BACK TO SETLIST");
        secondaryBtn.setVisible(true);
        repaint();
    }

    public void showBattleResult(
            String title,
            int myScore,
            int myMaxCombo,
            int myPerfect,
            int myGood,
            int myMiss,
            double myAcc,
            String myGrade,
            String rivalName,
            int rivalScore,
            int rivalMaxCombo) {

        this.battleMode = true;
        this.songTitle = title != null ? title : "1v1 Guitar Battle";
        this.myScore = myScore;
        this.myMaxCombo = myMaxCombo;
        this.myPerfect = myPerfect;
        this.myGood = myGood;
        this.myMiss = myMiss;
        this.myAccuracy = myAcc;
        this.myGrade = myGrade != null ? myGrade : "A";

        this.rivalName = (rivalName != null && !rivalName.isEmpty()) ? rivalName : "Rival";
        this.rivalScore = rivalScore;
        this.rivalMaxCombo = rivalMaxCombo;

        primaryBtn.setText("BACK TO ROOM LOBBY ▶");
        primaryBtn.setVisible(true);
        secondaryBtn.setVisible(false);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        DarkStageTheme.enableQuality(g2);

        int w = getWidth();
        int h = getHeight();

        Image resBg = battleMode
                ? DarkStageTheme.getDuelStageArt()
                : DarkStageTheme.getGarageBandArt();
        DarkStageTheme.paintStageBackground(g2, w, h, resBg, 0.36f);

        if (battleMode) {
            paintBattleSummary(g2, w, h);
        } else {
            paintSoloSummary(g2, w, h);
        }

        g2.dispose();
    }

    private void paintSoloSummary(Graphics2D g2, int w, int h) {
        int cardW = Math.min(580, w - 64);
        int cardH = 420;
        int cx = (w - cardW) / 2;
        int cy = Math.max(36, (h - cardH - 80) / 2);

        DarkStageTheme.drawPlaque(
                g2, cx, cy, cardW, cardH, 12,
                DarkStageTheme.CARD_BG, DarkStageTheme.BLUE_BORDER, true
        );

        g2.setFont(DarkStageTheme.FONT_MONO_SM);
        g2.setColor(DarkStageTheme.BLUE_TEXT);
        DarkStageTheme.drawCenteredString(g2, "SOLO STAGE COMPLETE  •  " + Session.username, cx, cy + 34, cardW);

        g2.setFont(DarkStageTheme.FONT_SUBTITLE);
        g2.setColor(DarkStageTheme.TEXT_MAIN);
        String cleanTitle = songTitle.length() > 42 ? songTitle.substring(0, 41) + "…" : songTitle;
        DarkStageTheme.drawCenteredString(g2, cleanTitle, cx, cy + 62, cardW);

        int gradeBoxX = cx + 38;
        int gradeBoxY = cy + 92;
        DarkStageTheme.drawPlaque(
                g2, gradeBoxX, gradeBoxY, 155, 165, 10,
                DarkStageTheme.BLUE_FILL, DarkStageTheme.BLUE_BORDER, false
        );

        g2.setFont(DarkStageTheme.FONT_MONO_SM);
        g2.setColor(DarkStageTheme.BLUE_TEXT);
        DarkStageTheme.drawCenteredString(g2, "RANK", gradeBoxX, gradeBoxY + 26, 155);

        g2.setFont(new Font("Serif", Font.BOLD, 96));
        g2.setColor(DarkStageTheme.TEXT_MAIN);
        DarkStageTheme.drawCenteredString(g2, myGrade, gradeBoxX, gradeBoxY + 126, 155);

        int statX = gradeBoxX + 185;
        int statW = cardW - 260;

        g2.setFont(DarkStageTheme.FONT_MONO_SM);
        g2.setColor(DarkStageTheme.TEXT_MUTED);
        g2.drawString("FINAL SCORE", statX, gradeBoxY + 24);

        g2.setFont(new Font("Monospaced", Font.BOLD, 38));
        g2.setColor(DarkStageTheme.TEXT_MAIN);
        g2.drawString(String.format("%,d", myScore), statX, gradeBoxY + 66);

        g2.setFont(DarkStageTheme.FONT_MONO_MD);
        g2.setColor(DarkStageTheme.BLUE_TEXT);
        g2.drawString("MAX COMBO :  " + myMaxCombo + "x", statX, gradeBoxY + 108);
        g2.setColor(DarkStageTheme.GREEN_TEXT);
        g2.drawString(String.format("ACCURACY  :  %.1f%%", myAccuracy), statX, gradeBoxY + 138);

        int rowY = cy + 292;
        int boxGap = 14;
        int boxW = (cardW - 76 - boxGap * 2) / 3;

        drawCountBox(g2, cx + 38, rowY, boxW, 86, "PERFECT", myPerfect, DarkStageTheme.BLUE_FILL, DarkStageTheme.BLUE_BORDER, DarkStageTheme.BLUE_TEXT);
        drawCountBox(g2, cx + 38 + boxW + boxGap, rowY, boxW, 86, "GOOD", myGood, DarkStageTheme.GREEN_FILL, DarkStageTheme.GREEN_BORDER, DarkStageTheme.GREEN_TEXT);
        drawCountBox(g2, cx + 38 + (boxW + boxGap) * 2, rowY, boxW, 86, "MISS", myMiss, DarkStageTheme.RED_FILL, DarkStageTheme.RED_BORDER, DarkStageTheme.RED_TEXT);
    }

    private void paintBattleSummary(Graphics2D g2, int w, int h) {
        boolean won = myScore > rivalScore;
        boolean tied = myScore == rivalScore;

        String headline = won ? "VICTORY" : (tied ? "DRAW MATCH" : "DEFEAT");
        Color bannerFill = won ? DarkStageTheme.BLUE_FILL : (tied ? DarkStageTheme.CARD_BG : DarkStageTheme.RED_FILL);
        Color bannerBorder = won ? DarkStageTheme.BLUE_BORDER : (tied ? DarkStageTheme.CARD_BORDER : DarkStageTheme.RED_BORDER);
        Color bannerText = won ? DarkStageTheme.BLUE_TEXT : (tied ? DarkStageTheme.TEXT_MAIN : DarkStageTheme.RED_TEXT);

        int bannerW = Math.min(760, w - 64);
        int bx = (w - bannerW) / 2;
        int by = Math.max(26, (h - 460) / 2);

        DarkStageTheme.drawPlaque(g2, bx, by, bannerW, 96, 10, bannerFill, bannerBorder, true);

        g2.setFont(new Font("SansSerif", Font.BOLD, 36));
        g2.setColor(bannerText);
        DarkStageTheme.drawCenteredString(g2, headline, bx, by + 48, bannerW);

        int diff = Math.abs(myScore - rivalScore);
        String subText = tied
                ? songTitle + "  •  SKOR IMBANG"
                : songTitle + "  •  SELISIH " + String.format("%,d", diff) + " POIN";
        g2.setFont(DarkStageTheme.FONT_MONO_SM);
        g2.setColor(DarkStageTheme.TEXT_SUB);
        DarkStageTheme.drawCenteredString(g2, subText, bx, by + 76, bannerW);

        int cardGap = 24;
        int cardW = (bannerW - cardGap) / 2;
        int cardH = 265;
        int cy = by + 118;

        DarkStageTheme.drawPlaque(
                g2, bx, cy, cardW, cardH, 10,
                DarkStageTheme.BLUE_FILL, DarkStageTheme.BLUE_BORDER, true
        );
        g2.setFont(DarkStageTheme.FONT_MONO_SM);
        g2.setColor(DarkStageTheme.BLUE_TEXT);
        g2.drawString(won ? "★ WINNER  •  YOU" : "YOU  •  LOCAL PLAYER", bx + 24, cy + 32);

        g2.setFont(new Font("SansSerif", Font.BOLD, 24));
        g2.setColor(DarkStageTheme.TEXT_MAIN);
        g2.drawString(Session.username, bx + 24, cy + 64);

        g2.setFont(new Font("Monospaced", Font.BOLD, 34));
        g2.drawString(String.format("%,d", myScore), bx + 24, cy + 116);

        g2.setFont(DarkStageTheme.FONT_MONO_MD);
        g2.setColor(DarkStageTheme.TEXT_SUB);
        g2.drawString("MAX COMBO : " + myMaxCombo + "x", bx + 24, cy + 156);
        g2.drawString(String.format("ACCURACY  : %.1f%%  [RANK %s]", myAccuracy, myGrade), bx + 24, cy + 184);

        g2.setFont(DarkStageTheme.FONT_MONO_SM);
        g2.setColor(DarkStageTheme.BLUE_TEXT);
        g2.drawString("P: " + myPerfect + "   G: " + myGood + "   M: " + myMiss, bx + 24, cy + 224);

        int rx = bx + cardW + cardGap;
        DarkStageTheme.drawPlaque(
                g2, rx, cy, cardW, cardH, 10,
                DarkStageTheme.RED_FILL, DarkStageTheme.RED_BORDER, true
        );
        g2.setFont(DarkStageTheme.FONT_MONO_SM);
        g2.setColor(DarkStageTheme.RED_TEXT);
        g2.drawString((!won && !tied) ? "★ WINNER  •  RIVAL" : "RIVAL  •  OPPONENT", rx + 24, cy + 32);

        g2.setFont(new Font("SansSerif", Font.BOLD, 24));
        g2.setColor(DarkStageTheme.TEXT_MAIN);
        g2.drawString(rivalName, rx + 24, cy + 64);

        g2.setFont(new Font("Monospaced", Font.BOLD, 34));
        g2.drawString(String.format("%,d", rivalScore), rx + 24, cy + 116);

        g2.setFont(DarkStageTheme.FONT_MONO_MD);
        g2.setColor(DarkStageTheme.TEXT_SUB);
        g2.drawString("MAX COMBO : " + rivalMaxCombo + "x", rx + 24, cy + 156);
    }

    private void drawCountBox(
            Graphics2D g2, int x, int y, int w, int h,
            String label, int val, Color fill, Color border, Color textCol) {

        DarkStageTheme.drawPlaque(g2, x, y, w, h, 7, fill, border, false);
        g2.setFont(DarkStageTheme.FONT_MONO_SM);
        g2.setColor(textCol);
        DarkStageTheme.drawCenteredString(g2, label, x, y + 26, w);

        g2.setFont(DarkStageTheme.FONT_MONO_LG);
        g2.setColor(DarkStageTheme.TEXT_MAIN);
        DarkStageTheme.drawCenteredString(g2, String.valueOf(val), x, y + 60, w);
    }
}
