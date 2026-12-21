package ambatusong.game.beatmap;

import java.util.List;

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
