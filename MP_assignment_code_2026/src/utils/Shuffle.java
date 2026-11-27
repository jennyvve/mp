package src.utils;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class Shuffle {

    public static void main(String[] args) {
        if (args.length != 3) {
            System.out.println("Usage: java Shuffle <input file> <output file> <random seed range>");
            return;
        }

        String inputFile = args[0];
        String outputFolder = args[1];
        int seedRange = Integer.parseInt(args[2]);

        // Check if the folder exists, if not create it
        File outputDir = new File(outputFolder);
        if (!outputDir.exists()) {
            if (!outputDir.mkdirs()) {
                System.out.println("Failed to create output directory: " + outputDir.getAbsolutePath());
                return;
            }
        }

        List<String> bodyEntries = new ArrayList<>();
        String universeRadius = "";
        int numberOfBodies = 0;

        // Read the input file
        try (BufferedReader br = new BufferedReader(new FileReader(inputFile))) {
            numberOfBodies = Integer.parseInt(br.readLine().trim());
            universeRadius = br.readLine().trim();

            String line;
            while ((line = br.readLine()) != null) {
                bodyEntries.add(line);
            }
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
            e.printStackTrace();
            return;
        }

        // Shuffle the body entries multiple times with different seeds
        for (int i = 0; i < seedRange; i++) {
            // Use the current iteration number as the seed
            long seed = i;

            // Shuffle the body entries using the current seed
            List<String> shuffledEntries = new ArrayList<>(bodyEntries);
            Collections.shuffle(bodyEntries, new Random(seed));

            // Write the shuffled entries to the output file
            String outputFileName = String.format("%s/shuffled_%d.txt", outputFolder, seed);
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(outputFileName))) {
                bw.write(numberOfBodies + "\n");
                bw.write(universeRadius + "\n");
                for (String entry : shuffledEntries) {
                    bw.write(entry + "\n");
                }
            } catch (IOException e) {
                System.err.println("Error writing file: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
}