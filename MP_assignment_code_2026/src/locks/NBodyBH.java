// NOTE: Implement your parallelization of the current sequential
// Barnes-Hut-based N-Body simulation here using locks. We recommend starting in
// this file and then adjusting the other classes as needed.

package src.locks;

import java.awt.Color;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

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

            // build the Barnes-Hut tree
            final int b_p_thread = (N / numThreads) + 1;
            List<Body[]> body_partitions = new ArrayList<>();
            for (int i = 0; i < bodies.length; i += b_p_thread) {
                int n = Math.min(b_p_thread, bodies.length - i);
                body_partitions.add(Arrays.copyOfRange(bodies, i, i + n));
            }

            ReverseSenseBarrier start_barrier =
                new ReverseSenseBarrier(body_partitions.size() + 1);
            ReverseSenseBarrier stop_barrier =
                new ReverseSenseBarrier(body_partitions.size() + 1);
            List<BarnesThread> threads = new ArrayList<>();
            for (Body[] partition : body_partitions) {
                BarnesThread thread =
                    new BarnesThread(partition, start_barrier, stop_barrier);
                threads.add(thread);
                thread.start();
            }

            // simulate the universe
            for (int iter = 0; iter < numIterations; iter++) {
                Quad quad = new Quad(0, 0, radius * 2);
                BHTree tree = new BHTree(quad);

                for (BarnesThread thread : threads) {
                    thread.set_tree(tree);
                }

                try {
                    start_barrier.await();
                    stop_barrier.await();
                } catch (InterruptedException e) {
                }

                // update the forces, velocities, and accelerations
                for (int i = 0; i < N; i++) {
                    bodies[i].resetForce();
                    tree.updateForce(bodies[i]);
                }

                // update the body positions
                for (int i = 0; i < N; i++) {
                    bodies[i].update(dt);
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
