package ambatusong.service;

import ambatusong.config.AppConfig;
import ambatusong.model.Session;
import ambatusong.network.Protocol;
import ambatusong.network.TcpClient;
import java.io.IOException;

/** Login / logout. */
public class AuthService {

    private final TcpClient tcp;

    public AuthService(TcpClient tcp) {
        this.tcp = tcp;
    }

    /** @return pesan error untuk ditampilkan, atau null bila input valid. */
    public String validateCredentials(String username, String password) {
        if (username.isEmpty() || password.isEmpty()) {
            return "Username / Password tidak boleh kosong!";
        }

        if (Protocol.containsIllegalChars(username)
                || Protocol.containsIllegalChars(password)) {
            return "Username atau password mengandung karakter yang tidak valid.";
        }

        return null;
    }

    /**
     * Login ke server dan mengisi {@link Session}. Dipanggil di background thread.
     *
     * @return username yang dikembalikan server
     * @throws ServerRejectedException bila server menolak login
     */
    public String login(String username, String password)
            throws IOException, ServerRejectedException {

        tcp.connect(AppConfig.SERVER_HOST, AppConfig.TCP_PORT);

        String response = tcp.sendAndReceive(
                Protocol.message(Protocol.LOGIN, username, password)
        );
        System.out.println("[DEBUG LOGIN] Respons server: [" + response + "]");

        if (!Protocol.is(response, Protocol.LOGIN_SUCCESS)) {
            throw new ServerRejectedException(response);
        }

        String[] parts = Protocol.split(response, 3);

        if (parts.length != 3) {
            throw new IOException("Format respons login tidak valid.");
        }

        int id;
        try {
            id = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            throw new IOException("Format respons login tidak valid.");
        }

        String serverUsername = parts[2];
        Session.login(id, serverUsername, null);
        return serverUsername;
    }

    public void logout() {
        Session.logout();
    }
}
