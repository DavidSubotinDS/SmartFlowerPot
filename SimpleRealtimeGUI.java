import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.*;
import java.util.Timer;
import java.util.TimerTask;

public class SimpleRealtimeGUI {
    private JFrame frame;
    private JLabel soilLabel;
    private JLabel lightLabel;
    private JLabel statusLabel;
    private Timer timer;
    
    public SimpleRealtimeGUI() {
        createGUI();
        startDataMonitoring();
    }
    
    private void createGUI() {
        frame = new JFrame("Plant Monitor - Real Time");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(400, 200);
        frame.setLayout(new GridLayout(4, 1));
        
        soilLabel = new JLabel("Soil Moisture: --");
        lightLabel = new JLabel("Light Level: --");
        statusLabel = new JLabel("Status: Connecting...");
        
        JButton testButton = new JButton("Generate Test Data");
        testButton.addActionListener(e -> generateTestData());
        
        frame.add(soilLabel);
        frame.add(lightLabel);
        frame.add(statusLabel);
        frame.add(testButton);
        
        frame.setVisible(true);
    }
    
    private void startDataMonitoring() {
        timer = new Timer();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                readSensorData();
            }
        }, 0, 1000); // Update every second
    }
    
    private void readSensorData() {
        try {
            File dataFile = new File("sensor_data.txt");
            if (dataFile.exists()) {
                try (BufferedReader reader = new BufferedReader(new FileReader(dataFile))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.startsWith("SENSOR_DATA:")) {
                            final String finalLine = line;
                            SwingUtilities.invokeLater(() -> updateDisplay(finalLine));
                            break;
                        }
                    }
                }
            }
        } catch (IOException e) {
            SwingUtilities.invokeLater(() -> statusLabel.setText("Status: File Error"));
        }
    }
    
    private void updateDisplay(String sensorData) {
        // Parse: "SENSOR_DATA: Soil: 750, Light: 300"
        try {
            String[] parts = sensorData.split(",");
            int soil = Integer.parseInt(parts[0].split(":")[2].trim());
            int light = Integer.parseInt(parts[1].split(":")[1].trim());
            
            // Convert to percentages (rough approximation)
            int soilPercent = (int)((1000 - soil) / 7.0); // Inverted, higher = more moisture
            int lightPercent = (int)(light / 8.0);
            
            soilLabel.setText(String.format("Soil Moisture: %d%% (raw: %d)", soilPercent, soil));
            lightLabel.setText(String.format("Light Level: %d%% (raw: %d)", lightPercent, light));
            statusLabel.setText("Status: Live Data - " + System.currentTimeMillis() % 10000);
        } catch (Exception e) {
            statusLabel.setText("Status: Parse Error");
        }
    }
    
    private void generateTestData() {
        try (PrintWriter writer = new PrintWriter(new FileWriter("sensor_data.txt"))) {
            int testSoil = 400 + (int)(Math.random() * 400);
            int testLight = 200 + (int)(Math.random() * 400);
            writer.println("SENSOR_DATA: Soil: " + testSoil + ", Light: " + testLight);
            writer.println("Status: Test");
        } catch (IOException e) {
            statusLabel.setText("Status: Write Error");
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SimpleRealtimeGUI());
    }
}