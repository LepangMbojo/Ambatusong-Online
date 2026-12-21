package ambatusong.ui.game;

import ambatusong.game.GameEngine;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

/** Meneruskan tombol keyboard ke GameEngine (single player). */
public class LaneInputHandler extends KeyAdapter {

    private final GameEngine engine;
    private final boolean[] keysHeld;

    public LaneInputHandler(GameEngine engine) {
        this.engine = engine;
        this.keysHeld = new boolean[engine.getLanes()];
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int lane = LaneKeyBindings.laneFor(e.getKeyCode(), keysHeld.length);

        if (lane >= 0) {
            boolean isFirstPress = !keysHeld[lane];
            keysHeld[lane] = true;
            engine.handlePress(lane, isFirstPress);
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int lane = LaneKeyBindings.laneFor(e.getKeyCode(), keysHeld.length);

        if (lane >= 0) {
            keysHeld[lane] = false;
            engine.handleRelease(lane);
        }
    }

    public boolean isLanePressed(int lane) {
        return lane >= 0 && lane < keysHeld.length && keysHeld[lane];
    }
}
