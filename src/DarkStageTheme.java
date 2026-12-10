import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;

public final class DarkStageTheme {

    private DarkStageTheme() {
    }

    public static final Color BG_CENTER      = new Color(0x1A, 0x1E, 0x26);
    public static final Color BG_TOP         = new Color(0x14, 0x17, 0x1D);
    public static final Color BG_BOT         = new Color(0x0B, 0x0D, 0x10);

    public static final Color CARD_BG        = new Color(0x16, 0x19, 0x20);
    public static final Color CARD_ELEVATED  = new Color(0x1C, 0x20, 0x29);
    public static final Color CARD_INPUT     = new Color(0x10, 0x12, 0x17);
    public static final Color CARD_BORDER    = new Color(0x29, 0x2F, 0x3B);
    public static final Color HARD_SHADOW    = new Color(0x06, 0x07, 0x09);

    public static final Color TEXT_MAIN      = new Color(0xE2, 0xE6, 0xEE);
    public static final Color TEXT_SUB       = new Color(0xB4, 0xBC, 0xC9);
    public static final Color TEXT_MUTED     = new Color(0x7C, 0x85, 0x94);
    public static final Color TEXT_DIM       = new Color(0x55, 0x5D, 0x6B);

    public static final Color BLUE_FILL      = new Color(0x17, 0x26, 0x3B);
    public static final Color BLUE_BTN       = new Color(0x26, 0x4D, 0x80);
    public static final Color BLUE_BTN_HOVER = new Color(0x2F, 0x5E, 0x9C);
    public static final Color BLUE_BORDER    = new Color(0x38, 0x68, 0xA6);
    public static final Color BLUE_TEXT      = new Color(0x7D, 0xA4, 0xD9);

    public static final Color RED_FILL       = new Color(0x33, 0x15, 0x19);
    public static final Color RED_BTN        = new Color(0x7D, 0x20, 0x27);
    public static final Color RED_BTN_HOVER  = new Color(0x96, 0x27, 0x30);
    public static final Color RED_BORDER     = new Color(0x9E, 0x2B, 0x32);
    public static final Color RED_TEXT       = new Color(0xD1, 0x6B, 0x70);

    public static final Color GREEN_FILL     = new Color(0x15, 0x28, 0x20);
    public static final Color GREEN_BTN      = new Color(0x21, 0x5C, 0x3E);
    public static final Color GREEN_BTN_HOV  = new Color(0x29, 0x70, 0x4C);
    public static final Color GREEN_BORDER   = new Color(0x2D, 0x7A, 0x53);
    public static final Color GREEN_TEXT     = new Color(0x68, 0xB8, 0x8E);

    public static final Color PLUM_FILL      = new Color(0x29, 0x17, 0x2E);
    public static final Color PLUM_BTN       = new Color(0x5C, 0x28, 0x66);
    public static final Color PLUM_BTN_HOV   = new Color(0x70, 0x32, 0x7C);
    public static final Color PLUM_BORDER    = new Color(0x7A, 0x3B, 0x85);
    public static final Color PLUM_TEXT      = new Color(0xB6, 0x7E, 0xC2);

    public static final Color AMBER_FILL     = new Color(0x2A, 0x21, 0x14);
    public static final Color AMBER_BORDER   = new Color(0x8A, 0x6A, 0x2C);
    public static final Color AMBER_TEXT     = new Color(0xCF, 0xA4, 0x44);

    public static final Color[] FRET_BASE = {
        new Color(0x25, 0x7A, 0x4B),
        new Color(0x9E, 0x2B, 0x32),
        new Color(0xB0, 0x86, 0x2B),
        new Color(0x29, 0x59, 0x99),
        new Color(0x7D, 0x86, 0x96)
    };

    public static final Color[] FRET_RIM = {
        new Color(0x3D, 0x9E, 0x68),
        new Color(0xC4, 0x45, 0x4D),
        new Color(0xCF, 0xA4, 0x44),
        new Color(0x47, 0x7A, 0xC2),
        new Color(0xAC, 0xB5, 0xC4)
    };

    public static final Color[] FRET_DARK = {
        new Color(0x13, 0x3D, 0x25),
        new Color(0x4D, 0x13, 0x17),
        new Color(0x54, 0x3F, 0x12),
        new Color(0x14, 0x2C, 0x4D),
        new Color(0x2A, 0x2E, 0x38)
    };

