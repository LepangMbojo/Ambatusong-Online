import java.awt.event.KeyEvent;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

public class Session {

    public static String username = "Player1";
    public static int userId = -1;
    public static String token = null;

    public static String currentSongTitle = "";

    public static String serverHost = "100.101.38.13";
    public static int tcpPort = 5000;
    public static int udpPort = 5001;

    public static String currentRoomCode = "";
    public static boolean isRoomHost = false;
    public static volatile String opponentUsername = "";
    private static volatile UdpClient sharedUdpClient = null;

    public static final int PRESET_SDJK = 0;
    public static final int PRESET_DFJK = 1;
    public static final int PRESET_1234 = 2;
    private static int keyPreset = PRESET_SDJK;

    private static final String CONFIG_FILE = ".ambatusong.properties";

    static {
        loadPreferences();
    }

    public static void login(int id, String user, String authToken) {
        userId = id;
        username = user;
        token = authToken;
    }

    public static void logout() {
        closeSharedUdpClient();
        TcpClient.getInstance().disconnect();
        userId = -1;
        username = "Player1";
        token = null;
        currentRoomCode = "";
        opponentUsername = "";
        isRoomHost = false;
    }

    public static boolean isLoggedIn() {
        return userId != -1;
    }

    public static synchronized void setServerHost(String host) {
        if (host != null && !host.trim().isEmpty()) {
            serverHost = host.trim();
            savePreferences();
        }
    }

    public static synchronized UdpClient getSharedUdpClient() {
        return sharedUdpClient;
    }

    public static synchronized void setSharedUdpClient(UdpClient client) {
        if (sharedUdpClient != null && sharedUdpClient != client) {
            sharedUdpClient.disconnect();
        }
        sharedUdpClient = client;
    }

    public static synchronized void closeSharedUdpClient() {
        if (sharedUdpClient != null) {
            sharedUdpClient.disconnect();
            sharedUdpClient = null;
        }
    }

    public static int getKeyPreset() {
        return keyPreset;
    }

    public static void cycleKeyPreset() {
        keyPreset = (keyPreset + 1) % 3;
        savePreferences();
    }

    public static String getKeyPresetSummary() {
        switch (keyPreset) {
            case PRESET_DFJK:
                return "D  F  J  K  (+L)";
            case PRESET_1234:
                return "1  2  3  4  (+5)";
            case PRESET_SDJK:
            default:
                return "S  D  J  K  (+L)";
        }
    }

    public static int[] getKeyCodes(int lanes) {
        int[] base;
        switch (keyPreset) {
            case PRESET_DFJK:
                base = new int[]{
                    KeyEvent.VK_D, KeyEvent.VK_F, KeyEvent.VK_J, KeyEvent.VK_K, KeyEvent.VK_L
                };
                break;
            case PRESET_1234:
                base = new int[]{
                    KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4, KeyEvent.VK_5
                };
                break;
            case PRESET_SDJK:
            default:
                base = new int[]{
                    KeyEvent.VK_S, KeyEvent.VK_D, KeyEvent.VK_J, KeyEvent.VK_K, KeyEvent.VK_L
                };
                break;
        }
        int count = Math.max(1, Math.min(lanes, base.length));
        int[] res = new int[count];
        System.arraycopy(base, 0, res, 0, count);
        return res;
    }

    public static String[] getKeyLabels(int lanes) {
        String[] base;
        switch (keyPreset) {
            case PRESET_DFJK:
                base = new String[]{"D", "F", "J", "K", "L"};
                break;
            case PRESET_1234:
                base = new String[]{"1", "2", "3", "4", "5"};
                break;
            case PRESET_SDJK:
            default:
                base = new String[]{"S", "D", "J", "K", "L"};
                break;
        }
        int count = Math.max(1, Math.min(lanes, base.length));
        String[] res = new String[count];
        System.arraycopy(base, 0, res, 0, count);
        return res;
    }

    private static void loadPreferences() {
        File f = new File(CONFIG_FILE);
        if (!f.exists()) {
            return;
        }
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream(f)) {
            props.load(fis);
            String savedHost = props.getProperty("serverHost");
            if (savedHost != null && !savedHost.trim().isEmpty()) {
                serverHost = savedHost.trim();
            }
            String savedPreset = props.getProperty("keyPreset");
            if (savedPreset != null) {
                int p = Integer.parseInt(savedPreset.trim());
                if (p >= 0 && p <= 2) {
                    keyPreset = p;
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void savePreferences() {
        Properties props = new Properties();
        props.setProperty("serverHost", serverHost);
        props.setProperty("keyPreset", String.valueOf(keyPreset));
        try (FileOutputStream fos = new FileOutputStream(CONFIG_FILE)) {
            props.store(fos, "AmbaTuSong Client Settings");
        } catch (Exception ignored) {
        }
    }
}
