package ambatusong.game.beatmap;

import ambatusong.game.note.Note;
import java.util.List;

public record Beatmap(
        String sourcePath,
        String title,
        int lanes,
        double approachTime,
        String audioPath,
        String backgroundPath,
        List<Note> notes
) {
}
