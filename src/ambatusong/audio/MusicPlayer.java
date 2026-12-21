package ambatusong.audio;

import java.io.File;
import java.io.FileNotFoundException;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

/** Pemutar lagu beatmap; posisinya dipakai sebagai jam permainan. */
public class MusicPlayer {

    private Clip clip;

    public void load(String path) throws Exception {
        File audioFile = new File(path);

        if (!audioFile.exists()) {
            throw new FileNotFoundException("Audio not found: " + path);
        }

        AudioInputStream ais = AudioSystem.getAudioInputStream(audioFile);
        clip = AudioSystem.getClip();
        clip.open(ais);
    }

    public void play() {
        if (clip != null) {
            clip.setFramePosition(0);
            clip.start();
        }
    }

    public void stop() {
        if (clip != null) {
            clip.stop();
        }
    }

    /** Posisi lagu dalam detik. */
    public double getPosition() {
        return clip == null ? 0 : clip.getMicrosecondPosition() / 1_000_000.0;
    }

    public boolean isPlaying() {
        return clip != null && clip.isRunning();
    }

    public void close() {
        if (clip == null) {
            return;
        }

        if (clip.isRunning()) {
            clip.stop();
        }

        clip.flush();
        clip.close();
    }
}
