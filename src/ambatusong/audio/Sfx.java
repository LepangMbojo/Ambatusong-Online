package ambatusong.audio;

/** Daftar efek suara dan file-nya di folder sfx. */
public enum Sfx {
    HIT_NORMAL("soft-hitnormal.wav"),
    HIT_CLAP("soft-hitclap.wav"),
    HOLD_FINISH("soft-hitfinish.wav"),
    MISS("combobreak.wav"),
    INTRO("ambatukams.wav");

    private final String fileName;

    Sfx(String fileName) {
        this.fileName = fileName;
    }

    public String getFileName() {
        return fileName;
    }
}
