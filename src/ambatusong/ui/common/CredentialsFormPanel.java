package ambatusong.ui.common;

import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/** Form username + password dengan baris tombol; dipakai Login dan Register. */
public class CredentialsFormPanel extends BackgroundPanel {

    private final JTextField usernameField = new JTextField(15);
    private final JPasswordField passwordField = new JPasswordField(15);
    private final JPanel buttonRow = new JPanel(new GridLayout(1, 2, 10, 0));

    protected CredentialsFormPanel(String title, Color titleColor) {
        super(new GridBagLayout(), 150);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        add(Components.centeredLabel(title, Theme.title(40), titleColor), gbc);

        gbc.gridwidth = 1;
        addField("Username:", usernameField, 1, gbc);
        addField("Password:", passwordField, 2, gbc);

        buttonRow.setOpaque(false);
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(30, 10, 10, 10);
        add(buttonRow, gbc);
    }

    private void addField(String labelText, JTextField field, int row,
                          GridBagConstraints gbc) {
        JLabel label = Components.label(labelText, Theme.bold(16), Color.WHITE);
        gbc.gridx = 0;
        gbc.gridy = row;
        add(label, gbc);

        field.setFont(Theme.plain(16));
        gbc.gridx = 1;
        add(field, gbc);
    }

    /** Mengisi baris tombol di bawah form, urut dari kiri. */
    protected void setButtons(JButton... buttons) {
        buttonRow.removeAll();
        for (JButton button : buttons) {
            buttonRow.add(button);
        }
    }

    protected String getUsername() {
        return usernameField.getText().trim();
    }

    protected String getPassword() {
        return new String(passwordField.getPassword());
    }
}
