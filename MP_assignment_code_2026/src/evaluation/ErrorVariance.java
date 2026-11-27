package src.evaluation;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;
import java.util.ArrayList;
import java.util.List;

public class ErrorVariance {

    public static void main(String[] args) {

        if (args.length != 3) {
            System.out.println("Usage: java ErrorVariance <shuffled output folder> <correct file> <plot file>");
            return;
        }

        String outputFolder = args[0];
        String correctFile = args[1];
        String plotFile = args[2];

        //Read the correct positions from the correct file
        Map<Integer, PositionErrorEval.BodyPosition> correctPositions = new HashMap<>();
        double radius = 0.0;

        try (BufferedReader br = new BufferedReader(new FileReader(correctFile))) {
            radius = Double.parseDouble(br.readLine().trim());
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\\s+");
                int id = Integer.parseInt(parts[0]);
                double x = Double.parseDouble(parts[1]);
                double y = Double.parseDouble(parts[2]);
                correctPositions.put(id, new PositionErrorEval.BodyPosition(x, y));
            }
        } catch (IOException e) {
            System.out.println("Error reading correct file: " + e.getMessage());
            e.printStackTrace();
            return;
        }

        // Process each file in the output folder
        File outputDir = new File(outputFolder);
        File[] outputFiles = outputDir.listFiles((dir, name) -> name.toLowerCase().endsWith(".txt"));

        if (outputFiles == null) {
            System.out.println("No output files found in the output folder.");
            return;
        }

        List<Double> errors = new ArrayList<>();
        double totalError = 0.0;
        int fileCount = 0;

        for (File outputFile : outputFiles) {
            try (Scanner console = new Scanner(outputFile)) {
                double fileRadius = console.nextDouble();
                double fileError = 0.0;
                int count = 0;

                Map<Integer, PositionErrorEval.BodyPosition> outputPositions = PositionErrorEval.readPositions(console);

                if (correctPositions.size() != outputPositions.size()) {
                    System.out.println("File " + outputFile.getName() + " has a different number of entries compared to the correct file.");
                    continue;
                }

                for (Map.Entry<Integer, PositionErrorEval.BodyPosition> entry : outputPositions.entrySet()) {
                    int id = entry.getKey();
                    PositionErrorEval.BodyPosition outputPos = entry.getValue();
                    PositionErrorEval.BodyPosition correctPos = correctPositions.get(id);

                    if (correctPos != null) {
                        double dx = correctPos.x - outputPos.x;
                        double dy = correctPos.y - outputPos.y;
                        double distanceError = Math.sqrt(dx * dx + dy * dy) / radius;
                        fileError += distanceError;
                        count++;
                    } else {
                        System.out.println("Position ID " + id + " in file " + outputFile.getName() + " is not found in the correct file.");
                    }
                }

                if (count > 0) {
                    fileError /= count;
                    errors.add(fileError);
                    totalError += fileError;
                    fileCount++;
                }

            } catch (IOException e) {
                System.out.println("Error reading output file: " + outputFile.getName() + ": " + e.getMessage());
                e.printStackTrace();
            }
        }

        // Calculate and print global average error
        double globalAverageError = totalError / fileCount;
        System.out.println("Global Average Error: " + globalAverageError);

        // Plot the per-file error values and save to specified location
        plotErrors(errors, plotFile);
    }

    private static void plotErrors(List<Double> errors, String plotFile) {
        int width = 800;
        int height = 600;
        int N = errors.size();
        int binCount = 10; // Number of bins for the histogram
        double maxError = getMax(errors);
        double binSize = maxError / binCount;
        int[] bins = new int[binCount];

        //Count the number of errors in each bin
        for (double error : errors) {
            int binIndex = (int) (error / binSize);
            if (binIndex >= binCount) {
                binIndex = binCount -1;
            }
            bins[binIndex]++;
        }
 
        // Initialize canvas
        src.utils.StdDraw.setCanvasSize(width, height);
        src.utils.StdDraw.setXscale(-1, binCount);
        src.utils.StdDraw.setYscale(-1, 1.1 * getMax(bins));

        //Draw the histogram
        for (int i = 0; i< binCount; i++) {
            double x = i + 0.5;
            double y = bins[i] / 2.0;
            double halfWidth = 0.4;
            double halfHeight = bins[i] / 2.0;
            src.utils.StdDraw.filledRectangle(x, y, halfWidth, halfHeight);
        }

        // Label the axes
        src.utils.StdDraw.setPenColor(src.utils.StdDraw.BLACK);
        src.utils.StdDraw.text(binCount / 2.0, -1.2, "Error Bin"); // -0.05 * getMax(bins)
        src.utils.StdDraw.text(-0.5, getMax(bins) / 2.0, "Count", 90);

        // Add x-axis values
        for (int i = 0; i < binCount; i++) {
            src.utils.StdDraw.text(i + 0.5, -0.5, String.format("%.2e", binSize * (i + 1))); // -0.02 * getMax(bins)
        }
        
        // Add y-axis values
        for (int y = 0; y <= getMax(bins); y += getMax(bins) / 10) {
            src.utils.StdDraw.text(-0.2, y, Integer.toString(y));
        }

        // Save the plot to the specified file
        src.utils.StdDraw.save(plotFile);
    }

    private static double getMax(List<Double> list) {
        double max = Double.NEGATIVE_INFINITY;
        for (double value : list) {
            if (value > max) {
                max = value;
            }
        }
        return max;
    }

    private static int getMax(int[] array) {
        int max = Integer.MIN_VALUE;
        for (int value : array) {
            if (value > max) {
                max = value;
            }
        }
        return max;
    }
}