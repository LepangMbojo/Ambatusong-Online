package ambatusong.ui.game;

import ambatusong.game.multiplayer.BattleResult;
import ambatusong.game.multiplayer.BattleSession;
import ambatusong.service.RoomService;
import ambatusong.ui.Navigator;
import ambatusong.ui.ScreenLifecycle;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Halaman battle multiplayer: meneruskan input ke BattleSession,
 * menjalankan timer frame, dan menggambar lewat BattleRenderer.
 */
public class MultiplayerGamePanel extends JPanel implements ScreenLifecycle {

    private static final int FRAME_MS = 16;

    private final Navigator navigator;
    private final BattleSession session;
    private final BattleRenderer renderer = new BattleRenderer();
    private final Timer gameTimer;

    private boolean resultShown = false;

    public MultiplayerGamePanel(Navigator navigator, RoomService roomService) {
        this.navigator = navigator;
        this.session = new BattleSession(roomService, SwingUtilities::invokeLater);

        setLayout(null);
        setBackground(new Color(10, 10, 20));
        setFocusable(true);

        gameTimer = new Timer(FRAME_MS, e -> onFrame());

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    stopBattle();
                    navigator.showRoomLobby();
                    return;
                }
                int lane = laneFor(e);
                if (lane >= 0) {
                    session.pressLane(lane);
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                int lane = laneFor(e);
                if (lane >= 0) {
                    session.releaseLane(lane);
                }
            }
        });
    }

    private int laneFor(KeyEvent e) {
        int lanes = session.getPlayer() != null
                ? session.getPlayer().getLanes()
                : BattleSession.MAX_LANES;
        return LaneKeyBindings.laneFor(e.getKeyCode(), lanes);
    }

    // ==========================================
    // LIFECYCLE
    // ==========================================

    public void startBattle(String beatmapPath) {
        stopBattle();

        try {
            session.start(beatmapPath, this::onConnectionFailed);
            resultShown = false;
            gameTimer.start();
            requestFocusInWindow();

        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(
                    this,
                    "Gagal memuat Multiplayer Battle: " + e.getMessage()
            );
            stopBattle();
            navigator.showRoomLobby();
        }
    }

    public void stopBattle() {
        gameTimer.stop();
        session.stop();
        resultShown = false;
    }

    @Override
    public void onHide() {
        stopBattle();
    }

    private void onConnectionFailed(String message) {
        JOptionPane.showMessageDialog(this, "Gagal menghubungkan UDP:\n" + message);
        stopBattle();
        navigator.showRoomLobby();
    }

    private void onFrame() {
        session.tick();

        if (session.isFinished()) {
            finishBattle();
        }

        repaint();
    }

    private void finishBattle() {
        if (resultShown) {
            return;
        }

        resultShown = true;
        gameTimer.stop();

        BattleResult result = session.getResult();

        JOptionPane.showMessageDialog(
                this,
                "HASIL MULTIPLAYER\n\n"
                        + "KAMU: " + result.myScore() + "\n"
                        + result.opponentName() + ": " + result.opponentScore() + "\n\n"
                        + result.verdict(),
                "BATTLE RESULT",
                JOptionPane.INFORMATION_MESSAGE
        );

        stopBattle();
        navigator.showRoomLobby();
    }

    // ==========================================
    // RENDER
    // ==========================================

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        renderer.render(g2, session, getWidth(), getHeight());
        g2.dispose();
    }
}
