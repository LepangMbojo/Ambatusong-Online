package ambatusong.ui.screen;

import ambatusong.game.beatmap.BeatmapRepository;
import ambatusong.service.RoomService;
import ambatusong.ui.Navigator;
import ambatusong.ui.ScreenLifecycle;
import ambatusong.ui.common.Components;
import ambatusong.ui.common.Theme;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;

public class SongSelectPanel extends JPanel implements ScreenLifecycle {

    private final Navigator navigator;
    private final RoomService roomService;

    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private final JList<String> songList = new JList<>(listModel);
    private final List<File> beatmapFiles = new ArrayList<>();

    private boolean multiplayerMode = false;

    public SongSelectPanel(Navigator navigator, RoomService roomService) {
        this.navigator = navigator;
        this.roomService = roomService;

        setLayout(new BorderLayout());
        setBackground(Theme.DARK_BACKGROUND);

        add(createTitle(), BorderLayout.NORTH);
        add(createSongList(), BorderLayout.CENTER);
        add(createButtons(), BorderLayout.SOUTH);
    }

    // ==========================================
    // LAYOUT
    // ==========================================

    private JLabel createTitle() {
        JLabel title = Components.centeredLabel("SELECT SONG", Theme.title(48), Color.CYAN);
        title.setBorder(new EmptyBorder(30, 0, 30, 0));
        return title;
    }

    private JScrollPane createSongList() {
        songList.setFont(Theme.plain(24));
        songList.setBackground(new Color(30, 30, 40));
        songList.setForeground(Color.WHITE);
        songList.setSelectionBackground(new Color(255, 215, 0));
        songList.setSelectionForeground(Color.BLACK);
        songList.setFixedCellHeight(50);

        // Klik dua kali untuk main.
        songList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    playSelectedSong();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(songList);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(Theme.DARK_BACKGROUND);
        return scrollPane;
    }

    private JPanel createButtons() {
        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(20, 0, 20, 0));

        JButton back = Components.coloredButton("BACK", Theme.RED, 20, this::goBack);
        JButton play = Components.coloredButton("PLAY", Theme.GREEN, 20, this::playSelectedSong);

        bottom.add(back);
        bottom.add(play);
        return bottom;
    }

    // ==========================================
    // BEHAVIOUR
    // ==========================================

    public void setMultiplayerMode(boolean mode) {
        multiplayerMode = mode;
    }

    @Override
    public void onShow() {
        refreshBeatmaps();
    }

    private void refreshBeatmaps() {
        listModel.clear();
        beatmapFiles.clear();

        for (File file : BeatmapRepository.listBeatmaps()) {
            beatmapFiles.add(file);
            listModel.addElement(BeatmapRepository.displayName(file));
        }

        if (!listModel.isEmpty()) {
            songList.setSelectedIndex(0);
        }

        // Fokus ke list agar keyboard langsung bisa dipakai.
        songList.requestFocusInWindow();
    }

    private void goBack() {
        if (multiplayerMode) {
            multiplayerMode = false;
            navigator.showRoomLobby();
        } else {
            navigator.showMenu();
        }
    }

    private void playSelectedSong() {
        int index = songList.getSelectedIndex();

        if (index < 0 || index >= beatmapFiles.size()) {
            JOptionPane.showMessageDialog(this, "Pilih lagu dulu!");
            return;
        }

        String path = beatmapFiles.get(index).getPath();
        System.out.println("Memainkan: " + path);

        if (!multiplayerMode) {
            navigator.playSinglePlayer(path);
            return;
        }

        // Multiplayer: minta server memulai lagu untuk semua pemain.
        multiplayerMode = false;

        if (!roomService.sendStartGame(path)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Gagal mengirim perintah START_GAME.",
                    "Gagal Memulai Battle",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }
}
