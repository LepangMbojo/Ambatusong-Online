package ambatusong.ui.screen;

import ambatusong.ui.Navigator;
import ambatusong.ui.common.Components;
import ambatusong.ui.common.CredentialsFormPanel;
import ambatusong.ui.common.Theme;
import java.awt.Color;
import javax.swing.JOptionPane;

public class RegisterPanel extends CredentialsFormPanel {

    public RegisterPanel(Navigator navigator) {
        super("REGISTER", Color.ORANGE);

        setButtons(
                Components.formButton("Daftar", Theme.BLUE, this::doRegister),
                Components.formButton("Kembali", Theme.RED, navigator::showLogin)
        );
    }

    private void doRegister() {
        JOptionPane.showMessageDialog(
                this,
                "Fitur registrasi belum tersedia pada backend saat ini.\n"
                        + "Silakan gunakan akun yang sudah terdaftar.",
                "Registrasi Belum Tersedia",
                JOptionPane.INFORMATION_MESSAGE
        );
    }
}
