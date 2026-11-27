package src.evaluation;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

public class PositionErrorEval {

    public static void main(String[] args) {
        if (args.length != 2) {
            System.out.println("Usage: java PositionErrorEval <file1> <file2>");
            return;
        }

        String file1 = args[0];
        String file2 = args[1];

        try {
            Scanner scanner1 = new Scanner(new File(file1));
            Scanner scanner2 = new Scanner(new File(file2));

            double radius1 = scanner1.nextDouble();
            double radius2 = scanner2.nextDouble();

            if (radius1 != radius2) {
                System.out.println("The radius of the universe in both files is different.");
                return;
            }

            double radius = radius1; // Both radii are the same

            Map<Integer, BodyPosition> positionsFile1 = readPositions(scanner1);
            Map<Integer, BodyPosition> positionsFile2 = readPositions(scanner2);

            if (positionsFile1.size() != positionsFile2.size()) {
                System.out.println("Files contain different numbers of bodies");
                return;
            }

            double totalError = 0.0;
            int count = 0;

            for (Map.Entry<Integer, BodyPosition> entry: positionsFile1.entrySet()) {
                int id = entry.getKey();
                BodyPosition pos1 = entry.getValue();
                BodyPosition pos2 = positionsFile2.get(id);

                if (pos2 != null) {
                    double errorX = Math.abs(pos1.x - pos2.x);
                    double errorY = Math.abs(pos1.y - pos2.y);
                    double absoluteError = Math.sqrt(errorX * errorX + errorY * errorY);
                    
                    double percentageError = (absoluteError / radius) * 100;
                    totalError += percentageError;
                    count++;
                } else {
                    System.out.println("Body ID " + id + " not found in both files.");
                }
            }

            if (count > 0) {
                double averageError = totalError / count;
                System.out.println("Average Percentage Error: " + averageError + "%");
            } else {
                System.out.println("No matching bodies found to calculate error.");
            }

        } catch (IOException e) {
            System.out.println("Error reading files: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static Map<Integer, BodyPosition> readPositions(Scanner scanner) {
        Map<Integer, BodyPosition> positions = new HashMap<>();

        while (scanner.hasNext()) {
            int id = scanner.nextInt();
            double x = scanner.nextDouble();
            double y = scanner.nextDouble();
            positions.put(id, new BodyPosition(x, y));
        }

        scanner.close();
        return positions;
    }

    static class BodyPosition {
        double x, y;

        BodyPosition(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }
}