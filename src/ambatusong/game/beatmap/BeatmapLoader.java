package ambatusong.game.beatmap;

import ambatusong.game.note.HoldNote;
import ambatusong.game.note.Note;
import ambatusong.game.note.TapNote;
import com.google.gson.Gson;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class BeatmapLoader {

    private static final Gson GSON = new Gson();

    private BeatmapLoader() {
    }

    // baca file json jadi Beatmap, path audio & background dibikin absolut
    public static Beatmap load(String jsonPath) throws IOException {
        File jsonFile = new File(jsonPath);
        BeatmapFile data;

        try (Reader reader = new FileReader(jsonFile, StandardCharsets.UTF_8)) {
            data = GSON.fromJson(reader, BeatmapFile.class);
        }

        if (data == null || data.notes == null) {
            throw new IOException("Beatmap tidak memiliki notes: " + jsonPath);
        }

        File dir = jsonFile.getParentFile();

        return new Beatmap(
                jsonPath,
                data.title,
                data.lanes,
                data.approachTime,
                resolveAudio(dir, data.audioFile),
                resolveBackground(dir, data.background),
                createNotes(data.notes)
        );
    }

    private static String resolveAudio(File dir, String audioFile) {
        if (audioFile == null || audioFile.isEmpty()) {
            return null;
        }
        return new File(dir, audioFile).getAbsolutePath();
    }

    private static String resolveBackground(File dir, String background) {
        if (background == null || background.isEmpty()) {
            return null;
        }

        File bgFile = new File(dir, background);

        if (!bgFile.exists()) {
            System.out.println(
                    "Warning: Background image not found at: "
                            + bgFile.getAbsolutePath()
            );
            return null;
        }

        return bgFile.getAbsolutePath();
    }

    // ubah data note dari json jadi TapNote / HoldNote
    private static List<Note> createNotes(List<BeatmapFile.NoteEntry> entries) {
        List<Note> notes = new ArrayList<>(entries.size());

        for (BeatmapFile.NoteEntry n : entries) {
            if ("hold".equalsIgnoreCase(n.type)) {
                notes.add(new HoldNote(n.lane, n.time, n.length));
            } else {
                notes.add(new TapNote(n.lane, n.time));
            }
        }

        return notes;
    }
}
