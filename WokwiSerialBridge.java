import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Wokwi Serial Bridge - Captures Wokwi terminal output and feeds it to the GUI
 * 
 * This program simulates ESP32 serial output by writing to a file that the GUI can monitor.
 * Use this to test the real-time GUI without needing actual hardware.
 */
public class WokwiSerialBridge {
    private static final String OUTPUT_FILE = "C:/temp/esp32_output.txt";
    
    public static void main(String[] args) {
        System.out.println("Wokwi Serial Bridge Started");
        System.out.println("Writing simulated ESP32 data to: " + OUTPUT_FILE);
        System.out.println("Use this file path in the GUI 'File Monitor' connection");
        System.out.println("Press Ctrl+C to stop");
        
        // Create output directory if it doesn't exist
        try {
            Files.createDirectories(Paths.get(OUTPUT_FILE).getParent());
        } catch (IOException e) {
            System.err.println("Failed to create output directory: " + e.getMessage());
            return;
        }
        
        // Simulate ESP32 data and write to file
        try (PrintWriter writer = new PrintWriter(new FileWriter(OUTPUT_FILE, false))) {
            
            // Plant profiles matching ESP32 code
            int[] soilTargets = {30, 40, 45}; // Sukulent, Sobna, Zacinsko
            int selectedProfile = 0;
            
            int rawSoil = 2500;
            int rawLdr = 2800;
            int lightAccumMin = 0;
            int target = 8;
            boolean trendUp = true;
            
            long startTime = System.currentTimeMillis();
            
            while (true) {
                // Simulate sensor variation (like moving potentiometer/covering LDR)
                if (trendUp) {
                    rawSoil += (int)(Math.random() * 100) - 30;
                    rawLdr += (int)(Math.random() * 150) - 50;
                } else {
                    rawSoil -= (int)(Math.random() * 100) - 30;
                    rawLdr -= (int)(Math.random() * 150) - 50;
                }
                
                // Keep values in reasonable range
                rawSoil = Math.max(1200, Math.min(3500, rawSoil));
                rawLdr = Math.max(1000, Math.min(4000, rawLdr));
                
                // Change trend occasionally  
                if (Math.random() < 0.1) {
                    trendUp = !trendUp;
                }
                
                // Calculate soil percentage (matching ESP32 logic)
                float soilPct = 100.0f - Math.max(0, Math.min(100, 
                    (rawSoil - 1200.0f) / (3500.0f - 1200.0f) * 100.0f));
                
                // Light accumulation (every ~5 seconds in simulation)
                if ((System.currentTimeMillis() - startTime) % 5000 < 500) {
                    if (rawLdr >= 2600) {
                        lightAccumMin++;
                    }
                }
                
                // Determine plant needs
                boolean needWater = soilPct < soilTargets[selectedProfile];
                boolean needLight = lightAccumMin < target;
                
                // Generate ESP32-format output
                String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
                String output = String.format("Soil=%d (%.1f%%), LDR=%d, LightMin=%d/%d, Water=%d, Light=%d",
                    rawSoil, soilPct, rawLdr, lightAccumMin, target, 
                    needWater ? 1 : 0, needLight ? 1 : 0);
                
                // Write to file (GUI will read this)
                writer.println(output);
                writer.flush();
                
                // Also print to console for monitoring
                System.out.printf("[%s] %s\\n", timestamp, output);
                
                // Show alerts like real ESP32
                if (needWater && Math.random() < 0.3) {
                    System.out.println("ALARM: ZALI BILJKU! (vlaga ispod praga)");
                }
                if (needLight && Math.random() < 0.2) {
                    System.out.println("UPOZORENJE: VISE SVETLA! (cilj svetla nije ispunjen)");
                }
                
                // Reset light accumulation periodically (simulate new "day")
                if (lightAccumMin >= target + 2) {
                    lightAccumMin = 0;
                    System.out.println("=== New Day Started ===");
                }
                
                Thread.sleep(1000); // Update every second
                
            }
            
        } catch (IOException | InterruptedException e) {
            System.err.println("Bridge error: " + e.getMessage());
        }
    }
}