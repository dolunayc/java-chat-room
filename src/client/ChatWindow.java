package client;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.Socket;

// The main chat interface shown after a successful login.
// Displays messages, active users, and allows sending messages.
public class ChatWindow {

    private JFrame frame;
    private JTextArea chatArea;
    private JList<String> userList;
    private DefaultListModel<String> userListModel;
    private JTextField messageField;
    private JButton sendButton;
    private JButton exitButton;

    private final Socket socket;
    private final String username;
    private PrintWriter out;

    public ChatWindow(Socket socket, String username) {
        this.socket = socket;
        this.username = username;
        buildGUI();
        startListening();
    }

    private void buildGUI() {
        frame = new JFrame("Chat Room - " + username);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setSize(600, 450);
        frame.setLayout(new BorderLayout(5, 5));

        // Chat area in the center
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        frame.add(new JScrollPane(chatArea), BorderLayout.CENTER);

        // Active users list on the right
        userListModel = new DefaultListModel<>();
        userList = new JList<>(userListModel);
        userList.setPreferredSize(new Dimension(140, 0));
        JPanel userPanel = new JPanel(new BorderLayout());
        userPanel.add(new JLabel("Active Users", SwingConstants.CENTER), BorderLayout.NORTH);
        userPanel.add(new JScrollPane(userList), BorderLayout.CENTER);
        frame.add(userPanel, BorderLayout.EAST);

        // Bottom panel with message input, send and exit buttons
        JPanel bottomPanel = new JPanel(new BorderLayout(5, 5));
        messageField = new JTextField();
        sendButton = new JButton("Send");
        exitButton = new JButton("Exit");

        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 5, 0));
        buttonPanel.add(sendButton);
        buttonPanel.add(exitButton);

        bottomPanel.add(messageField, BorderLayout.CENTER);
        bottomPanel.add(buttonPanel, BorderLayout.EAST);
        frame.add(bottomPanel, BorderLayout.SOUTH);

        // Send message on button click or Enter key
        sendButton.addActionListener(e -> sendMessage());
        messageField.addActionListener(e -> sendMessage());

        // Exit button sends logout and closes the window
        exitButton.addActionListener(e -> logout());
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                logout();
            }
        });

        try {
            out = new PrintWriter(socket.getOutputStream(), true);
        } catch (IOException e) {
            appendChat("Failed to initialize connection.");
        }

        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // Listens for incoming messages from the server in a background thread
    private void startListening() {
        new Thread(() -> {
            try {
                BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream())
                );
                String line;
                while ((line = in.readLine()) != null) {
                    handleServerMessage(line);
                }
            } catch (IOException e) {
                appendChat("Disconnected from server.");
            }
        }).start();
    }

    // Parses and handles messages received from the server
    private void handleServerMessage(String message) {
        if (message.startsWith("USERLIST:")) {
            // Update the active users list
            String[] parts = message.substring(9).split(",");
            SwingUtilities.invokeLater(() -> {
                userListModel.clear();
                for (String user : parts) {
                    if (!user.isEmpty()) userListModel.addElement(user);
                }
            });

        } else if (message.startsWith("KICKED:")) {
            // This client was kicked by the server
            String kicked = message.substring(7);
            if (kicked.equals(username)) {
                appendChat("You were removed from the server.");
                closeWindow();
            }

        } else if (message.startsWith("SYSTEM:")) {
            appendChat("[System] " + message.substring(7));

        } else if (message.startsWith("MSG:")) {
            appendChat(message.substring(4));
        }
    }

    private void sendMessage() {
        String text = messageField.getText().trim();
        if (!text.isEmpty() && out != null) {
            out.println(text);
            messageField.setText("");
        }
    }

    private void logout() {
        if (out != null) {
            out.println("/logout");
        }
        closeWindow();
    }

    private void closeWindow() {
        try { socket.close(); } catch (IOException ignored) {}
        SwingUtilities.invokeLater(() -> frame.dispose());
    }

    private void appendChat(String message) {
        SwingUtilities.invokeLater(() -> chatArea.append(message + "\n"));
    }
}