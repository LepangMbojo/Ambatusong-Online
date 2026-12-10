import java.awt.*;
import java.io.File;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class MenuPanel extends JPanel {

    private final Main main;
    private final JLabel userBadgeLabel;
    private final DarkStageTheme.StageButton keybindBtn;
    private Image backgroundImage;

    public MenuPanel(Main main) {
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
        card.setPreferredSize(new Dimension(480, 460));
        card.setBorder(new EmptyBorder(30, 42, 30, 42));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel subtitle = new JLabel("DARK STAGE RHYTHM EDITION", SwingConstants.CENTER);
        subtitle.setFont(DarkStageTheme.FONT_MONO_SM);
        subtitle.setForeground(DarkStageTheme.BLUE_TEXT);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        card.add(subtitle, gbc);

        JLabel title = new JLabel("MAIN STAGE", SwingConstants.CENTER);
        title.setFont(DarkStageTheme.FONT_TITLE);
        title.setForeground(DarkStageTheme.TEXT_MAIN);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        card.add(title, gbc);

        userBadgeLabel = new JLabel("", SwingConstants.CENTER);
        userBadgeLabel.setFont(DarkStageTheme.FONT_MONO_SM);
        userBadgeLabel.setForeground(DarkStageTheme.TEXT_MUTED);
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 26, 0);
        card.add(userBadgeLabel, gbc);

        DarkStageTheme.StageButton soloBtn = new DarkStageTheme.StageButton("SOLO STAGE  //  SINGLE PLAYER");
        soloBtn.setPreferredSize(new Dimension(360, 50));
        soloBtn.addActionListener(e -> main.goToSongSelect());
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 12, 0);
        card.add(soloBtn, gbc);

        DarkStageTheme.StageButton multiBtn = new DarkStageTheme.StageButton(
                "1V1 GUITAR BATTLE  //  ONLINE",
                DarkStageTheme.RED_BTN,
                DarkStageTheme.RED_BTN_HOVER,
                DarkStageTheme.RED_BORDER,
                DarkStageTheme.TEXT_MAIN
        );
        multiBtn.setPreferredSize(new Dimension(360, 50));
        multiBtn.addActionListener(e -> main.showPanel("MULTIPLAYER_MENU"));
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 12, 0);
        card.add(multiBtn, gbc);

        keybindBtn = DarkStageTheme.StageButton.createSecondary("");
        keybindBtn.setFont(DarkStageTheme.FONT_MONO_SM);
        keybindBtn.setPreferredSize(new Dimension(360, 44));
        keybindBtn.addActionListener(e -> {
            Session.cycleKeyPreset();
            refreshState();
        });
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 18, 0);
        card.add(keybindBtn, gbc);

        DarkStageTheme.StageButton logoutBtn = DarkStageTheme.StageButton.createSecondary("LOGOUT & DISCONNECT");
        logoutBtn.setPreferredSize(new Dimension(360, 42));
        logoutBtn.addActionListener(e -> {
            Session.logout();
            main.showPanel("LOGIN");
        });
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(logoutBtn, gbc);

        add(card);
        refreshState();
    }

    public void refreshState() {
        userBadgeLabel.setText("● PLAYER: " + Session.username + "   |   HOST: " + Session.serverHost);
        keybindBtn.setText("FRET KEYS:  " + Session.getKeyPresetSummary() + "   [CLICK TO CHANGE]");
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        DarkStageTheme.enableQuality(g2);
        DarkStageTheme.paintStageBackground(g2, getWidth(), getHeight(), backgroundImage, 0.62f);
        g2.dispose();
    }
}
