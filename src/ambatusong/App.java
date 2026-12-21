package ambatusong;

import ambatusong.network.TcpClient;
import ambatusong.service.AuthService;
import ambatusong.service.RoomService;
import ambatusong.ui.AppFrame;
import javax.swing.SwingUtilities;

/** Titik awal aplikasi: merakit layanan dan jendela utama. */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(App::launch);
    }

    private static void launch() {
        TcpClient tcp = new TcpClient();

        AuthService authService = new AuthService(tcp);
        RoomService roomService = new RoomService(tcp);

        AppFrame frame = new AppFrame(authService, roomService);
        frame.setVisible(true);
        frame.showLogin();
    }
}
