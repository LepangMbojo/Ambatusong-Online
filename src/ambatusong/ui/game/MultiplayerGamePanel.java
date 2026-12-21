package ambatusong.ui.game;

import ambatusong.game.multiplayer.BattlePhase;
import ambatusong.game.multiplayer.BattleSession;
import ambatusong.model.Session;
import ambatusong.service.RoomService;
import ambatusong.ui.Navigator;
import ambatusong.ui.ScreenLifecycle;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class MultiplayerGamePanel extends JPanel implements ScreenLifecycle {

    private static final int FRAME_MS = 16;
    private static final long EXIT_CONFIRM_MS = 2000;

    private final Navigator navigator;
    private final BattleSession session;
    private final BattleRenderer renderer = new BattleRenderer();
    private final Timer frameTimer;

    private long exitArmedUntil = 0;

    public MultiplayerGamePanel(Navigator navigator, RoomService roomService) {
        this.navigator = navigator;
        this.session = new BattleSession(roomService, SwingUtilities::invokeLater);

        setLayout(null);
        setBackground(new Color(10, 10, 20));
        setFocusable(true);

        frameTimer = new Timer(FRAME_MS, e -> onFrame());

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                onKeyPressed(e.getKeyCode());
            }

            @Override
            public void keyReleased(KeyEvent e) {
                int lane = laneFor(e.getKeyCode());
                if (lane >= 0) {
                    session.releaseLane(lane);
                }
            }
        });

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                session.releaseAll();
            }
        });
    }

    // dipanggil pas masuk battle dari lobby
    public void startBattle(String beatmapPath, String opponentName) {
        stopBattle();

        try {
            session.start(beatmapPath, Session.getUsername(), opponentName);
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(
                    this,
                    "Gagal memuat beatmap: " + e.getMessage(),
                    "Multiplayer Battle",
                    JOptionPane.ERROR_MESSAGE
            );
            stopBattle();
            navigator.showRoomLobby();
            return;
        }

        frameTimer.start();
        requestFocusInWindow();
    }

    public void stopBattle() {
        frameTimer.stop();
        session.stop();
        exitArmedUntil = 0;
    }

    @Override
    public void onHide() {
        stopBattle();
    }

    // ESC / ENTER buat keluar
    private void onKeyPressed(int keyCode) {
        BattlePhase phase = session.getPhase();

        if (phase.isOver()) {
            if (keyCode == KeyEvent.VK_ENTER || keyCode == KeyEvent.VK_ESCAPE) {
                backToLobby();
            }
            return;
        }

        if (keyCode == KeyEvent.VK_ESCAPE) {
            requestExit(phase);
            return;
        }

        int lane = laneFor(keyCode);
        if (lane >= 0) {
            session.pressLane(lane);
        }
    }

    private void requestExit(BattlePhase phase) {
        long now = System.currentTimeMillis();

        // pas lagi main ESC harus 2x
        if (phase.isLive() && now >= exitArmedUntil) {
            exitArmedUntil = now + EXIT_CONFIRM_MS;
            return;
        }

        session.forfeit();
        backToLobby();
    }

    private void backToLobby() {
        stopBattle();
        navigator.showRoomLobby();
    }

    private int laneFor(int keyCode) {
        int lanes = session.getPlayer() != null
                ? session.getPlayer().getLanes()
                : BattleSession.MAX_LANES;
        return LaneKeyBindings.laneFor(keyCode, lanes);
    }

    private void onFrame() {
        session.tick();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        boolean exitArmed = System.currentTimeMillis() < exitArmedUntil;
        renderer.render(g2, session, getWidth(), getHeight(), exitArmed);
        g2.dispose();
    }
}
