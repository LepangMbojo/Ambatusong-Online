package ambatusong.ui.screen;

import ambatusong.service.AuthService;
import ambatusong.service.ServerRejectedException;
import ambatusong.ui.Navigator;
import ambatusong.ui.common.Async;
import ambatusong.ui.common.Components;
import ambatusong.ui.common.CredentialsFormPanel;
import ambatusong.ui.common.Theme;
import java.awt.Color;
import javax.swing.JOptionPane;

public class LoginPanel extends CredentialsFormPanel {

    private final Navigator navigator;
    private final AuthService authService;

    public LoginPanel(Navigator navigator, AuthService authService) {
        super("LOGIN", Color.CYAN);
        this.navigator = navigator;
        this.authService = authService;

        setButtons(
                Components.formButton("Login", Theme.GREEN, this::doLogin),
                Components.formButton("Register", Theme.BLUE, navigator::showRegister)
        );
    }

    private void doLogin() {
        String user = getUsername();
        String pass = getPassword();

        String error = authService.validateCredentials(user, pass);
        if (error != null) {
            JOptionPane.showMessageDialog(this, error);
            return;
        }

        Async.run(
                () -> authService.login(user, pass),
                this::onLoginSuccess,
                this::onLoginFailed
        );
    }

    private void onLoginSuccess(String username) {
        JOptionPane.showMessageDialog(
                this,
                "Login berhasil! Selamat bermain, " + username
        );
        navigator.showMenu();
    }

    private void onLoginFailed(Exception e) {
        String message = e instanceof ServerRejectedException rejected
                ? "Login gagal: " + rejected.getResponse()
                : "Gagal terhubung ke server: " + e.getMessage();

        JOptionPane.showMessageDialog(this, message);
    }
}
