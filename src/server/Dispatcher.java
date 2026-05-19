package server;

import common.Request;

// The Dispatcher is the Consumer in the Producer-Consumer pattern.
// It continuously takes requests from the shared buffer
// and creates a new WorkerThread to handle each one.
public class Dispatcher implements Runnable {

    private final SharedBuffer buffer;
    private final ServerMain server;
    private volatile boolean running = true;

    public Dispatcher(SharedBuffer buffer, ServerMain server) {
        this.buffer = buffer;
        this.server = server;
    }

    @Override
    public void run() {
        while (running) {
            try {
                // Wait for a request and take it from the buffer
                Request request = buffer.consume();

                // Create a new worker thread to process this request
                new Thread(new WorkerThread(request, server)).start();

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public void stop() {
        running = false;
    }
}