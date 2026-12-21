package ambatusong.game.beatmap;

import ambatusong.config.AppConfig;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Akses ke daftar file beatmap di folder beatmaps. */
public final class BeatmapRepository {

    private static final String EXTENSION = ".json";

    private BeatmapRepository() {
    }

    public static List<File> listBeatmaps() {
        List<File> result = new ArrayList<>();
        File[] files = new File(AppConfig.BEATMAP_DIR)
                .listFiles((dir, name) -> name.endsWith(EXTENSION));

        if (files != null) {
            result.addAll(List.of(files));
        }

        return result;
    }

    /** Nama untuk ditampilkan: nama file tanpa ".json". */
    public static String displayName(File beatmap) {
        return beatmap.getName().replace(EXTENSION, "");
    }

    /** Mencari beatmap berdasarkan nama file (dari server). */
    public static File resolve(String fileName) {
        return new File(AppConfig.BEATMAP_DIR, fileName);
    }
}
