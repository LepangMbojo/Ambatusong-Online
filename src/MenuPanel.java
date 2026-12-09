
import java.awt.*;
import javax.swing.*;

public class MenuPanel extends JPanel {

    private final Main main;
    private Image backgroundImage;

    public MenuPanel(Main main) {
        this.main = main;
        setLayout(null);

        backgroundImage = new ImageIcon("beatmaps/MainAmba.png").getImage();

        int btnX = (1000 - 300) / 2;

        JLabel title = new JLabel("MAIN MENU", SwingConstants.CENTER);
        title.setFont(new Font("Poppins", Font.BOLD, 48));
        title.setForeground(Color.WHITE);
        title.setBounds(0, 50, 1000, 60);
        add(title);

        JButton selectSong = new JButton("Single Player");
        selectSong.setBounds(btnX, 160, 300, 50);
        selectSong.setFont(new Font("Arial", Font.BOLD, 18));
        selectSong.addActionListener(e -> main.goToSongSelect());
        add(selectSong);

        JButton multiplayer = new JButton("Multiplayer");
        multiplayer.setBounds(btnX, 230, 300, 50);
        multiplayer.setFont(new Font("Arial", Font.BOLD, 18));
        multiplayer.addActionListener(e ->
                main.showPanel("MULTIPLAYER_MENU")
        );
        add(multiplayer);

        JButton logout = new JButton("Logout");
        logout.setBounds(btnX, 310, 300, 50);
        logout.setFont(new Font("Arial", Font.BOLD, 18));
        logout.setBackground(new Color(255, 100, 100));
        logout.addActionListener(e -> {
            Session.logout();
            main.showPanel("LOGIN");
        });
        add(logout);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (backgroundImage != null) {
            g.drawImage(backgroundImage, 0, 0,
                    getWidth(), getHeight(), this);
            g.setColor(new Color(0, 0, 0, 100));
            g.fillRect(0, 0, getWidth(), getHeight());
        }
    }
}
