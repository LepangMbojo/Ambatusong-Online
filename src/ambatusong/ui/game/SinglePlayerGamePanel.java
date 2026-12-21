package ambatusong.ui.game;

import ambatusong.audio.Sfx;
import ambatusong.audio.SoundEffects;
import ambatusong.config.AppConfig;
import ambatusong.game.GameEngine;
import ambatusong.ui.Navigator;
import ambatusong.ui.ScreenLifecycle;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Halaman permainan single player: menjalankan game loop,
 * meneruskan input ke GameEngine, dan menggambar lewat SinglePlayerRenderer.
 */
public class SinglePlayerGamePanel extends JPanel implements Runnable, ScreenLifecycle {

    private final Navigator navigator;
    private final SinglePlayerRenderer renderer =
            new SinglePlayerRenderer(AppConfig.WINDOW_WIDTH, AppConfig.WINDOW_HEIGHT);

    private GameEngine engine;
    private LaneInputHandler input;
    private Image backgroundImage;

    private volatile Thread gameThread;
    private volatile long introStartTime = 0;
    private volatile boolean engineStarted = false;

    public SinglePlayerGamePanel(Navigator navigator) {
        this.navigator = navigator;

        setPreferredSize(new Dimension(AppConfig.WINDOW_WIDTH, AppConfig.WINDOW_HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
    }

    // ==========================================
    // LIFECYCLE
    // ==========================================

    public void start(String beatmapPath) {
        stopGame();

        try {
            engine = new GameEngine();
            engine.loadBeatmap(beatmapPath);
            engine.setOnFinished(this::onGameFinished);

            String bg = engine.getBackgroundPath();
            backgroundImage = bg != null
                    ? Toolkit.getDefaultToolkit().createImage(bg)
                    : null;

            installKeyListeners();

            engineStarted = false;
            introStartTime = 0;

            gameThread = new Thread(this, "Game-Loop");
            gameThread.start();

            requestFocusInWindow();

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage());
            navigator.showSongSelect();
        }
    }

    public void stopGame() {
        Thread old = gameThread;
        gameThread = null;

        if (old != null) {
            old.interrupt();
        }

        if (engine != null) {
            engine.stop();
        }

        engineStarted = false;
    }

    @Override
    public void onHide() {
        stopGame();
    }

    private void installKeyListeners() {
        for (KeyListener k : getKeyListeners()) {
            removeKeyListener(k);
        }

        input = new LaneInputHandler(engine);
        addKeyListener(input);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    stopGame();
                    navigator.showSongSelect();
                }
            }
        });
    }

    /** Dipanggil dari thread game ketika lagu selesai. */
    private void onGameFinished(GameEngine finished) {
        SwingUtilities.invokeLater(() -> navigator.showResult(
                finished.getScore(),
                finished.getCombo(),
                finished.getBeatmapPath()
        ));
    }

    // ==========================================
    // GAME LOOP
    // ==========================================

    @Override
    public void run() {
        introStartTime = System.currentTimeMillis();
        SoundEffects.play(Sfx.INTRO);

        GameEngine current = engine;

        while (Thread.currentThread() == gameThread) {
            if (!engineStarted && introElapsed() >= SinglePlayerRenderer.INTRO_SECONDS) {
                current.start();
                engineStarted = true;
            }

            if (engineStarted) {
                current.update();
            }

            repaint();
        }
    }

    private double introElapsed() {
        return (System.currentTimeMillis() - introStartTime) / 1000.0;
    }

    // ==========================================
    // RENDER
    // ==========================================

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();

        if (backgroundImage != null) {
            g2.drawImage(backgroundImage, 0, 0, w, h, this);
            g2.setColor(new Color(0, 0, 0, 150));
            g2.fillRect(0, 0, w, h);
        }

        if (engine == null) {
            return;
        }

        LaneInputHandler currentInput = input;
        renderer.render(
                g2,
                engine,
                lane -> currentInput != null && currentInput.isLanePressed(lane),
                engineStarted,
                introStartTime == 0 ? -1 : introElapsed(),
                w,
                h
        );
    }
}
