// NOTE: Implement your parallelization of the current sequential
// Barnes-Hut-based N-Body simulation here using locks. We recommend starting in
// this file and then adjusting the other classes as needed.

package src.atomics;

import java.awt.Color;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

final class ReverseSenseBarrier {
    AtomicInteger count;
    int size;
    volatile boolean barrier_sense = false;
    private final ThreadLocal<Boolean> thread_sense =
        ThreadLocal.withInitial(() -> true);

    public ReverseSenseBarrier(int n) {
        this.count = new AtomicInteger(n);
        this.size = n;
    }

    public void await() throws InterruptedException {
        boolean s = thread_sense.get();
        int position = count.getAndDecrement();
        if (position == 1) {
            count.set(size);
            this.barrier_sense = s;
        } else {
            while (this.barrier_sense != s) {
                if (Thread.interrupted()) {
                    throw new InterruptedException();
                }
                Thread.onSpinWait();
            }
        }
        thread_sense.set(!s);
    }
}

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

final class BarnesThread extends Thread {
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

public class NBodyBH {
    public static void main(String[] args) {
        if (args.length != 5) {
            System.out.println("Usage: java NBodyBH <input file> <output file> "
                + "<number of iterations> <number of threads> "
                + "<visualization (true/false)>");
            return;
        }

        String inputFile = args[0];
        String outputFile = args[1];
        int numIterations = Integer.parseInt(args[2]);
        int numThreads = Integer.parseInt(args[3]);
        boolean visualization = Boolean.parseBoolean(args[4]);

        // Check if outputFile contains a directory path
        File outputDir = new File(outputFile).getParentFile();
        if (outputDir != null && !outputDir.exists()) {
            // Create the directory if it does not exist
            if (!outputDir.mkdirs()) {
                System.out.println("Failed to create output directory: "
                    + outputDir.getAbsolutePath());
                return;
            }
        }

        long startTime = System.currentTimeMillis();
        runBHAlgorithm(
            inputFile, outputFile, numThreads, numIterations, visualization);
        long endTime = System.currentTimeMillis();

        System.out.println(
            "Total execution time: " + (endTime - startTime) + " ms");
    }

    public static void runBHAlgorithm(String inputFile, String outputFile,
        int numThreads, int numIterations, Boolean visualization) {
        try {
            Scanner console = new Scanner(new File(inputFile));

            final double dt = 0.1; // time quantum
            int N = console.nextInt(); // number of particles
            double radius = console.nextDouble(); // radius of universe

            if (visualization) {
                // turn on animation mode and rescale coordinate system
                src.utils.StdDraw.show(0);
                src.utils.StdDraw.setXscale(-radius, +radius);
                src.utils.StdDraw.setYscale(-radius, +radius);
            }

            // read in and initialize bodies
            Body[] bodies = new Body[N]; // array of N bodies
            for (int i = 0; i < N; i++) {
                int id = console.nextInt();
                double px = console.nextDouble();
                double py = console.nextDouble();
                double vx = console.nextDouble();
                double vy = console.nextDouble();
                double mass = console.nextDouble();
                int red = console.nextInt();
                int green = console.nextInt();
                int blue = console.nextInt();
                Color color = new Color(red, green, blue);
                bodies[i] = new Body(id, px, py, vx, vy, mass, color);
            }

            BarnesThreadShared shared =
                new BarnesThreadShared(radius, bodies, numThreads, dt);
            ReverseSenseBarrier barrier =
                new ReverseSenseBarrier(numThreads + 1);
            List<BarnesThread> threads = new ArrayList<>();
            for (int i = 0; i < numThreads; i++) {
                BarnesThread thread = new BarnesThread(shared, barrier);
                threads.add(thread);
                thread.start();
            }

            // simulate the universe
            for (int iter = 0; iter < numIterations; iter++) {
                try {
                    barrier.await(); // Start of process inside threads.
                    barrier.await(); // End of process inside threads.
                } catch (InterruptedException e) {
                }

                if (visualization) {
                    // draw the bodies (optional)
                    src.utils.StdDraw.clear(src.utils.StdDraw.BLACK);
                    for (int i = 0; i < N; i++) {
                        bodies[i].draw();
                    }
                    src.utils.StdDraw.show(10);
                }
            }

            for (BarnesThread thread : threads) {
                thread.interrupt();
            }

            // Write final positions to output file
            FileWriter writer = new FileWriter(outputFile);
            writer.write(radius + "\n");
            for (int i = 0; i < N; i++) {
                writer.write(bodies[i].getId() + " " + bodies[i].getX() + " "
                    + bodies[i].getY() + "\n");
            }
            writer.close(); // close the output file writer

        } catch (IOException e) {
            System.out.println(
                "Error reading or writing file: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
