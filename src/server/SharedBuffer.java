package server;

import common.Request;
import java.util.LinkedList;
import java.util.Queue;

// A thread-safe bounded buffer shared by all ClientHandler threads (producers)
// and the Dispatcher thread (consumer). Uses wait/notify for synchronization.
public class SharedBuffer {

    private final Queue<Request> buffer = new LinkedList<>();
    private final int capacity;

    public SharedBuffer(int capacity) {
        this.capacity = capacity;
    }

    // Called by ClientHandler threads to add a request.
    // Waits if the buffer is full.
    public synchronized void produce(Request request) throws InterruptedException {
        while (buffer.size() == capacity) {
            wait();
        }
        buffer.add(request);
        notifyAll(); // wake up the Dispatcher if it was waiting
    }

    // Called by the Dispatcher thread to take a request.
    // Waits if the buffer is empty.
    public synchronized Request consume() throws InterruptedException {
        while (buffer.isEmpty()) {
            wait();
        }
        Request request = buffer.poll();
        notifyAll(); // wake up any producer that was waiting
        return request;
    }
}