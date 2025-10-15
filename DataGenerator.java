import java.io.*;
import java.util.Random;

public class DataGenerator {
    public static void main(String[] args) {
        Random random = new Random();
        System.out.println("Generating sensor data every 2 seconds...");
        System.out.println("Press Ctrl+C to stop");
        
        while (true) {
            try {
                // Generate realistic sensor values
                int soil = 400 + random.nextInt(400);    // 400-800 range
                int light = 200 + random.nextInt(400);   // 200-600 range
                
                // Write to file for GUI to read
                try (PrintWriter writer = new PrintWriter(new FileWriter("sensor_data.txt"))) {
                    writer.println("SENSOR_DATA: Soil: " + soil + ", Light: " + light);
                    writer.println("Status: Generated");
                    writer.println("Timestamp: " + System.currentTimeMillis());
                }
                
                System.out.println("Generated: Soil=" + soil + ", Light=" + light);
                Thread.sleep(2000);
                
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                break;
            }
        }
    }
}