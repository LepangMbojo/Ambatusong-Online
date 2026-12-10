import java.awt.*;
import java.io.File;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class LoginPanel extends JPanel {

    private final Main main;
    private final DarkStageTheme.StageTextField serverField;
    private final DarkStageTheme.StageTextField usernameField;
    private final DarkStageTheme.StagePasswordField passwordField;
    private final DarkStageTheme.StageButton loginBtn;
    private final DarkStageTheme.StageButton registerBtn;
    private final JLabel statusLabel;
    private Image backgroundImage;

    public LoginPanel(Main main) {
        this.main = main;
        setLayout(new GridBagLayout());
        setBackground(DarkStageTheme.BG_BOT);
        backgroundImage = DarkStageTheme.getDuelStageArt();

        JPanel card = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                DarkStageTheme.enableQuality(g2);
                DarkStageTheme.drawPlaque(
                        g2, 0, 0, getWidth() - 5, getHeight() - 5, 12,
                        DarkStageTheme.CARD_BG, DarkStageTheme.CARD_BORDER, true
                );
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setPreferredSize(new Dimension(440, 470));
        card.setBorder(new EmptyBorder(28, 36, 28, 36));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel tag = new JLabel("ONLINE RHYTHM BATTLE", SwingConstants.CENTER);
        tag.setFont(DarkStageTheme.FONT_MONO_SM);
        tag.setForeground(DarkStageTheme.BLUE_TEXT);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        card.add(tag, gbc);

        JLabel title = new JLabel("AMBATUSONG", SwingConstants.CENTER);
        title.setFont(DarkStageTheme.FONT_TITLE);
        title.setForeground(DarkStageTheme.TEXT_MAIN);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 22, 0);
        card.add(title, gbc);

        card.add(createFieldLabel("SERVER HOST / IP (TCP 5000 • UDP 5001)"), constraintsAt(gbc, 2, new Insets(0, 0, 5, 0)));
        serverField = new DarkStageTheme.StageTextField(20);
        serverField.setText(Session.serverHost);
        serverField.setFont(DarkStageTheme.FONT_MONO_MD);
        card.add(serverField, constraintsAt(gbc, 3, new Insets(0, 0, 14, 0)));

        card.add(createFieldLabel("USERNAME"), constraintsAt(gbc, 4, new Insets(0, 0, 5, 0)));
        usernameField = new DarkStageTheme.StageTextField(20);
        card.add(usernameField, constraintsAt(gbc, 5, new Insets(0, 0, 14, 0)));

        card.add(createFieldLabel("PASSWORD"), constraintsAt(gbc, 6, new Insets(0, 0, 5, 0)));
        passwordField = new DarkStageTheme.StagePasswordField(20);
        passwordField.addActionListener(e -> doLogin());
        usernameField.addActionListener(e -> passwordField.requestFocusInWindow());
        card.add(passwordField, constraintsAt(gbc, 7, new Insets(0, 0, 14, 0)));

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(DarkStageTheme.FONT_MONO_SM);
        statusLabel.setForeground(DarkStageTheme.TEXT_MUTED);
        card.add(statusLabel, constraintsAt(gbc, 8, new Insets(0, 0, 14, 0)));

        JPanel btnRow = new JPanel(new GridLayout(1, 2, 12, 0));
        btnRow.setOpaque(false);

        loginBtn = new DarkStageTheme.StageButton("SIGN IN");
        loginBtn.setPreferredSize(new Dimension(160, 44));
        loginBtn.addActionListener(e -> doLogin());

        registerBtn = DarkStageTheme.StageButton.createSecondary("REGISTER");
        registerBtn.setPreferredSize(new Dimension(160, 44));
        registerBtn.addActionListener(e -> main.showPanel("REGISTER"));

        btnRow.add(loginBtn);
        btnRow.add(registerBtn);
        card.add(btnRow, constraintsAt(gbc, 9, new Insets(2, 0, 0, 0)));

        add(card);
    }

    private JLabel createFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(DarkStageTheme.FONT_MONO_SM);
        lbl.setForeground(DarkStageTheme.TEXT_MUTED);
        return lbl;
    }

    private GridBagConstraints constraintsAt(GridBagConstraints base, int y, Insets insets) {
        GridBagConstraints c = (GridBagConstraints) base.clone();
        c.gridy = y;
        c.insets = insets;
        return c;
    }

    public void refreshFields() {
        serverField.setText(Session.serverHost);
        passwordField.setText("");
        statusLabel.setText(" ");
        setControlsEnabled(true);
    }

    private void setControlsEnabled(boolean enabled) {
        loginBtn.setEnabled(enabled);
        registerBtn.setEnabled(enabled);
        usernameField.setEnabled(enabled);
        passwordField.setEnabled(enabled);
        serverField.setEnabled(enabled);
    }

    private void showStatus(String msg, Color color) {
        statusLabel.setForeground(color);
        statusLabel.setText(msg);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        DarkStageTheme.enableQuality(g2);
        DarkStageTheme.paintStageBackground(g2, getWidth(), getHeight(), backgroundImage, 0.58f);
        g2.dispose();
    }

    private void doLogin() {
        String host = serverField.getText().trim();
        String user = usernameField.getText().trim();
        String pass = new String(passwordField.getPassword());

        if (host.isEmpty()) {
            showStatus("Server IP tidak boleh kosong.", DarkStageTheme.RED_TEXT);
            return;
        }
        if (user.isEmpty() || pass.isEmpty()) {
            showStatus("Username dan Password wajib diisi.", DarkStageTheme.RED_TEXT);
            return;
        }
        if (user.contains("|") || pass.contains("|") || user.contains("\n") || pass.contains("\n")) {
            showStatus("Karakter '|' tidak diizinkan.", DarkStageTheme.RED_TEXT);
            return;
        }

        Session.setServerHost(host);
        setControlsEnabled(false);
        showStatus("Menghubungkan ke " + Session.serverHost + ":" + Session.tcpPort + "...", DarkStageTheme.BLUE_TEXT);

        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                TcpClient client = TcpClient.getInstance();
                client.connect(Session.serverHost, Session.tcpPort);
                return client.sendAndReceive("LOGIN|" + user + "|" + pass);
            }

            @Override
            protected void done() {
                setControlsEnabled(true);
                try {
                    String response = get();
                    System.out.println("[DEBUG LOGIN] Respons server: [" + response + "]");

                    if (response != null && response.startsWith("LOGIN_SUCCESS|")) {
                        String[] parts = response.split("\\|", 3);
                        if (parts.length != 3) {
                            throw new Exception("Format respons server tidak dikenali.");
                        }
                        int id = Integer.parseInt(parts[1].trim());
                        String username = parts[2].trim();
                        Session.login(id, username, null);
                        showStatus("Login berhasil.", DarkStageTheme.GREEN_TEXT);
                        main.onLoginSuccess(username);
                    } else {
                        String detail = response != null ? response.replace("LOGIN_FAILED|", "") : "Unknown";
                        showStatus("Login gagal: " + detail, DarkStageTheme.RED_TEXT);
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    showStatus("Gagal terhubung: " + cause.getMessage(), DarkStageTheme.RED_TEXT);
                }
            }
        };

        worker.execute();
    }
}
