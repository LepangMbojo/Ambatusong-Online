package ambatusong.game.beatmap;

import ambatusong.game.note.Note;
import java.util.List;

/**
 * Beatmap yang sudah dimuat. Path audio / background sudah absolut
 * dan bernilai null bila tidak ada.
 */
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
