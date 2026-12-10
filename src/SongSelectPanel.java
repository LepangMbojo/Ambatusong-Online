import com.google.gson.Gson;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class SongSelectPanel extends JPanel {

    public static class SongEntry {
        public final File file;
        public final int trackNumber;
        public final String displayTitle;
        public final String artist;
        public final String difficulty;
        public final int lanes;
        public final int totalNotes;
        public final int holdNotes;
        public final double durationSec;
        public final String backgroundPath;

        public SongEntry(
                File file,
                int trackNumber,
                String displayTitle,
                String artist,
                String difficulty,
                int lanes,
                int totalNotes,
                int holdNotes,
                double durationSec,
                String backgroundPath) {
            this.file = file;
            this.trackNumber = trackNumber;
            this.displayTitle = displayTitle;
            this.artist = artist;
            this.difficulty = difficulty;
            this.lanes = lanes;
            this.totalNotes = totalNotes;
            this.holdNotes = holdNotes;
            this.durationSec = durationSec;
            this.backgroundPath = backgroundPath;
        }
    }

    private final Main main;
    private final DefaultListModel<SongEntry> listModel = new DefaultListModel<>();
    private final JList<SongEntry> songList;
    private final RecordPreviewPanel previewPanel;
    private final JLabel modeBadgeLabel;
    private final JLabel statusHintLabel;
    private final DarkStageTheme.StageButton playBtn;
    private final DarkStageTheme.StageButton backBtn;

    private boolean multiplayerMode = false;
    private boolean awaitingMultiplayerStart = false;

    public SongSelectPanel(Main main) {
        this.main = main;
        setLayout(new BorderLayout(0, 0));
        setBackground(DarkStageTheme.BG_BOT);

        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setOpaque(false);
        topBar.setBorder(new EmptyBorder(20, 28, 12, 28));

        backBtn = DarkStageTheme.StageButton.createSecondary("← BACK");
        backBtn.setPreferredSize(new Dimension(155, 40));
        backBtn.addActionListener(e -> handleBack());
        topBar.add(backBtn, BorderLayout.WEST);

        JLabel title = new JLabel("SETLIST  //  PILIH LAGU", SwingConstants.CENTER);
        title.setFont(DarkStageTheme.FONT_SUBTITLE);
        title.setForeground(DarkStageTheme.TEXT_MAIN);
        topBar.add(title, BorderLayout.CENTER);

        modeBadgeLabel = new JLabel("SOLO STAGE", SwingConstants.RIGHT);
        modeBadgeLabel.setFont(DarkStageTheme.FONT_MONO_SM);
        modeBadgeLabel.setForeground(DarkStageTheme.BLUE_TEXT);
        modeBadgeLabel.setPreferredSize(new Dimension(180, 40));
        topBar.add(modeBadgeLabel, BorderLayout.EAST);

        add(topBar, BorderLayout.NORTH);

        JPanel contentGrid = new JPanel(new GridBagLayout());
        contentGrid.setOpaque(false);
        contentGrid.setBorder(new EmptyBorder(6, 28, 24, 28));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        songList = new JList<>(listModel);
        songList.setOpaque(false);
        songList.setBackground(new Color(0, 0, 0, 0));
        songList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        songList.setFixedCellHeight(72);
        songList.setCellRenderer(new SetlistCellRenderer());

        songList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateSelectedSongPreview();
            }
        });

        songList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    playSelectedSong();
                }
            }
        });

        songList.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    playSelectedSong();
                } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    handleBack();
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(songList);
        DarkStageTheme.styleScrollPane(scrollPane);

        gbc.gridx = 0;
        gbc.weightx = 0.57;
        gbc.insets = new Insets(0, 0, 0, 22);
        contentGrid.add(scrollPane, gbc);

        JPanel rightCol = new JPanel(new BorderLayout(0, 12));
        rightCol.setOpaque(false);

        previewPanel = new RecordPreviewPanel();
        rightCol.add(previewPanel, BorderLayout.CENTER);

        JPanel actionBox = new JPanel(new BorderLayout(0, 6));
        actionBox.setOpaque(false);

        statusHintLabel = new JLabel("Double-click atau tekan ENTER untuk mulai", SwingConstants.CENTER);
        statusHintLabel.setFont(DarkStageTheme.FONT_MONO_SM);
        statusHintLabel.setForeground(DarkStageTheme.TEXT_MUTED);

        playBtn = new DarkStageTheme.StageButton("PLAY TRACK ▶");
        playBtn.setPreferredSize(new Dimension(260, 50));
        playBtn.addActionListener(e -> playSelectedSong());

        actionBox.add(statusHintLabel, BorderLayout.NORTH);
        actionBox.add(playBtn, BorderLayout.SOUTH);
        rightCol.add(actionBox, BorderLayout.SOUTH);

        gbc.gridx = 1;
        gbc.weightx = 0.43;
        gbc.insets = new Insets(0, 0, 0, 0);
        contentGrid.add(rightCol, gbc);

        add(contentGrid, BorderLayout.CENTER);
    }

    private void handleBack() {
        awaitingMultiplayerStart = false;
        if (multiplayerMode) {
            multiplayerMode = false;
            main.showPanel("ROOM_LOBBY");
        } else {
            main.showPanel("MENU");
        }
    }

    public void setMultiplayerMode(boolean mode) {
        this.multiplayerMode = mode;
        this.awaitingMultiplayerStart = false;
        updateModeChrome();
    }

    public void resetMultiplayerLock() {
        this.awaitingMultiplayerStart = false;
        updateModeChrome();
        updateSelectedSongPreview();
    }

    public void onMultiplayerStartFailed(String reason) {
        this.awaitingMultiplayerStart = false;
        playBtn.setEnabled(true);
        statusHintLabel.setForeground(DarkStageTheme.RED_TEXT);
        statusHintLabel.setText(reason);
        updateSelectedSongPreview();
    }

    private void updateModeChrome() {
        if (multiplayerMode) {
            modeBadgeLabel.setForeground(DarkStageTheme.RED_TEXT);
            modeBadgeLabel.setText("● 1V1 BATTLE MODE");
            backBtn.setText("← ROOM LOBBY");
            statusHintLabel.setForeground(DarkStageTheme.TEXT_MUTED);
            statusHintLabel.setText("Lagu akan dimulai serentak di kedua laptop");
        } else {
            modeBadgeLabel.setForeground(DarkStageTheme.BLUE_TEXT);
            modeBadgeLabel.setText("● SOLO STAGE");
            backBtn.setText("← MAIN STAGE");
            statusHintLabel.setForeground(DarkStageTheme.TEXT_MUTED);
            statusHintLabel.setText("Double-click atau tekan ENTER untuk mulai");
        }
    }

    public void refreshBeatmaps() {
        updateModeChrome();
        int prevIndex = songList.getSelectedIndex();

        listModel.clear();
        File folder = new File("beatmaps");
        Gson gson = new Gson();

        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".json"));
            if (files != null) {
                Arrays.sort(files, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
                int trackNo = 1;
                for (File f : files) {
                    SongEntry entry = parseValidBeatmap(f, trackNo, gson);
                    if (entry != null) {
                        listModel.addElement(entry);
                        trackNo++;
                    }
                }
            }
        }

        if (!listModel.isEmpty()) {
            int sel = (prevIndex >= 0 && prevIndex < listModel.size()) ? prevIndex : 0;
            songList.setSelectedIndex(sel);
        }
        updateSelectedSongPreview();
        songList.requestFocusInWindow();
    }

    private SongEntry parseValidBeatmap(File f, int trackNo, Gson gson) {
        try (Reader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) {
            RhythmGame.BeatmapData bm = gson.fromJson(r, RhythmGame.BeatmapData.class);
            if (bm == null || bm.notes == null || bm.notes.isEmpty()) {
                return null;
            }
            if (bm.audioFile == null || bm.audioFile.trim().isEmpty()) {
                return null;
            }
            File audioFile = new File(f.getParentFile(), bm.audioFile);
            if (!audioFile.exists()) {
                return null;
            }

            String rawName = f.getName().replace(".json", "");
            String diff = "NORMAL";
            Matcher mDiff = Pattern.compile("\\[([^\\]]+)\\]").matcher(rawName);
            while (mDiff.find()) {
                diff = mDiff.group(1).trim().toUpperCase();
            }

            String cleaned = rawName.replaceAll("\\[[^\\]]+\\]", "")
                    .replaceAll("\\([^\\)]+\\)", "")
                    .trim();

            String artist = "Unknown Artist";
            String songTitle = cleaned;
            int dashIdx = cleaned.indexOf(" - ");
            if (dashIdx > 0) {
                artist = cleaned.substring(0, dashIdx).trim();
                songTitle = cleaned.substring(dashIdx + 3).replaceAll("[-\\s]+$", "").trim();
            } else {
                songTitle = cleaned.replaceAll("[-\\s]+$", "").trim();
            }
            if (songTitle.isEmpty()) {
                songTitle = (bm.title != null && !bm.title.isEmpty()) ? bm.title : rawName;
            }

            int holds = 0;
            double maxEnd = 0.0;
            for (RhythmGame.NoteJSON n : bm.notes) {
                if ("hold".equalsIgnoreCase(n.type) && n.length > 0.05) {
                    holds++;
                    maxEnd = Math.max(maxEnd, n.time + n.length);
                } else {
                    maxEnd = Math.max(maxEnd, n.time);
                }
            }

            String bgPath = null;
            if (bm.background != null && !bm.background.isEmpty()) {
                String low = bm.background.toLowerCase();
                if (low.endsWith(".png") || low.endsWith(".jpg") || low.endsWith(".jpeg")) {
                    File bgF = new File(f.getParentFile(), bm.background);
                    if (bgF.exists()) {
                        bgPath = bgF.getAbsolutePath();
                    }
                }
            }

            int lanes = Math.max(4, Math.min(5, bm.lanes > 0 ? bm.lanes : 4));
            return new SongEntry(
                    f, trackNo, songTitle, artist, diff, lanes,
                    bm.notes.size(), holds, maxEnd + 2.0, bgPath
            );
        } catch (Exception ignored) {
            return null;
        }
    }

    private void updateSelectedSongPreview() {
        SongEntry selected = songList.getSelectedValue();
        previewPanel.setSongEntry(selected);

        if (selected == null) {
            playBtn.setEnabled(false);
            return;
        }

        DarkStageTheme.DifficultyStyle style = DarkStageTheme.styleForDifficulty(selected.difficulty);
        playBtn.setPalette(style.btn, style.btnHover, style.border, DarkStageTheme.TEXT_MAIN);

        if (awaitingMultiplayerStart) {
            playBtn.setEnabled(false);
            playBtn.setText("STARTING BATTLE...");
        } else {
            playBtn.setEnabled(true);
            playBtn.setText(multiplayerMode ? "START 1V1 BATTLE ▶" : "PLAY TRACK ▶");
        }
    }

    private void playSelectedSong() {
        SongEntry selected = songList.getSelectedValue();
        if (selected == null) {
            return;
        }

        if (multiplayerMode) {
            if (awaitingMultiplayerStart) {
                return;
            }
            awaitingMultiplayerStart = true;
            playBtn.setEnabled(false);
            playBtn.setText("STARTING BATTLE...");
            statusHintLabel.setForeground(DarkStageTheme.BLUE_TEXT);
            statusHintLabel.setText("Mengirim perintah START_GAME ke server...");

            boolean ok = main.startMultiplayerGame(selected.file.getPath());
            if (!ok) {
                awaitingMultiplayerStart = false;
                playBtn.setEnabled(true);
                playBtn.setText("START 1V1 BATTLE ▶");
                statusHintLabel.setForeground(DarkStageTheme.RED_TEXT);
                statusHintLabel.setText("Gagal mengirim START_GAME. Cek koneksi server.");
            }
        } else {
            Main.playGame(selected.file.getPath());
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        DarkStageTheme.enableQuality(g2);
        Image bgArt = multiplayerMode
                ? DarkStageTheme.getDuelStageArt()
                : DarkStageTheme.getGarageBandArt();
        DarkStageTheme.paintStageBackground(g2, getWidth(), getHeight(), bgArt, 0.24f);
        g2.dispose();
    }

    private static class SetlistCellRenderer extends JPanel implements ListCellRenderer<SongEntry> {
        private SongEntry entry;
        private boolean selected;

        public SetlistCellRenderer() {
            setOpaque(false);
        }

        @Override
        public Component getListCellRendererComponent(
                JList<? extends SongEntry> list,
                SongEntry value,
                int index,
                boolean isSelected,
                boolean cellHasFocus) {
            this.entry = value;
            this.selected = isSelected;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (entry == null) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            DarkStageTheme.enableQuality(g2);

            int w = getWidth();
            int h = getHeight();
            int xOff = selected ? 8 : 0;
            int cardW = w - 14 - xOff;
            int cardH = h - 10;

            DarkStageTheme.DifficultyStyle diffStyle = DarkStageTheme.styleForDifficulty(entry.difficulty);

            Color fill = selected ? diffStyle.fill : DarkStageTheme.CARD_BG;
            Color border = selected ? diffStyle.border : DarkStageTheme.CARD_BORDER;

            DarkStageTheme.drawPlaque(g2, 2 + xOff, 4, cardW, cardH, 7, fill, border, true);

            String numStr = String.format("%02d", entry.trackNumber);
            g2.setFont(DarkStageTheme.FONT_MONO_MD);
            g2.setColor(selected ? diffStyle.text : DarkStageTheme.TEXT_DIM);
            g2.drawString(numStr, 18 + xOff, 39);

            g2.setFont(new Font("SansSerif", Font.BOLD, 15));
            g2.setColor(DarkStageTheme.TEXT_MAIN);
            String title = truncate(entry.displayTitle, 34);
            g2.drawString(title, 52 + xOff, 29);

            g2.setFont(DarkStageTheme.FONT_BODY);
            g2.setColor(selected ? DarkStageTheme.TEXT_SUB : DarkStageTheme.TEXT_MUTED);
            int sec = (int) entry.durationSec;
            String meta = entry.artist + "  •  " + String.format("%d:%02d", sec / 60, sec % 60);
            g2.drawString(truncate(meta, 40), 52 + xOff, 50);

            g2.setFont(DarkStageTheme.FONT_MONO_SM);
            g2.setColor(selected ? diffStyle.text : DarkStageTheme.TEXT_MUTED);
            FontMetrics fm = g2.getFontMetrics();
            String dStr = entry.difficulty;
            g2.drawString(dStr, 2 + xOff + cardW - 18 - fm.stringWidth(dStr), 40);

            g2.dispose();
        }

        private static String truncate(String s, int maxLen) {
            if (s == null || s.length() <= maxLen) {
                return s != null ? s : "";
            }
            return s.substring(0, maxLen - 1) + "…";
        }
    }

    private static class RecordPreviewPanel extends JPanel {
        private SongEntry entry;
        private Image cachedThumb;
        private String cachedThumbPath;

        public RecordPreviewPanel() {
            setOpaque(false);
        }

        public void setSongEntry(SongEntry entry) {
            this.entry = entry;
            this.cachedThumb = DarkStageTheme.getGarageBandArt();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            DarkStageTheme.enableQuality(g2);

            int w = getWidth() - 6;
            int h = getHeight() - 6;

            if (entry == null) {
                DarkStageTheme.drawPlaque(g2, 0, 0, w, h, 10, DarkStageTheme.CARD_BG, DarkStageTheme.CARD_BORDER, true);
                g2.setFont(DarkStageTheme.FONT_MONO_MD);
                g2.setColor(DarkStageTheme.TEXT_MUTED);
                DarkStageTheme.drawCenteredString(g2, "Tidak ada beatmap di folder beatmaps/", 0, h / 2, w);
                g2.dispose();
                return;
            }

            DarkStageTheme.DifficultyStyle style = DarkStageTheme.styleForDifficulty(entry.difficulty);
            DarkStageTheme.drawPlaque(g2, 0, 0, w, h, 10, DarkStageTheme.CARD_BG, style.border, true);

            int bx = 16;
            int by = 16;
            int bw = w - 32;
            int bh = Math.min(165, (int) (h * 0.42));

            g2.setColor(style.fill);
            g2.fillRect(bx, by, bw, bh);

            if (cachedThumb != null && cachedThumb.getWidth(null) > 0) {
                Shape prevClip = g2.getClip();
                g2.clipRect(bx, by, bw, bh);
                Composite prevComp = g2.getComposite();
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.42f));
                int iw = cachedThumb.getWidth(null);
                int ih = cachedThumb.getHeight(null);
                double sc = Math.max((double) bw / iw, (double) bh / ih);
                int dw = (int) (iw * sc);
                int dh = (int) (ih * sc);
                g2.drawImage(cachedThumb, bx + (bw - dw) / 2, by + (bh - dh) / 2, dw, dh, null);
                g2.setComposite(prevComp);
                g2.setClip(prevClip);
            }

            g2.setColor(style.border);
            g2.setStroke(new BasicStroke(1.3f));
            g2.drawRect(bx, by, bw, bh);

            g2.setFont(DarkStageTheme.FONT_MONO_SM);
            g2.setColor(style.text);
            g2.drawString(String.format("TRACK %02d  •  %s", entry.trackNumber, entry.difficulty), bx + 16, by + 28);

            g2.setFont(new Font("SansSerif", Font.BOLD, 21));
            g2.setColor(DarkStageTheme.TEXT_MAIN);
            g2.drawString(SetlistCellRenderer.truncate(entry.displayTitle, 25), bx + 16, by + bh - 38);

            g2.setFont(DarkStageTheme.FONT_BODY);
            g2.setColor(DarkStageTheme.TEXT_SUB);
            g2.drawString(SetlistCellRenderer.truncate(entry.artist, 32), bx + 16, by + bh - 16);

            int infoY = by + bh + 34;
            int lineGap = 30;
            int tapCount = entry.totalNotes - entry.holdNotes;
            int sec = (int) entry.durationSec;
            String keysStr = String.join("  ", Session.getKeyLabels(entry.lanes));

            drawSpecRow(g2, bx + 4, infoY, bw - 8, "DIFFICULTY", entry.difficulty, style.text);
            drawSpecRow(g2, bx + 4, infoY + lineGap, bw - 8, "DURATION", String.format("%d:%02d", sec / 60, sec % 60), DarkStageTheme.TEXT_MAIN);
            drawSpecRow(g2, bx + 4, infoY + lineGap * 2, bw - 8, "TOTAL NOTES", entry.totalNotes + "  (" + tapCount + " TAP / " + entry.holdNotes + " HOLD)", DarkStageTheme.TEXT_MAIN);
            drawSpecRow(g2, bx + 4, infoY + lineGap * 3, bw - 8, "GUITAR MODE", entry.lanes + "-FRET NECK", DarkStageTheme.TEXT_MAIN);
            drawSpecRow(g2, bx + 4, infoY + lineGap * 4, bw - 8, "ACTIVE KEYS", keysStr, DarkStageTheme.BLUE_TEXT);

            g2.dispose();
        }

        private void drawSpecRow(Graphics2D g2, int x, int y, int w, String label, String value, Color valColor) {
            g2.setFont(DarkStageTheme.FONT_MONO_SM);
            g2.setColor(DarkStageTheme.TEXT_MUTED);
            g2.drawString(label, x, y);

            g2.setFont(DarkStageTheme.FONT_MONO_MD);
            g2.setColor(valColor);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(value, x + w - fm.stringWidth(value), y);

            g2.setColor(new Color(0x22, 0x27, 0x32));
            g2.fillRect(x, y + 8, w, 1);
        }
    }
}