    public static final Font FONT_TITLE      = new Font("SansSerif", Font.BOLD, 34);
    public static final Font FONT_SUBTITLE   = new Font("SansSerif", Font.BOLD, 18);
    public static final Font FONT_BODY       = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font FONT_BODY_BOLD  = new Font("SansSerif", Font.BOLD, 14);
    public static final Font FONT_MONO_SM    = new Font("Monospaced", Font.BOLD, 12);
    public static final Font FONT_MONO_MD    = new Font("Monospaced", Font.BOLD, 14);
    public static final Font FONT_MONO_LG    = new Font("Monospaced", Font.BOLD, 22);
    public static final Font FONT_SCORE_XL   = new Font("Monospaced", Font.BOLD, 30);

    public static class DifficultyStyle {
        public final Color fill;
        public final Color btn;
        public final Color btnHover;
        public final Color border;
        public final Color text;

        public DifficultyStyle(Color fill, Color btn, Color btnHover, Color border, Color text) {
            this.fill = fill;
            this.btn = btn;
            this.btnHover = btnHover;
            this.border = border;
            this.text = text;
        }
    }

    public static DifficultyStyle styleForDifficulty(String diffLabel) {
        if (diffLabel == null) {
            return new DifficultyStyle(BLUE_FILL, BLUE_BTN, BLUE_BTN_HOVER, BLUE_BORDER, BLUE_TEXT);
        }
        String u = diffLabel.toUpperCase();
        if (u.contains("EASY")) {
            return new DifficultyStyle(GREEN_FILL, GREEN_BTN, GREEN_BTN_HOV, GREEN_BORDER, GREEN_TEXT);
        }
        if (u.contains("HARD") || u.contains("INSANE") || u.contains("EXPERT")) {
            return new DifficultyStyle(RED_FILL, RED_BTN, RED_BTN_HOVER, RED_BORDER, RED_TEXT);
        }
        if (u.contains("EXTRA") || u.contains("ADVENTURE") || u.contains("COLLAB") || u.contains("TAILED")) {
            return new DifficultyStyle(PLUM_FILL, PLUM_BTN, PLUM_BTN_HOV, PLUM_BORDER, PLUM_TEXT);
        }
        return new DifficultyStyle(BLUE_FILL, BLUE_BTN, BLUE_BTN_HOVER, BLUE_BORDER, BLUE_TEXT);
    }

    public static void enableQuality(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    public static Path2D createChamfer(double x, double y, double w, double h, double cut) {
        double c = Math.max(0, Math.min(cut, Math.min(w, h) / 2.0));
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x + c, y);
        p.lineTo(x + w - c, y);
        p.lineTo(x + w, y + c);
        p.lineTo(x + w, y + h - c);
        p.lineTo(x + w - c, y + h);
        p.lineTo(x + c, y + h);
        p.lineTo(x, y + h - c);
        p.lineTo(x, y + c);
        p.closePath();
        return p;
    }

    public static void drawPlaque(
            Graphics2D g2,
            int x, int y, int w, int h, int cut,
            Color fill, Color border, boolean hardShadow) {

        if (hardShadow) {
            g2.setColor(HARD_SHADOW);
            g2.fill(createChamfer(x + 4, y + 4, w, h, cut));
        }
        if (fill != null) {
            g2.setColor(fill);
            g2.fill(createChamfer(x, y, w, h, cut));
        }
        if (border != null) {
            Stroke prev = g2.getStroke();
            g2.setColor(border);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(createChamfer(x, y, w, h, cut));
            g2.setStroke(prev);
        }
    }

    private static Image duelStageArt;
    private static boolean duelLoaded = false;
    private static Image garageBandArt;
    private static boolean garageLoaded = false;

    public static synchronized Image getDuelStageArt() {
        if (!duelLoaded) {
            duelLoaded = true;
            try {
                File f = new File("assets/pixel_stage_duel.jpg");
                if (f.exists()) {
                    duelStageArt = ImageIO.read(f);
                }
            } catch (Exception e) {
                System.err.println("Gagal memuat pixel_stage_duel.jpg: " + e.getMessage());
            }
        }
        return duelStageArt;
    }

