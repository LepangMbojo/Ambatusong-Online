import java.awt.*;
import java.io.File;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class MultiplayerMenuPanel extends JPanel {

    private final Main main;
    private Image backgroundImage;

    private final DarkStageTheme.StageButton createRoomBtn;
    private final DarkStageTheme.StageButton joinRoomBtn;
    private final DarkStageTheme.StageTextField roomCodeField;
    private final JLabel statusLabel;

    public MultiplayerMenuPanel(Main main) {
        this.main = main;
        setLayout(new BorderLayout());
        setBackground(DarkStageTheme.BG_BOT);
        backgroundImage = DarkStageTheme.getDuelStageArt();

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.setBorder(new EmptyBorder(22, 28, 10, 28));

        DarkStageTheme.StageButton backBtn = DarkStageTheme.StageButton.createSecondary("← MAIN STAGE");
        backBtn.setPreferredSize(new Dimension(160, 40));
        backBtn.addActionListener(e -> main.showPanel("MENU"));
        topBar.add(backBtn, BorderLayout.WEST);

        JLabel headerTitle = new JLabel("1V1 ONLINE GUITAR BATTLE", SwingConstants.CENTER);
        headerTitle.setFont(DarkStageTheme.FONT_SUBTITLE);
        headerTitle.setForeground(DarkStageTheme.TEXT_MAIN);
        topBar.add(headerTitle, BorderLayout.CENTER);

        JLabel serverInfo = new JLabel("SERVER: " + Session.serverHost, SwingConstants.RIGHT);
        serverInfo.setFont(DarkStageTheme.FONT_MONO_SM);
        serverInfo.setForeground(DarkStageTheme.TEXT_MUTED);
        serverInfo.setPreferredSize(new Dimension(160, 40));
        topBar.add(serverInfo, BorderLayout.EAST);

        add(topBar, BorderLayout.NORTH);

        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.setOpaque(false);

        JPanel cardsGrid = new JPanel(new GridLayout(1, 2, 26, 0));
        cardsGrid.setOpaque(false);
        cardsGrid.setPreferredSize(new Dimension(780, 330));

        JPanel hostCard = createPlaquePanel(DarkStageTheme.BLUE_FILL, DarkStageTheme.BLUE_BORDER);
        hostCard.setLayout(new GridBagLayout());
        hostCard.setBorder(new EmptyBorder(28, 28, 28, 28));

        GridBagConstraints hGbc = new GridBagConstraints();
        hGbc.gridx = 0;
        hGbc.fill = GridBagConstraints.HORIZONTAL;
        hGbc.weightx = 1.0;

        JLabel hTag = new JLabel("HOST MATCH", SwingConstants.LEFT);
        hTag.setFont(DarkStageTheme.FONT_MONO_SM);
        hTag.setForeground(DarkStageTheme.BLUE_TEXT);
        hGbc.gridy = 0;
        hGbc.insets = new Insets(0, 0, 6, 0);
        hostCard.add(hTag, hGbc);

        JLabel hTitle = new JLabel("CREATE NEW ROOM");
        hTitle.setFont(new Font("SansSerif", Font.BOLD, 24));
        hTitle.setForeground(DarkStageTheme.TEXT_MAIN);
        hGbc.gridy = 1;
        hGbc.insets = new Insets(0, 0, 12, 0);
        hostCard.add(hTitle, hGbc);

        JLabel hDesc = new JLabel("<html>Buat sesi duel 1v1 baru sebagai Host,<br>bagikan Room ID ke teman, dan pilih lagu battle.</html>");
        hDesc.setFont(DarkStageTheme.FONT_BODY);
        hDesc.setForeground(DarkStageTheme.TEXT_SUB);
        hGbc.gridy = 2;
        hGbc.insets = new Insets(0, 0, 48, 0);
        hostCard.add(hDesc, hGbc);

        createRoomBtn = new DarkStageTheme.StageButton("CREATE ROOM ▶");
        createRoomBtn.setPreferredSize(new Dimension(260, 48));
        createRoomBtn.addActionListener(e -> createRoom());
        hGbc.gridy = 3;
        hGbc.insets = new Insets(0, 0, 0, 0);
        hostCard.add(createRoomBtn, hGbc);

        JPanel joinCard = createPlaquePanel(DarkStageTheme.CARD_BG, DarkStageTheme.RED_BORDER);
        joinCard.setLayout(new GridBagLayout());
        joinCard.setBorder(new EmptyBorder(28, 28, 28, 28));

        GridBagConstraints jGbc = new GridBagConstraints();
        jGbc.gridx = 0;
        jGbc.fill = GridBagConstraints.HORIZONTAL;
        jGbc.weightx = 1.0;

        JLabel jTag = new JLabel("CHALLENGER", SwingConstants.LEFT);
        jTag.setFont(DarkStageTheme.FONT_MONO_SM);
        jTag.setForeground(DarkStageTheme.RED_TEXT);
        jGbc.gridy = 0;
        jGbc.insets = new Insets(0, 0, 6, 0);
        joinCard.add(jTag, jGbc);

        JLabel jTitle = new JLabel("JOIN BY ROOM ID");
        jTitle.setFont(new Font("SansSerif", Font.BOLD, 24));
        jTitle.setForeground(DarkStageTheme.TEXT_MAIN);
        jGbc.gridy = 1;
        jGbc.insets = new Insets(0, 0, 14, 0);
        joinCard.add(jTitle, jGbc);

        JLabel codeLbl = new JLabel("MASUKKAN ANGKA ROOM ID");
        codeLbl.setFont(DarkStageTheme.FONT_MONO_SM);
        codeLbl.setForeground(DarkStageTheme.TEXT_MUTED);
        jGbc.gridy = 2;
        jGbc.insets = new Insets(0, 0, 6, 0);
        joinCard.add(codeLbl, jGbc);

        roomCodeField = new DarkStageTheme.StageTextField(12);
        roomCodeField.setFont(DarkStageTheme.FONT_MONO_LG);
        roomCodeField.setHorizontalAlignment(SwingConstants.CENTER);
        roomCodeField.addActionListener(e -> joinRoom());
        jGbc.gridy = 3;
        jGbc.insets = new Insets(0, 0, 22, 0);
        joinCard.add(roomCodeField, jGbc);

        joinRoomBtn = new DarkStageTheme.StageButton(
                "JOIN BATTLE ROOM ▶",
                DarkStageTheme.RED_BTN,
                DarkStageTheme.RED_BTN_HOVER,
                DarkStageTheme.RED_BORDER,
                DarkStageTheme.TEXT_MAIN
        );
        joinRoomBtn.setPreferredSize(new Dimension(260, 48));
        joinRoomBtn.addActionListener(e -> joinRoom());
        jGbc.gridy = 4;
        jGbc.insets = new Insets(0, 0, 0, 0);
        joinCard.add(joinRoomBtn, jGbc);

        cardsGrid.add(hostCard);
        cardsGrid.add(joinCard);
        centerWrapper.add(cardsGrid);

        add(centerWrapper, BorderLayout.CENTER);

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(DarkStageTheme.FONT_MONO_MD);
        statusLabel.setForeground(DarkStageTheme.TEXT_MUTED);
        statusLabel.setBorder(new EmptyBorder(10, 20, 28, 20));
        add(statusLabel, BorderLayout.SOUTH);
    }

    private JPanel createPlaquePanel(Color fill, Color border) {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                DarkStageTheme.enableQuality(g2);
                DarkStageTheme.drawPlaque(
                        g2, 0, 0, getWidth() - 5, getHeight() - 5, 10,
                        fill, border, true
                );
                g2.dispose();
            }
        };
        p.setOpaque(false);
        return p;
    }

    public void resetStatus() {
        statusLabel.setText(" ");
        setButtonsEnabled(true);
    }

    private void showStatus(String text, Color color) {
        statusLabel.setForeground(color);
        statusLabel.setText(text);
    }

    private void createRoom() {
        setButtonsEnabled(false);
        showStatus("Membuat room battle di server...", DarkStageTheme.BLUE_TEXT);

        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                TcpClient client = TcpClient.getInstance();
                if (!client.isConnected()) {
                    throw new Exception("Koneksi ke server terputus. Silakan login kembali.");
                }
                return client.sendAndReceive("CREATE_ROOM");
            }

            @Override
            protected void done() {
                try {
                    String response = get();
                    System.out.println("[CREATE ROOM] " + response);

                    if (response != null && response.startsWith("ROOM_CREATED|")) {
                        String[] parts = response.split("\\|", 2);
                        if (parts.length != 2) {
                            throw new Exception("Format Room ID tidak valid.");
                        }
                        String roomId = parts[1].trim();
                        showStatus(" ", DarkStageTheme.GREEN_TEXT);
                        main.openRoomLobby(roomId, true);
                    } else {
                        showStatus("Gagal membuat room: " + response, DarkStageTheme.RED_TEXT);
                    }
                } catch (Exception ex) {
                    Throwable c = ex.getCause() != null ? ex.getCause() : ex;
                    showStatus("Error: " + c.getMessage(), DarkStageTheme.RED_TEXT);
                } finally {
                    setButtonsEnabled(true);
                }
            }
        };

        worker.execute();
    }

    private void joinRoom() {
        String roomId = roomCodeField.getText().trim();
        if (roomId.isEmpty()) {
            showStatus("Masukkan angka Room ID terlebih dahulu.", DarkStageTheme.RED_TEXT);
            roomCodeField.requestFocusInWindow();
            return;
        }
        if (!roomId.matches("\\d+")) {
            showStatus("Room ID harus berupa angka.", DarkStageTheme.RED_TEXT);
            return;
        }

        final String selectedRoom = roomId;
        setButtonsEnabled(false);
        showStatus("Bergabung ke Room #" + selectedRoom + "...", DarkStageTheme.BLUE_TEXT);

        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                TcpClient client = TcpClient.getInstance();
                if (!client.isConnected()) {
                    throw new Exception("Koneksi ke server terputus. Silakan login kembali.");
                }
                return client.sendAndReceive("JOIN_ROOM|" + selectedRoom);
            }

            @Override
            protected void done() {
                try {
                    String response = get();
                    System.out.println("[JOIN ROOM] " + response);

                    if (response != null && response.startsWith("ROOM_JOINED|")) {
                        String[] parts = response.split("\\|", 2);
                        if (parts.length != 2) {
                            throw new Exception("Format Room ID tidak valid.");
                        }
                        showStatus(" ", DarkStageTheme.GREEN_TEXT);
                        roomCodeField.setText("");
                        main.openRoomLobby(parts[1].trim(), false);
                    } else {
                        showStatus("Gagal bergabung: " + response, DarkStageTheme.RED_TEXT);
                    }
                } catch (Exception ex) {
                    Throwable c = ex.getCause() != null ? ex.getCause() : ex;
                    showStatus("Error: " + c.getMessage(), DarkStageTheme.RED_TEXT);
                } finally {
                    setButtonsEnabled(true);
                }
            }
        };

        worker.execute();
    }

    private void setButtonsEnabled(boolean enabled) {
        createRoomBtn.setEnabled(enabled);
        joinRoomBtn.setEnabled(enabled);
        roomCodeField.setEnabled(enabled);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        DarkStageTheme.enableQuality(g2);
        DarkStageTheme.paintStageBackground(g2, getWidth(), getHeight(), backgroundImage, 0.48f);
        g2.dispose();
    }
}
