package src.utils;

import java.io.*;

public class AddUniqueIdsToInputFile {
    public static void main(String[] args) {
        // Check if the input and out[ut file paths are provided
        if (args.length != 2) {
            System.out.println("Usgae: java AddUniqueIdsToInputFile <input folder> <output folder>");
            return;
        }

        String inputFolder = args[0];
        String outputFolder = args[1];

        File inputDir = new File(inputFolder);
        File outputDir = new File(outputFolder);

        // Ensure output directory exists
        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }

        // List all files in the input directory
        File[] inputFiles = inputDir.listFiles((dir, name) -> name.endsWith(".txt"));

        if (inputFiles != null) {
            for (File inputFile : inputFiles) {
                String inputFileName = inputFile.getName();
                if (!inputFileName.equals("datafiles.txt")){
                    processFile(inputFile, new File(outputDir, inputFileName));
                }
            }
        } else {
            System.out.println("No files found in the input directory.");
        }
    }

    private static void processFile(File inputFile, File outputFile){
        try (BufferedReader br = new BufferedReader(new FileReader(inputFile));
        BufferedWriter bw = new BufferedWriter(new FileWriter(outputFile))) {
            
            // Read the number of celestial bodies
            String line = br.readLine();
            int numberOfBodies = Integer.parseInt(line.trim());
            bw.write(numberOfBodies + "\n");

            // Read the radius of the universe
            line = br.readLine();
            double universeRadius = Double.parseDouble(line.trim());
            bw.write(universeRadius + "\n");

            // Process each body entry and add a unique ID
            int id = 0;
            while ((line = br.readLine()) != null) {
                String updatedLine = id + " " + line;
                bw.write(updatedLine + "\n");
                id++;
            }
        } catch (IOException e) {
            System.err.println("Error processing file: " + e.getMessage());
            e.printStackTrace();
        }

    }
}