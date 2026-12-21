package ambatusong.game.beatmap;

import java.util.List;

/** Struktur JSON beatmap (dibaca oleh Gson; nama field = key JSON). */
class BeatmapFile {

    String title;
    String audioFile;
    String background;
    int lanes = 4;
    double approachTime = 2.0;
    List<NoteEntry> notes;

    static class NoteEntry {
        double time;
        int lane;
        String type;
        double length;
    }
}
