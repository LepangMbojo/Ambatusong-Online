package ambatusong.audio;

import ambatusong.config.AppConfig;
import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.DataLine;

/**
 * Pemutar efek suara pendek. Tiap efek punya beberapa Clip
 * agar suara yang sama bisa diputar bertumpuk.
 */
public final class SoundEffects {

    private static final int POOL_SIZE = 4;
    private static final Map<Sfx, List<Clip>> pools = new EnumMap<>(Sfx.class);
    private static boolean loaded = false;

    private SoundEffects() {
    }

    /** Memuat semua efek sekali saja; panggilan berikutnya diabaikan. */
    public static synchronized void loadAll() {
        if (loaded) {
            return;
        }

        for (Sfx sfx : Sfx.values()) {
            load(sfx);
        }

        loaded = true;
    }

    private static void load(Sfx sfx) {
        File file = new File(AppConfig.SFX_DIR, sfx.getFileName());

        if (!file.exists()) {
            return;
        }

        try (AudioInputStream ais = AudioSystem.getAudioInputStream(file)) {
            AudioFormat format = ais.getFormat();
            DataLine.Info info = new DataLine.Info(Clip.class, format);

            byte[] audioBytes =
                    new byte[(int) (ais.getFrameLength() * format.getFrameSize())];
            ais.read(audioBytes);

            List<Clip> pool = new ArrayList<>();
            for (int i = 0; i < POOL_SIZE; i++) {
                Clip clip = (Clip) AudioSystem.getLine(info);
                clip.open(format, audioBytes, 0, audioBytes.length);
                pool.add(clip);
            }
            pools.put(sfx, pool);

        } catch (Exception e) {
            System.err.println("Error loading SFX " + sfx + ": " + e.getMessage());
        }
    }

    public static synchronized void play(Sfx sfx) {
        List<Clip> pool = pools.get(sfx);

        if (pool == null) {
            return;
        }

        for (Clip clip : pool) {
            if (!clip.isRunning()) {
                clip.setFramePosition(0);
                clip.start();
                return;
            }
        }

        // Semua sedang diputar: ulang clip pertama.
        Clip clip = pool.get(0);
        clip.stop();
        clip.setFramePosition(0);
        clip.start();
    }
}
