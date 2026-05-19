package server;

import common.Request;
import java.io.*;
import java.net.Socket;

// Each connected client gets its own ClientHandler thread.
// It listens to the client and puts incoming requests into the shared buffer.
// This is the Producer in the Producer-Consumer pattern.
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final SharedBuffer buffer;
    private final String username;
    private PrintWriter out; // used to send messages back to this client

    public ClientHandler(Socket socket, SharedBuffer buffer, String username) {
        this.socket = socket;
        this.buffer = buffer;
        this.username = username;
    }

    @Override
    public void run() {
        try {
            BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream())
            );
            out = new PrintWriter(socket.getOutputStream(), true);

            // First, notify the server that this user has logged in
            buffer.produce(new Request(Request.Type.LOGIN, username, ""));

            String line;
            // Keep reading messages from the client until disconnected
            while ((line = in.readLine()) != null) {
                if (line.equals("/logout")) {
                    buffer.produce(new Request(Request.Type.LOGOUT, username, ""));
                    break;
                } else {
                    buffer.produce(new Request(Request.Type.MESSAGE, username, line));
                }
            }

        } catch (IOException | InterruptedException e) {
            // Client disconnected unexpectedly
            try {
                buffer.produce(new Request(Request.Type.LOGOUT, username, ""));
            } catch (InterruptedException ignored) {}
        } finally {
            closeSocket();
        }
    }

    // Sends a message directly to this client
    public synchronized void sendMessage(String message) {
        if (out != null) {
            out.println(message);
        }
    }

    public String getUsername() { return username; }

    public Socket getSocket() { return socket; }

    private void closeSocket() {
        try {
            socket.close();
        } catch (IOException ignored) {}
    }
}