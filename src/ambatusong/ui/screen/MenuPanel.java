package ambatusong.ui.screen;

import ambatusong.config.AppConfig;
import ambatusong.service.AuthService;
import ambatusong.ui.Navigator;
import ambatusong.ui.ScreenLifecycle;
import ambatusong.ui.common.BackgroundPanel;
import ambatusong.ui.common.Components;
import ambatusong.ui.common.Theme;
import java.awt.Color;
import javax.swing.JButton;
import javax.swing.JLabel;

public class MenuPanel extends BackgroundPanel implements ScreenLifecycle {

    private static final int BUTTON_WIDTH = 300;
    private static final int BUTTON_HEIGHT = 50;

    public MenuPanel(Navigator navigator, AuthService authService) {
        super(null, 100);

        int btnX = (AppConfig.WINDOW_WIDTH - BUTTON_WIDTH) / 2;

        JLabel title = Components.centeredLabel("MAIN MENU", Theme.title(48), Color.WHITE);
        title.setBounds(0, 50, AppConfig.WINDOW_WIDTH, 60);
        add(title);

        JButton singlePlayer = Components.menuButton("Single Player", navigator::showSongSelect);
        singlePlayer.setBounds(btnX, 160, BUTTON_WIDTH, BUTTON_HEIGHT);
        add(singlePlayer);

        JButton multiplayer = Components.menuButton("Multiplayer", navigator::showMultiplayerMenu);
        multiplayer.setBounds(btnX, 230, BUTTON_WIDTH, BUTTON_HEIGHT);
        add(multiplayer);

        JButton logout = Components.menuButton("Logout", () -> {
            authService.logout();
            navigator.showLogin();
        });
        logout.setBackground(Theme.LIGHT_RED);
        logout.setBounds(btnX, 310, BUTTON_WIDTH, BUTTON_HEIGHT);
        add(logout);
    }

    @Override
    public void onShow() {
        requestFocusInWindow();
    }
}
