import java.awt.*;
import java.io.File;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class RegisterPanel extends JPanel {

    private final Main main;
    private final DarkStageTheme.StageTextField usernameField;
    private final DarkStageTheme.StagePasswordField passwordField;
    private final JLabel statusLabel;
    private Image backgroundImage;

    public RegisterPanel(Main main) {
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
        card.setPreferredSize(new Dimension(430, 400));
        card.setBorder(new EmptyBorder(28, 36, 28, 36));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel sub = new JLabel("CREATE PLAYER ACCOUNT", SwingConstants.CENTER);
        sub.setFont(DarkStageTheme.FONT_MONO_SM);
        sub.setForeground(DarkStageTheme.BLUE_TEXT);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        card.add(sub, gbc);

        JLabel title = new JLabel("REGISTER", SwingConstants.CENTER);
        title.setFont(DarkStageTheme.FONT_TITLE);
        title.setForeground(DarkStageTheme.TEXT_MAIN);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 22, 0);
        card.add(title, gbc);

        JLabel uLbl = new JLabel("USERNAME");
        uLbl.setFont(DarkStageTheme.FONT_MONO_SM);
        uLbl.setForeground(DarkStageTheme.TEXT_MUTED);
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 5, 0);
        card.add(uLbl, gbc);

        usernameField = new DarkStageTheme.StageTextField(18);
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 14, 0);
        card.add(usernameField, gbc);

        JLabel pLbl = new JLabel("PASSWORD");
        pLbl.setFont(DarkStageTheme.FONT_MONO_SM);
        pLbl.setForeground(DarkStageTheme.TEXT_MUTED);
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 5, 0);
        card.add(pLbl, gbc);

        passwordField = new DarkStageTheme.StagePasswordField(18);
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 14, 0);
        card.add(passwordField, gbc);

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(DarkStageTheme.FONT_MONO_SM);
        statusLabel.setForeground(DarkStageTheme.AMBER_TEXT);
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 14, 0);
        card.add(statusLabel, gbc);

        JPanel btnPanel = new JPanel(new GridLayout(1, 2, 12, 0));
        btnPanel.setOpaque(false);

        DarkStageTheme.StageButton regBtn = new DarkStageTheme.StageButton("REGISTER");
        regBtn.setPreferredSize(new Dimension(150, 44));
        regBtn.addActionListener(e -> doRegister());

        DarkStageTheme.StageButton backBtn = DarkStageTheme.StageButton.createSecondary("BACK TO LOGIN");
        backBtn.setPreferredSize(new Dimension(150, 44));
        backBtn.addActionListener(e -> {
            statusLabel.setText(" ");
            main.showPanel("LOGIN");
        });

        btnPanel.add(regBtn);
        btnPanel.add(backBtn);

        gbc.gridy = 7;
        gbc.insets = new Insets(4, 0, 0, 0);
        card.add(btnPanel, gbc);

        add(card);
    }

    private void doRegister() {
        String user = usernameField.getText().trim();
        String pass = new String(passwordField.getPassword());

        if (user.isEmpty() || pass.isEmpty()) {
            statusLabel.setForeground(DarkStageTheme.RED_TEXT);
            statusLabel.setText("Isi username & password terlebih dahulu.");
            return;
        }
        if (user.contains("|") || pass.contains("|")) {
            statusLabel.setForeground(DarkStageTheme.RED_TEXT);
            statusLabel.setText("Karakter '|' tidak diizinkan.");
            return;
        }

        statusLabel.setForeground(DarkStageTheme.BLUE_TEXT);
        statusLabel.setText("Mengirim pendaftaran ke server...");

        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                TcpClient client = TcpClient.getInstance();
                client.connect(Session.serverHost, Session.tcpPort);
                return client.sendAndReceive("REGISTER|" + user + "|" + pass);
            }

            @Override
            protected void done() {
                try {
                    String resp = get();
                    if (resp != null && resp.startsWith("REGISTER_SUCCESS")) {
                        statusLabel.setForeground(DarkStageTheme.GREEN_TEXT);
                        statusLabel.setText("Akun berhasil dibuat! Silakan Sign In.");
                    } else {
                        statusLabel.setForeground(DarkStageTheme.AMBER_TEXT);
                        statusLabel.setText("Gunakan akun terdaftar pada database server.");
                    }
                } catch (Exception ex) {
                    statusLabel.setForeground(DarkStageTheme.AMBER_TEXT);
                    statusLabel.setText("Registrasi dikelola langsung di server.");
                }
            }
        };
        worker.execute();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        DarkStageTheme.enableQuality(g2);
        DarkStageTheme.paintStageBackground(g2, getWidth(), getHeight(), backgroundImage, 0.58f);
        g2.dispose();
    }
}
