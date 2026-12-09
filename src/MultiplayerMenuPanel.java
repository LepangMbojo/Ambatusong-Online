
import java.awt.*;
import javax.swing.*;

public class MultiplayerMenuPanel extends JPanel {

    private final Main main;
    private Image backgroundImage;

    private JButton createRoom;
    private JButton joinRoom;

    public MultiplayerMenuPanel(Main main) {
        this.main = main;
        setLayout(null);

        backgroundImage =
                new ImageIcon("beatmaps/MainAmba.png").getImage();

        int btnX = (1000 - 300) / 2;

        JLabel title = new JLabel(
                "MULTIPLAYER",
                SwingConstants.CENTER
        );
        title.setFont(new Font("Poppins", Font.BOLD, 42));
        title.setForeground(Color.WHITE);
        title.setBounds(0, 70, 1000, 60);
        add(title);

        createRoom = new JButton("Create Room");
        createRoom.setBounds(btnX, 190, 300, 50);
        createRoom.setFont(new Font("Arial", Font.BOLD, 18));

        createRoom.addActionListener(e -> createRoom());

        add(createRoom);

        joinRoom = new JButton("Join Room");
        joinRoom.setBounds(btnX, 260, 300, 50);
        joinRoom.setFont(new Font("Arial", Font.BOLD, 18));

        joinRoom.addActionListener(e -> joinRoom());

        add(joinRoom);

        JButton back = new JButton("Kembali");
        back.setBounds(btnX, 350, 300, 50);
        back.setFont(new Font("Arial", Font.BOLD, 18));
        back.addActionListener(e -> main.showPanel("MENU"));
        add(back);
    }

    private void createRoom() {

        setButtonsEnabled(false);

        SwingWorker<String, Void> worker =
                new SwingWorker<>() {

            @Override
            protected String doInBackground() throws Exception {

                TcpClient client = TcpClient.getInstance();

                if (!client.isConnected()) {
                    throw new Exception(
                            "Koneksi ke server terputus. Silakan login kembali."
                    );
                }

                return client.sendAndReceive("CREATE_ROOM");
            }

            @Override
            protected void done() {

                try {
                    String response = get();

                    System.out.println(
                            "[CREATE ROOM] " + response
                    );

                    if (response.startsWith("ROOM_CREATED|")) {

                        String[] parts = response.split("\\|", 2);

                        if (parts.length != 2) {
                            throw new Exception(
                                    "Format Room ID tidak valid."
                            );
                        }

                        String roomId = parts[1];

                        main.openRoomLobby(roomId, true);

                    } else {

                        JOptionPane.showMessageDialog(
                                MultiplayerMenuPanel.this,
                                "Gagal membuat room: " + response
                        );
                    }

                } catch (Exception ex) {

                    JOptionPane.showMessageDialog(
                            MultiplayerMenuPanel.this,
                            "Error: " + ex.getMessage()
                    );

                } finally {
                    setButtonsEnabled(true);
                }
            }
        };

        worker.execute();
    }

    private void joinRoom() {

        String roomId = JOptionPane.showInputDialog(
                this,
                "Masukkan Room ID:"
        );

        if (roomId == null || roomId.trim().isEmpty()) {
            return;
        }

        roomId = roomId.trim();

        if (!roomId.matches("\\d+")) {
            JOptionPane.showMessageDialog(
                    this,
                    "Room ID harus berupa angka."
            );
            return;
        }

        final String selectedRoom = roomId;

        setButtonsEnabled(false);

        SwingWorker<String, Void> worker =
                new SwingWorker<>() {

            @Override
            protected String doInBackground() throws Exception {

                TcpClient client = TcpClient.getInstance();

                if (!client.isConnected()) {
                    throw new Exception(
                            "Koneksi ke server terputus. Silakan login kembali."
                    );
                }

                return client.sendAndReceive(
                        "JOIN_ROOM|" + selectedRoom
                );
            }

            @Override
            protected void done() {

                try {
                    String response = get();

                    System.out.println(
                            "[JOIN ROOM] " + response
                    );

                    if (response.startsWith("ROOM_JOINED|")) {

                        String[] parts = response.split("\\|", 2);

                        if (parts.length != 2) {
                            throw new Exception(
                                    "Format Room ID tidak valid."
                            );
                        }

                        String roomId = parts[1];

                        main.openRoomLobby(roomId, false);

                    } else {

                        JOptionPane.showMessageDialog(
                                MultiplayerMenuPanel.this,
                                "Gagal bergabung: " + response
                        );
                    }

                } catch (Exception ex) {

                    JOptionPane.showMessageDialog(
                            MultiplayerMenuPanel.this,
                            "Error: " + ex.getMessage()
                    );

                } finally {
                    setButtonsEnabled(true);
                }
            }
        };

        worker.execute();
    }

    private void setButtonsEnabled(boolean enabled) {
        createRoom.setEnabled(enabled);
        joinRoom.setEnabled(enabled);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (backgroundImage != null) {
            g.drawImage(
                    backgroundImage,
                    0, 0,
                    getWidth(), getHeight(),
                    this
            );

            g.setColor(new Color(0, 0, 0, 130));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }
}
