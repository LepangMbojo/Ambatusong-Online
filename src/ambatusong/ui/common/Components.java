package ambatusong.ui.common;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

public final class Components {

    private Components() {
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    public static JLabel centeredLabel(String text, Font font, Color color) {
        JLabel label = label(text, font, color);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        return label;
    }

    public static JButton menuButton(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setFont(Theme.bold(18));
        button.addActionListener(e -> action.run());
        return button;
    }

    public static JButton coloredButton(String text, Color bg, int fontSize,
                                        Runnable action) {
        JButton button = new JButton(text);
        button.setFont(Theme.bold(fontSize));
        button.setBackground(bg);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.addActionListener(e -> action.run());
        return button;
    }

    public static JButton formButton(String text, Color bg, Runnable action) {
        JButton button = coloredButton(text, bg, 14, action);
        button.setPreferredSize(new Dimension(100, 40));
        return button;
    }

    public static void drawCentered(Graphics2D g, String text,
                                    int x, int y, int width) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, x + (width - fm.stringWidth(text)) / 2, y);
    }
}