    public static synchronized Image getGarageBandArt() {
        if (!garageLoaded) {
            garageLoaded = true;
            try {
                File f = new File("assets/pixel_garage_band.jpg");
                if (f.exists()) {
                    garageBandArt = ImageIO.read(f);
                }
            } catch (Exception e) {
                System.err.println("Gagal memuat pixel_garage_band.jpg: " + e.getMessage());
            }
        }
        return garageBandArt;
    }

    public static void paintStageBackground(
            Graphics2D g2, int w, int h, Image bgImage, float imageOpacity) {

        GradientPaint gp = new GradientPaint(0, 0, BG_TOP, 0, h, BG_BOT);
        g2.setPaint(gp);
        g2.fillRect(0, 0, w, h);

        if (bgImage != null && imageOpacity > 0f) {
            int iw = bgImage.getWidth(null);
            int ih = bgImage.getHeight(null);
            if (iw > 0 && ih > 0) {
                Composite oldComp = g2.getComposite();
                Object oldInterp = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, imageOpacity)));

                double scale = Math.max((double) w / iw, (double) h / ih);
                int dw = (int) (iw * scale);
                int dh = (int) (ih * scale);
                int dx = (w - dw) / 2;
                int dy = (h - dh) / 2;
                g2.drawImage(bgImage, dx, dy, dw, dh, null);

