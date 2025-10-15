import java.util.Scanner;
import java.util.Random;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Simple PlantMonitor Simulator - Tests the core logic without JavaFX
 * Run this to see how the plant monitoring logic works
 */
public class PlantMonitorSimulator {
    private static final Random random = new Random();
    
    // Plant profiles (same as in main app)
    private static class PlantProfile {
        String name;
        double soilMin, soilMax, lightMin, lightMax;
        
        PlantProfile(String name, double soilMin, double soilMax, double lightMin, double lightMax) {
            this.name = name;
            this.soilMin = soilMin;
            this.soilMax = soilMax; 
            this.lightMin = lightMin;
            this.lightMax = lightMax;
        }
    }
    
    private static PlantProfile[] profiles = {
        new PlantProfile("Succulent", 20, 40, 60, 100),
        new PlantProfile("Basil", 45, 70, 50, 90),
        new PlantProfile("Ficus", 35, 60, 40, 80),
        new PlantProfile("Tomato", 50, 75, 70, 100)
    };
    
    public static void main(String[] args) {
        System.out.println("=== Plant Monitor Simulator ===");
        System.out.println("This simulates the ESP32 sensor data and shows how the monitoring works.");
        System.out.println();
        
        Scanner scanner = new Scanner(System.in);
        
        // Select plant profile
        System.out.println("Available plant profiles:");
        for (int i = 0; i < profiles.length; i++) {
            PlantProfile p = profiles[i];
            System.out.printf("%d. %s (Soil: %.0f-%.0f%%, Light: %.0f-%.0f%%)%n", 
                i + 1, p.name, p.soilMin, p.soilMax, p.lightMin, p.lightMax);
        }
        
        System.out.print("Select profile (1-4): ");
        int profileIndex = scanner.nextInt() - 1;
        if (profileIndex < 0 || profileIndex >= profiles.length) {
            profileIndex = 0;
        }
        
        PlantProfile selectedProfile = profiles[profileIndex];
        System.out.printf("Selected: %s%n%n", selectedProfile.name);
        
        // Simulation types
        System.out.println("Simulation options:");
        System.out.println("1. Normal conditions (values within range)");
        System.out.println("2. Dry soil simulation (soil below minimum)");
        System.out.println("3. Overwatered simulation (soil above maximum)");
        System.out.println("4. Low light simulation (light below minimum)");
        System.out.println("5. Too bright simulation (light above maximum)");
        System.out.println("6. Random conditions");
        
        System.out.print("Select simulation (1-6): ");
        int simType = scanner.nextInt();
        
        System.out.println("\\nStarting simulation... (Press Ctrl+C to stop)");
        System.out.println("Time\\t\\tSoil%\\tStatus\\t\\tLight%\\tStatus");
        System.out.println("----\\t\\t----\\t------\\t\\t-----\\t------");
        
        // Run simulation
        while (true) {
            double soilPct = generateSoilValue(simType, selectedProfile);
            double lightPct = generateLightValue(simType, selectedProfile);
            
            String soilStatus = evaluateSoilStatus(soilPct, selectedProfile);
            String lightStatus = evaluateLightStatus(lightPct, selectedProfile);
            
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
            
            System.out.printf("%s\\t%.1f\\t%s\\t\\t%.1f\\t%s%n", 
                timestamp, soilPct, soilStatus, lightPct, lightStatus);
                
            // Show alerts
            if (!"OK".equals(soilStatus) || !"OK".equals(lightStatus)) {
                System.out.printf("  🚨 ALERT: %s needs attention! %s %s%n",
                    selectedProfile.name,
                    !"OK".equals(soilStatus) ? soilStatus : "",
                    !"OK".equals(lightStatus) ? lightStatus : "");
            }
            
            try {
                Thread.sleep(2000); // Update every 2 seconds
            } catch (InterruptedException e) {
                break;
            }
        }
        
        scanner.close();
    }
    
    private static double generateSoilValue(int simType, PlantProfile profile) {
        switch (simType) {
            case 1: // Normal
                return profile.soilMin + random.nextDouble() * (profile.soilMax - profile.soilMin);
            case 2: // Dry
                return Math.max(0, profile.soilMin - random.nextDouble() * 20);
            case 3: // Overwatered
                return Math.min(100, profile.soilMax + random.nextDouble() * 20);
            case 6: // Random
                return random.nextDouble() * 100;
            default: // Other cases, normal soil
                return profile.soilMin + random.nextDouble() * (profile.soilMax - profile.soilMin);
        }
    }
    
    private static double generateLightValue(int simType, PlantProfile profile) {
        switch (simType) {
            case 1: // Normal
                return profile.lightMin + random.nextDouble() * (profile.lightMax - profile.lightMin);
            case 4: // Low light
                return Math.max(0, profile.lightMin - random.nextDouble() * 30);
            case 5: // Too bright
                return Math.min(100, profile.lightMax + random.nextDouble() * 20);
            case 6: // Random
                return random.nextDouble() * 100;
            default: // Other cases, normal light
                return profile.lightMin + random.nextDouble() * (profile.lightMax - profile.lightMin);
        }
    }
    
    private static String evaluateSoilStatus(double soilPct, PlantProfile profile) {
        if (soilPct < profile.soilMin) {
            return "TOO DRY";
        } else if (soilPct > profile.soilMax) {
            return "TOO WET";
        } else {
            return "OK";
        }
    }
    
    private static String evaluateLightStatus(double lightPct, PlantProfile profile) {
        if (lightPct < profile.lightMin) {
            return "TOO DARK";
        } else if (lightPct > profile.lightMax) {
            return "TOO BRIGHT";
        } else {
            return "OK";
        }
    }
}