package ambatusong.ui.common;

import ambatusong.config.AppConfig;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.LayoutManager;
import javax.swing.ImageIcon;
import javax.swing.JPanel;

/** Panel dengan gambar latar menu dan lapisan gelap di atasnya. */
public class BackgroundPanel extends JPanel {

    private static Image sharedBackground;

    private final Image background;
    private final Color overlay;

    /**
     * @param overlayAlpha 0 (tanpa gelap) sampai 255 (hitam penuh)
     */
    public BackgroundPanel(LayoutManager layout, int overlayAlpha) {
        super(layout);
        this.background = loadBackground();
        this.overlay = new Color(0, 0, 0, overlayAlpha);
    }

    private static synchronized Image loadBackground() {
        if (sharedBackground == null) {
            sharedBackground = new ImageIcon(AppConfig.MENU_BACKGROUND).getImage();
        }
        return sharedBackground;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (background != null) {
            g.drawImage(background, 0, 0, getWidth(), getHeight(), this);
            g.setColor(overlay);
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }
}
