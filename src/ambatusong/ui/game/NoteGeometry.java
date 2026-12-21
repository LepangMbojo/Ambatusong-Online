package ambatusong.ui.game;

import ambatusong.game.note.HoldNote;
import ambatusong.game.note.Note;

public record NoteGeometry(int headY, int tailY, int tailLength) {

    private static final double VISIBLE_AFTER_HIT = 1.0;

    public static boolean isVisible(Note note, double currentTime, double approachTime) {
        if (!note.isActive()) {
            return false;
        }

        if (note instanceof HoldNote) {
            return true;
        }

        double timeDiff = note.getTime() - currentTime;
        return timeDiff <= approachTime && timeDiff >= -VISIBLE_AFTER_HIT;
    }

    public static NoteGeometry of(Note note, double currentTime, int hitY, double speed) {
        int y = (int) (hitY - (note.getTime() - currentTime) * speed);

        if (!(note instanceof HoldNote hold)) {
            return new NoteGeometry(y, y, 0);
        }

        if (hold.isHolding()) {
            double remaining = hold.getEndTime() - currentTime;
            int tailLength = Math.max(0, (int) (remaining * speed));
            return new NoteGeometry(hitY, hitY - tailLength, tailLength);
        }

        int tailLength = (int) (hold.getLength() * speed);
        return new NoteGeometry(y, y - tailLength, tailLength);
    }
}
