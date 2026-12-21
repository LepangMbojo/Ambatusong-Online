package ambatusong.ui.screen;

import ambatusong.game.Grade;
import ambatusong.model.Session;
import ambatusong.ui.Navigator;
import ambatusong.ui.common.Components;
import ambatusong.ui.common.Theme;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class ResultPanel extends JPanel {

    private final JLabel userLabel;
    private final JLabel scoreLabel;
    private final JLabel comboLabel;
    private final JLabel gradeLabel;

    /** Beatmap terakhir, untuk tombol Retry. */
    private String lastBeatmapPath;

    public ResultPanel(Navigator navigator) {
        setLayout(new GridBagLayout());
        setBackground(Theme.DARK_BACKGROUND);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;

        gbc.gridy = 0;
        add(Components.centeredLabel("YOU BASING!", Theme.bold(40), Color.CYAN), gbc);

        gradeLabel = Components.centeredLabel("S", new Font("Serif", Font.BOLD, 100), Color.YELLOW);
        gbc.gridy = 1;
        add(gradeLabel, gbc);

        userLabel = Components.centeredLabel("Player: -", Theme.plain(20), Color.WHITE);
        gbc.gridy = 2;
        add(userLabel, gbc);

        scoreLabel = Components.centeredLabel("Score: 0", Theme.bold(30), Color.WHITE);
        gbc.gridy = 3;
        add(scoreLabel, gbc);

        comboLabel = Components.centeredLabel("Max Combo: 0", Theme.plain(20), Color.LIGHT_GRAY);
        gbc.gridy = 4;
        add(comboLabel, gbc);

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);

        JButton retry = Components.coloredButton("Retry", Color.DARK_GRAY, 16,
                () -> navigator.playSinglePlayer(lastBeatmapPath));
        JButton menu = Components.coloredButton("Back to Menu", Color.DARK_GRAY, 16,
                navigator::showSongSelect);

        buttons.add(retry);
        buttons.add(menu);

        gbc.gridy = 5;
        gbc.insets = new Insets(30, 10, 10, 10);
        add(buttons, gbc);
    }

    public void showResult(int score, int combo, String beatmapPath) {
        lastBeatmapPath = beatmapPath;

        userLabel.setText("Player: " + Session.getUsername());
        scoreLabel.setText("Score: " + score);
        comboLabel.setText("Combo: " + combo);
        gradeLabel.setText(Grade.fromScore(score).name());
    }
}
