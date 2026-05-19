package client;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.Socket;

// The client application entry point.
// Shows the login screen where the user enters server IP, port, and username.
public class ClientMain {

    private JFrame frame;
    private JTextField ipField;
    private JTextField portField;
    private JTextField usernameField;
    private JButton connectButton;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ClientMain().buildGUI());
    }

    private void buildGUI() {
        frame = new JFrame("Chat Room - Login");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(350, 220);
        frame.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // IP Address field
        gbc.gridx = 0; gbc.gridy = 0;
        frame.add(new JLabel("Server IP:"), gbc);
        gbc.gridx = 1;
        ipField = new JTextField("127.0.0.1", 15);
        frame.add(ipField, gbc);

        // Port field
        gbc.gridx = 0; gbc.gridy = 1;
        frame.add(new JLabel("Port:"), gbc);
        gbc.gridx = 1;
        portField = new JTextField("5000", 15);
        frame.add(portField, gbc);

        // Username field
        gbc.gridx = 0; gbc.gridy = 2;
        frame.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1;
        usernameField = new JTextField(15);
        frame.add(usernameField, gbc);

        // Connect button
        gbc.gridx = 0; gbc.gridy = 3;
        gbc.gridwidth = 2;
        connectButton = new JButton("Connect");
        frame.add(connectButton, gbc);

        connectButton.addActionListener(e -> connect());

        // Allow pressing Enter to connect
        usernameField.addActionListener(e -> connect());

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void connect() {
        String ip = ipField.getText().trim();
        String username = usernameField.getText().trim();
        int port;

        try {
            port = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(frame, "Invalid port number.");
            return;
        }

        if (username.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Please enter a username.");
            return;
        }

        try {
            Socket socket = new Socket(ip, port);

            // Send username to server immediately after connecting
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            out.println(username);

            // Open the chat window and close the login screen
            frame.dispose();
            new ChatWindow(socket, username);

        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame, "Could not connect to server: " + e.getMessage());
        }
    }
}