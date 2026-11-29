package src.atomics;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

final class SimpleBarrier {
    AtomicInteger count;

    public SimpleBarrier(int n) {
        count = new AtomicInteger(n);
    }

    public void setActive(boolean active) {
        if (active) {
            count.getAndIncrement();
        } else {
            count.getAndDecrement();
        }
    }

    public boolean isTerminated() {
        return (count.get() == 0);
    }
}

final class BarnesThreadShared {
    public final Quad quad;
    public BHTree root;
    public final Body[] bodies;
    public int n_threads;
    public double dt;
    ArrayList<ConcurrentLinkedDeque<BarnesTask>> task_queue;
    public int id_counter;
    public ReverseSenseBarrier main_barrier;
    public SimpleBarrier steal_barrier;

    public BarnesThreadShared(
        double radius, Body[] bodies, int n_threads, double dt) {
        this.quad = new Quad(0, 0, radius * 2);
        this.bodies = bodies;
        this.n_threads = n_threads;
        this.dt = dt;
        this.task_queue = new ArrayList<>();
        for (int i = 0; i < n_threads; i++) {
            this.task_queue.add(new ConcurrentLinkedDeque<>());
        }
        this.main_barrier = new ReverseSenseBarrier(n_threads);
    }

    public void new_tree() {
        this.root = new BHTree(this.quad);
    }
}

final class BarnesTask {
    final BHTree root;
    final Body[] bodies;
    final int low;
    final int high;

    public BarnesTask(BHTree root, Body[] bodies, int low, int high) {
        this.root = root;
        this.bodies = bodies;
        this.low = low;
        this.high = high;
    }

    public void compute(ConcurrentLinkedDeque<BarnesTask> queue) {
        if (low == high) {
            this.bodies[low].resetForce();
            root.updateForce(this.bodies[low]);
        } else {
            queue.addFirst(
                new BarnesTask(root, bodies, low, low + (high - low) / 2));
            queue.addFirst(
                new BarnesTask(root, bodies, low + (high - low) / 2 + 1, high));
        }
    }
}

public class BarnesThread extends Thread {
    private final ReverseSenseBarrier barrier;
    private final BarnesThreadShared shared;
    private final int id;

    public BarnesThread(
        BarnesThreadShared shared, ReverseSenseBarrier barrier) {
        this.shared = shared;
        this.barrier = barrier;
        this.id = shared.id_counter++;
    }

    private void update_forces() {
        ConcurrentLinkedDeque<BarnesTask> queue = shared.task_queue.get(id);
        BarnesTask task = queue.pollFirst();
        while (true) {
            while (task != null) {
                task.compute(queue);
                task = queue.pollFirst();
            }
            shared.steal_barrier.setActive(false);
            while (task == null) {
                Thread.onSpinWait();
                int victim = ThreadLocalRandom.current().nextInt(
                    shared.task_queue.size());
                ConcurrentLinkedDeque<BarnesTask> victim_queue =
                    shared.task_queue.get(victim);
                if (!victim_queue.isEmpty()) {
                    shared.steal_barrier.setActive(true);
                    task = victim_queue.pollLast();
                    if (task == null) {
                        shared.steal_barrier.setActive(false);
                    }
                }
                if (shared.steal_barrier.isTerminated()) {
                    return;
                }
            }
        }
    }

    @Override
    public void run() {
        try {
            while (!this.isInterrupted()) {
                this.barrier.await();

                if (this.id == 0) {
                    shared.new_tree();
                    shared.steal_barrier = new SimpleBarrier(shared.n_threads);
                }

                shared.main_barrier.await();

                for (int i = id; i < shared.bodies.length;
                    i += shared.n_threads) {
                    Body b = shared.bodies[i];
                    if (b.in(shared.quad)) {
                        this.shared.root.insert(b);
                    }
                }

                shared.main_barrier.await();

                if (id == 0) {
                    ConcurrentLinkedDeque<BarnesTask> queue =
                        shared.task_queue.get(id);
                    queue.addFirst(new BarnesTask(shared.root, shared.bodies, 0,
                        shared.bodies.length - 1));
                }

                update_forces();

                for (int i = id; i < shared.bodies.length;
                    i += shared.n_threads) {
                    shared.bodies[i].update(shared.dt);
                }

                this.barrier.await();
            }
        } catch (InterruptedException e) {
            interrupt();
        }
    }
}
