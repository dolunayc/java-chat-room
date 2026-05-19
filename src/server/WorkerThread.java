package server;

import common.Request;

// WorkerThread processes a single request taken from the shared buffer.
// A new WorkerThread is created by the Dispatcher for each request.
public class WorkerThread implements Runnable {

    private final Request request;
    private final ServerMain server;

    public WorkerThread(Request request, ServerMain server) {
        this.request = request;
        this.server = server;
    }

    @Override
    public void run() {
        switch (request.getType()) {
            case LOGIN:
                server.handleLogin(request.getUsername());
                break;
            case MESSAGE:
                server.handleMessage(request.getUsername(), request.getContent());
                break;
            case LOGOUT:
                server.handleLogout(request.getUsername());
                break;
            case KICK:
                server.handleKick(request.getContent()); // content = target username
                break;
            case STOP:
                server.handleStop();
                break;
        }
    }
}