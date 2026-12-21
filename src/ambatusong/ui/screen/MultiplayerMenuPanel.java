package ambatusong.ui.screen;

import ambatusong.config.AppConfig;
import ambatusong.service.RoomService;
import ambatusong.service.ServerRejectedException;
import ambatusong.ui.Navigator;
import ambatusong.ui.common.Async;
import ambatusong.ui.common.BackgroundPanel;
import ambatusong.ui.common.Components;
import ambatusong.ui.common.Theme;
import java.awt.Color;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;

public class MultiplayerMenuPanel extends BackgroundPanel {

    private static final int BUTTON_WIDTH = 300;
    private static final int BUTTON_HEIGHT = 50;

    private final Navigator navigator;
    private final RoomService roomService;

    private final JButton createRoomButton;
    private final JButton joinRoomButton;

    public MultiplayerMenuPanel(Navigator navigator, RoomService roomService) {
        super(null, 130);
        this.navigator = navigator;
        this.roomService = roomService;

        int btnX = (AppConfig.WINDOW_WIDTH - BUTTON_WIDTH) / 2;

        JLabel title = Components.centeredLabel("MULTIPLAYER", Theme.title(42), Color.WHITE);
        title.setBounds(0, 70, AppConfig.WINDOW_WIDTH, 60);
        add(title);

        createRoomButton = Components.menuButton("Create Room", this::createRoom);
        createRoomButton.setBounds(btnX, 190, BUTTON_WIDTH, BUTTON_HEIGHT);
        add(createRoomButton);

        joinRoomButton = Components.menuButton("Join Room", this::joinRoom);
        joinRoomButton.setBounds(btnX, 260, BUTTON_WIDTH, BUTTON_HEIGHT);
        add(joinRoomButton);

        JButton back = Components.menuButton("Kembali", navigator::showMenu);
        back.setBounds(btnX, 350, BUTTON_WIDTH, BUTTON_HEIGHT);
        add(back);
    }

    private void createRoom() {
        setButtonsEnabled(false);

        Async.run(
                roomService::createRoom,
                roomId -> navigator.openRoomLobby(roomId, true),
                e -> showError("Gagal membuat room: ", e),
                () -> setButtonsEnabled(true)
        );
    }

    private void joinRoom() {
        String input = JOptionPane.showInputDialog(this, "Masukkan Room ID:");

        if (input == null || input.trim().isEmpty()) {
            return;
        }

        String roomId = input.trim();
        String error = roomService.validateRoomId(roomId);

        if (error != null) {
            JOptionPane.showMessageDialog(this, error);
            return;
        }

        setButtonsEnabled(false);

        Async.run(
                () -> roomService.joinRoom(roomId),
                joinedId -> navigator.openRoomLobby(joinedId, false),
                e -> showError("Gagal bergabung: ", e),
                () -> setButtonsEnabled(true)
        );
    }

    private void showError(String rejectedPrefix, Exception e) {
        String message = e instanceof ServerRejectedException rejected
                ? rejectedPrefix + rejected.getResponse()
                : "Error: " + e.getMessage();

        JOptionPane.showMessageDialog(this, message);
    }

    private void setButtonsEnabled(boolean enabled) {
        createRoomButton.setEnabled(enabled);
        joinRoomButton.setEnabled(enabled);
    }
}
