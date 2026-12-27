package view;

import java.awt.*;
import javax.swing.*;

public class LoginFrame extends JFrame {
    public LoginFrame() {
        super("Sari-Sari Store - Login");
        UITheme.install();
        JTextField user = new JTextField(14);
        JPasswordField pass = new JPasswordField(14);
        JButton login = Dashboard.button("Log in");

        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));
        JLabel title = new JLabel("Sari-Sari Store", UITheme.icon(1, UITheme.ORANGE), SwingConstants.CENTER);
        title.setFont(UITheme.font(Font.BOLD, 22));
        panel.add(title);
        panel.add(new JLabel("Username"));
        panel.add(user);
        panel.add(new JLabel("Password"));
        panel.add(pass);
        panel.add(login);
        add(panel);
        getRootPane().setDefaultButton(login); // Enter key logs in

        login.addActionListener(e -> {
            // Simple fixed account for the project
            if (user.getText().trim().equals("admin")
                    && new String(pass.getPassword()).equals("1234")) {
                dispose();
                new Dashboard().setVisible(true);
            } else {
                JOptionPane.showMessageDialog(this, "Wrong username or password.");
            }
        });
        pack();
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }
}
