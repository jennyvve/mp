
package src.locks;

import java.util.Deque;
import java.util.concurrent.RecursiveAction;
import java.util.concurrent.ThreadLocalRandom;

public class WorkStealingThread extends Thread {
    Deque[] queue;
    private final int id;

    public WorkStealingThread(int id, Deque[] queue) {
        this.queue = queue;
        this.id = id;
    }

    public void run() {
        int me = ThreadID.get();
        RecursiveAction task = queue[me].popBottom();
        while (true) {
            while (task != null) {
                task.compute();
                task = queue[me].popBottom();
            }
            while (task == null) {
                Thread.yield();
                int victim = ThreadLocalRandom.current().nextInt(queue.length);
                task = queue[victim].popTop();
            }
        }
    }
