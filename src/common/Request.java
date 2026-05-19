package common;

// Represents a single request sent from a client to the server.
// All client messages pass through the shared buffer as Request objects.
public class Request {

    // Defines the type of request
    public enum Type {
        LOGIN, MESSAGE, LOGOUT, KICK, STOP
    }

    private final Type type;
    private final String username;  // who sent the request
    private final String content;   // message text or target username (for KICK)

    public Request(Type type, String username, String content) {
        this.type = type;
        this.username = username;
        this.content = content;
    }

    public Type getType() { return type; }
    public String getUsername() { return username; }
    public String getContent() { return content; }

    @Override
    public String toString() {
        return "[" + type + "] " + username + ": " + content;
    }
}