                g2.setComposite(oldComp);
                if (oldInterp != null) {
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldInterp);
                }
            }
        }

        GradientPaint topShade = new GradientPaint(
                0, 0, new Color(10, 12, 16, 130),
                0, Math.max(80, h / 5), new Color(10, 12, 16, 0)
        );
        g2.setPaint(topShade);
        g2.fillRect(0, 0, w, Math.max(80, h / 5));

        GradientPaint botShade = new GradientPaint(
                0, h - Math.max(90, h / 4), new Color(10, 12, 16, 0),
                0, h, new Color(9, 11, 14, 165)
        );
        g2.setPaint(botShade);
        g2.fillRect(0, h - Math.max(90, h / 4), w, Math.max(90, h / 4));

        g2.setColor(new Color(0, 0, 0, 22));
        for (int y = 0; y < h; y += 3) {
            g2.fillRect(0, y, w, 1);
        }
    }

    public static void drawCenteredString(Graphics2D g2, String text, int x, int y, int width) {
        if (text == null) {
            return;
        }
        FontMetrics fm = g2.getFontMetrics();
        int tx = x + (width - fm.stringWidth(text)) / 2;
        g2.drawString(text, tx, y);
    }

    public static Color withAlpha(Color c, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    public static void styleScrollPane(JScrollPane sp) {
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setBorder(null);
        JScrollBar vsb = sp.getVerticalScrollBar();
        vsb.setOpaque(false);
        vsb.setPreferredSize(new Dimension(6, 0));
        vsb.setUnitIncrement(18);
        vsb.setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                this.thumbColor = CARD_BORDER;
                this.trackColor = BG_BOT;
            }

            @Override
            protected JButton createDecreaseButton(int orientation) {
                return createZeroButton();
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return createZeroButton();
            }

            private JButton createZeroButton() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                b.setMinimumSize(new Dimension(0, 0));
                b.setMaximumSize(new Dimension(0, 0));
                return b;
            }

            @Override
            protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(new Color(16, 19, 25, 140));
                g2.fillRoundRect(r.x, r.y, r.width, r.height, 6, 6);
                g2.dispose();
            }

            @Override
            protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
                if (r.isEmpty() || !scrollbar.isEnabled()) {
                    return;
                }
                Graphics2D g2 = (Graphics2D) g.create();
                enableQuality(g2);
                g2.setColor(isDragging || isThumbRollover() ? BLUE_BORDER : new Color(0x33, 0x3A, 0x48));
                g2.fillRoundRect(r.x, r.y + 2, r.width, Math.max(12, r.height - 4), 6, 6);
                g2.dispose();
            }
        });
    }

    public static class StageButton extends JButton {
        private Color baseBg;
        private Color hoverBg;
        private Color borderCol;
        private Color textCol;
        private int chamfer = 8;
        private boolean hovered = false;

        public StageButton(String text) {
            this(text, BLUE_BTN, BLUE_BTN_HOVER, BLUE_BORDER, TEXT_MAIN);
        }

        public StageButton(String text, Color baseBg, Color hoverBg, Color borderCol, Color textCol) {
            super(text);
            this.baseBg = baseBg;
            this.hoverBg = hoverBg;
            this.borderCol = borderCol;
            this.textCol = textCol;

            setFont(FONT_BODY_BOLD);
            setForeground(textCol);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(10, 20, 10, 20));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        public static StageButton createSecondary(String text) {
            return new StageButton(text, CARD_ELEVATED, new Color(0x25, 0x2B, 0x37), CARD_BORDER, TEXT_SUB);
        }

        public static StageButton createDanger(String text) {
            return new StageButton(text, RED_BTN, RED_BTN_HOVER, RED_BORDER, TEXT_MAIN);
        }

        public void setPalette(Color baseBg, Color hoverBg, Color borderCol, Color textCol) {
            this.baseBg = baseBg;
            this.hoverBg = hoverBg;
            this.borderCol = borderCol;
            this.textCol = textCol;
            repaint();
        }

        public void setChamfer(int cut) {
            this.chamfer = cut;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);

            int w = getWidth() - 4;
            int h = getHeight() - 4;
            boolean pressed = getModel().isPressed();
            boolean enabled = isEnabled();

            int ox = pressed && enabled ? 2 : 0;
            int oy = pressed && enabled ? 2 : 0;

            Color fill = !enabled
                    ? new Color(0x14, 0x17, 0x1D)
                    : (hovered ? hoverBg : baseBg);
            Color brd = !enabled
                    ? new Color(0x23, 0x28, 0x32)
                    : (hovered ? borderCol.brighter() : borderCol);

            if (!pressed && enabled) {
                g2.setColor(HARD_SHADOW);
                g2.fill(createChamfer(3, 3, w, h, chamfer));
            }

            g2.setColor(fill);
            g2.fill(createChamfer(ox, oy, w, h, chamfer));

            g2.setColor(brd);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(createChamfer(ox, oy, w, h, chamfer));

            g2.setFont(getFont());
            g2.setColor(enabled ? textCol : TEXT_DIM);
            FontMetrics fm = g2.getFontMetrics();
            String label = getText() != null ? getText() : "";
            int tx = ox + (w - fm.stringWidth(label)) / 2;
            int ty = oy + (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(label, tx, ty);

            g2.dispose();
        }
    }

    public static class StageTextField extends JTextField {
        private boolean focused = false;

        public StageTextField(int columns) {
            super(columns);
            setOpaque(false);
            setFont(FONT_BODY);
            setForeground(TEXT_MAIN);
            setCaretColor(BLUE_TEXT);
            setSelectionColor(BLUE_BTN);
            setSelectedTextColor(TEXT_MAIN);
            setBorder(new EmptyBorder(10, 14, 10, 14));

            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int w = getWidth() - 1;
            int h = getHeight() - 1;
            g2.setColor(CARD_INPUT);
            g2.fill(createChamfer(0, 0, w, h, 6));
            g2.setColor(focused ? BLUE_BORDER : CARD_BORDER);
            g2.setStroke(new BasicStroke(focused ? 1.8f : 1.2f));
            g2.draw(createChamfer(0, 0, w, h, 6));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class StagePasswordField extends JPasswordField {
        private boolean focused = false;

        public StagePasswordField(int columns) {
            super(columns);
            setOpaque(false);
            setFont(FONT_BODY);
            setForeground(TEXT_MAIN);
            setCaretColor(BLUE_TEXT);
            setSelectionColor(BLUE_BTN);
            setSelectedTextColor(TEXT_MAIN);
            setBorder(new EmptyBorder(10, 14, 10, 14));

            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    focused = true;
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    focused = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            enableQuality(g2);
            int w = getWidth() - 1;
            int h = getHeight() - 1;
            g2.setColor(CARD_INPUT);
            g2.fill(createChamfer(0, 0, w, h, 6));
            g2.setColor(focused ? BLUE_BORDER : CARD_BORDER);
            g2.setStroke(new BasicStroke(focused ? 1.8f : 1.2f));
            g2.draw(createChamfer(0, 0, w, h, 6));
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
