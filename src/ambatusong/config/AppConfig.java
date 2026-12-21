package ambatusong.config;

/**
 * Konfigurasi aplikasi di satu tempat.
 * Alamat server dapat diganti tanpa compile ulang, contoh:
 * java -Dambatusong.host=127.0.0.1 -cp "bin;lib/*" Main
 */
public final class AppConfig {

    private AppConfig() {
    }

    // ===== Window =====
    public static final String WINDOW_TITLE = "AmbaTuSong Rhythm Game";
    public static final int WINDOW_WIDTH = 1000;
    public static final int WINDOW_HEIGHT = 600;

    // ===== Server =====
    public static final String SERVER_HOST =
            System.getProperty("ambatusong.host", "100.101.38.13");
    public static final int TCP_PORT =
            Integer.getInteger("ambatusong.tcpPort", 5000);
    public static final int UDP_PORT =
            Integer.getInteger("ambatusong.udpPort", 5001);

    public static final int TCP_RESPONSE_TIMEOUT_SECONDS = 15;
    public static final int UDP_REGISTER_TIMEOUT_MS = 5000;

    // ===== Resources =====
    public static final String BEATMAP_DIR = "beatmaps";
    public static final String MENU_BACKGROUND = "beatmaps/MainAmba.png";
    public static final String SFX_DIR = "sfx";
}
