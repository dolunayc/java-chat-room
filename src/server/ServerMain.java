package server;

import common.Request;
import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

// The main server application. Handles the Swing GUI and all server logic.
// WorkerThreads call the methods here to process requests.
public class ServerMain {

    // GUI components
    private JFrame frame;
    private JTextArea chatArea;
    private JTextArea logArea;
    private JList<String> userList;
    private DefaultListModel<String> userListModel;
    private JTextField portField;
    private JButton startButton;
    private JButton stopButton;
    private JButton kickButton;

    // Server core
    private ServerSocket serverSocket;
    private SharedBuffer buffer;
    private Dispatcher dispatcher;
    private Thread dispatcherThread;
    private Thread acceptThread;
    private volatile boolean running = false;

    // Connected clients — synchronized access required
    private final List<ClientHandler> clients = new ArrayList<>();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ServerMain().buildGUI());
    }

    // Builds and displays the server GUI
    private void buildGUI() {
        frame = new JFrame("Chat Server");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(700, 500);
        frame.setLayout(new BorderLayout(10, 10));

        // Top panel — port input and control buttons
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(new JLabel("Port:"));
        portField = new JTextField("5000", 6);
        topPanel.add(portField);
        startButton = new JButton("Start Server");
        stopButton = new JButton("Stop Server");
        kickButton = new JButton("Kick Selected User");
        stopButton.setEnabled(false);
        kickButton.setEnabled(false);
        topPanel.add(startButton);
        topPanel.add(stopButton);
        topPanel.add(kickButton);
        frame.add(topPanel, BorderLayout.NORTH);

        // Center panel — chat area and user list side by side
        JPanel centerPanel = new JPanel(new BorderLayout(5, 5));
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        centerPanel.add(new JScrollPane(chatArea), BorderLayout.CENTER);

        userListModel = new DefaultListModel<>();
        userList = new JList<>(userListModel);
        userList.setPreferredSize(new Dimension(150, 0));
        centerPanel.add(new JScrollPane(userList), BorderLayout.EAST);
        frame.add(centerPanel, BorderLayout.CENTER);

        // Bottom panel — server log
        logArea = new JTextArea(5, 0);
        logArea.setEditable(false);
        logArea.setBackground(new Color(240, 240, 240));
        frame.add(new JScrollPane(logArea), BorderLayout.SOUTH);

        // Button actions
        startButton.addActionListener(e -> startServer());
        stopButton.addActionListener(e -> {
            try {
                buffer.produce(new Request(Request.Type.STOP, "server", ""));
            } catch (InterruptedException ignored) {}
        });
        kickButton.addActionListener(e -> {
            String selected = userList.getSelectedValue();
            if (selected != null) {
                try {
                    buffer.produce(new Request(Request.Type.KICK, "server", selected));
                } catch (InterruptedException ignored) {}
            }
        });

        frame.setVisible(true);
    }

    // Starts the server — opens socket, starts dispatcher, begins accepting clients
    private void startServer() {
        String portText = portField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portText);
        } catch (NumberFormatException e) {
            log("Invalid port number.");
            return;
        }

        try {
            serverSocket = new ServerSocket(port);
            running = true;
            buffer = new SharedBuffer(50);
            dispatcher = new Dispatcher(buffer, this);
            dispatcherThread = new Thread(dispatcher);
            dispatcherThread.start();

            // Accept clients in a separate thread so GUI stays responsive
            acceptThread = new Thread(() -> acceptClients());
            acceptThread.start();

            log("Server started on port " + port);
            startButton.setEnabled(false);
            stopButton.setEnabled(true);
            kickButton.setEnabled(true);
            portField.setEnabled(false);

        } catch (IOException e) {
            log("Failed to start server: " + e.getMessage());
        }
    }

    // Continuously accepts new client connections
    private void acceptClients() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();

                // Read the username sent by the client on connect
                java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(socket.getInputStream())
                );
                String username = reader.readLine();

                ClientHandler handler = new ClientHandler(socket, buffer, username);
                synchronized (clients) {
                    clients.add(handler);
                }
                new Thread(handler).start();
                log("New connection: " + username);

            } catch (IOException e) {
                if (running) log("Connection error: " + e.getMessage());
                break;
            }
        }
    }

    // --- Request handlers called by WorkerThreads ---

    public synchronized void handleLogin(String username) {
        String msg = "User " + username + " has joined the chat";
        appendChat(msg);
        broadcast("SYSTEM:" + msg);
        updateUserList();
    }

    public synchronized void handleMessage(String username, String content) {
        String msg = username + ": " + content;
        appendChat(msg);
        broadcast("MSG:" + msg);
    }

    public synchronized void handleLogout(String username) {
        removeClient(username);
        String msg = "User " + username + " has left the chat";
        appendChat(msg);
        broadcast("SYSTEM:" + msg);
        updateUserList();
    }

    public synchronized void handleKick(String username) {
        removeClient(username);
        String msg = "User " + username + " was removed by the server";
        appendChat(msg);
        broadcast("SYSTEM:" + msg);
        broadcast("KICKED:" + username);
        updateUserList();
    }

    public synchronized void handleStop() {
        running = false;
        broadcast("SYSTEM:Server is shutting down.");
        log("Server stopped.");

        synchronized (clients) {
            for (ClientHandler client : clients) {
                try { client.getSocket().close(); } catch (IOException ignored) {}
            }
            clients.clear();
        }

        try { serverSocket.close(); } catch (IOException ignored) {}

        dispatcher.stop();
        dispatcherThread.interrupt();

        SwingUtilities.invokeLater(() -> {
            startButton.setEnabled(true);
            stopButton.setEnabled(false);
            kickButton.setEnabled(false);
            portField.setEnabled(true);
            userListModel.clear();
        });
    }

    // --- Helper methods ---

    // Sends a message to all connected clients
    private void broadcast(String message) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                client.sendMessage(message);
            }
        }
    }

    // Removes a client from the list and closes its socket
    private void removeClient(String username) {
        synchronized (clients) {
            clients.removeIf(c -> {
                if (c.getUsername().equals(username)) {
                    try { c.getSocket().close(); } catch (IOException ignored) {}
                    return true;
                }
                return false;
            });
        }
    }

    // Sends the updated user list to all clients
    private void updateUserList() {
        synchronized (clients) {
            StringBuilder sb = new StringBuilder("USERLIST:");
            for (ClientHandler c : clients) {
                sb.append(c.getUsername()).append(",");
            }
            String listMsg = sb.toString();
            broadcast(listMsg);

            // Also update the server's own GUI list
            SwingUtilities.invokeLater(() -> {
                userListModel.clear();
                for (ClientHandler c : clients) {
                    userListModel.addElement(c.getUsername());
                }
            });
        }
    }

    // Appends a message to the chat area on the GUI
    private void appendChat(String message) {
        SwingUtilities.invokeLater(() -> chatArea.append(message + "\n"));
    }

    // Appends a message to the server log area
    private void log(String message) {
        SwingUtilities.invokeLater(() -> logArea.append(message + "\n"));
    }
}