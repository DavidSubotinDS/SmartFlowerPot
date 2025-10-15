import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.*;
import java.net.*;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Real-Time Plant Monitor GUI - Connects to ESP32 via Network or File
 * This version can connect to:
 * 1. Wokwi simulator via network bridge
 * 2. Real ESP32 via WiFi/network
 * 3. File monitoring for serial data
 */
public class NetworkPlantMonitorGUI extends JFrame {
    
    // Current sensor data (volatile for thread safety)
    private volatile float currentSoilPct = 0;
    private volatile int currentRawLdr = 0;
    private volatile int currentLightMin = 0;
    private volatile int currentTarget = 8;
    private volatile boolean needWater = false;
    private volatile boolean needLight = false;
    private volatile boolean isConnected = false;
    
    // UI Components
    private JLabel overallStatusLabel;
    private JPanel statusIndicator;
    private JLabel soilMoistureValue;
    private JLabel soilMoistureStatus;
    private JLabel lightLevelValue;
    private JLabel lightLevelStatus;
    private JLabel rawSensorValues;
    private JTextField connectionField;
    private JButton connectButton;
    private JButton disconnectButton;
    private JLabel connectionStatus;
    private JComboBox<String> connectionType;
    
    // Data processing
    private ConcurrentLinkedQueue<String> dataQueue = new ConcurrentLinkedQueue<>();
    private Pattern dataPattern = Pattern.compile(
        "Soil=(\\d+) \\(([\\d.]+)%\\), LDR=(\\d+), LightMin=(\\d+)/(\\d+), Water=([01]), Light=([01])"
    );
    
    // Network/File connection
    private Socket networkSocket;
    private BufferedReader dataReader;
    private Timer connectionTimer;
    
    // Colors
    private static final Color DARK_BG = new Color(26, 26, 26);
    private static final Color CARD_BG = new Color(42, 42, 42);
    private static final Color ACCENT_BG = new Color(58, 58, 58);
    private static final Color TEXT_PRIMARY = Color.WHITE;
    private static final Color TEXT_SECONDARY = new Color(170, 170, 170);
    private static final Color STATUS_GOOD = new Color(76, 175, 80);
    private static final Color STATUS_WARNING = new Color(255, 152, 0);
    private static final Color STATUS_ERROR = new Color(244, 67, 54);
    private static final Color CONNECTED = new Color(0, 200, 0);
    private static final Color DISCONNECTED = new Color(200, 0, 0);
    
    public NetworkPlantMonitorGUI() {
        setTitle("🌱 Real-Time Plant Monitor Pro - ESP32/Wokwi");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        
        createUI();
        startDataProcessor();
        
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }
    
    private void createUI() {
        setBackground(DARK_BG);
        
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(new EmptyBorder(20, 30, 30, 30));
        mainPanel.setBackground(DARK_BG);
        
        // Header
        JLabel titleLabel = createLabel("🔴 LIVE Plant Monitor Pro", 22, TEXT_PRIMARY, Font.BOLD);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        // Connection panel
        JPanel connectionPanel = createConnectionPanel();
        
        // Instructions panel
        JPanel instructionsPanel = createInstructionsPanel();
        
        // Overall status section
        JPanel statusSection = createStatusSection();
        
        // Metrics section  
        JPanel metricsSection = createMetricsSection();
        
        // Raw sensor data
        JPanel rawDataSection = createRawDataSection();
        
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createVerticalStrut(15));
        mainPanel.add(connectionPanel);
        mainPanel.add(Box.createVerticalStrut(10));
        mainPanel.add(instructionsPanel);
        mainPanel.add(Box.createVerticalStrut(20));
        mainPanel.add(statusSection);
        mainPanel.add(Box.createVerticalStrut(20));
        mainPanel.add(metricsSection);
        mainPanel.add(Box.createVerticalStrut(15));
        mainPanel.add(rawDataSection);
        
        add(mainPanel);
    }
    
    private JPanel createConnectionPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new FlowLayout(FlowLayout.CENTER));
        panel.setBackground(CARD_BG);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(68, 68, 68), 1),
            new EmptyBorder(15, 20, 15, 20)
        ));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        
        JLabel typeLabel = createLabel("Connection:", 14, TEXT_SECONDARY, Font.PLAIN);
        
        connectionType = new JComboBox<>(new String[]{
            "Wokwi Network Bridge", 
            "ESP32 WiFi IP", 
            "File Monitor"
        });
        connectionType.setBackground(ACCENT_BG);
        connectionType.setForeground(TEXT_PRIMARY);
        
        connectionField = new JTextField("192.168.1.100:8080", 15);
        connectionField.setBackground(ACCENT_BG);
        connectionField.setForeground(TEXT_PRIMARY);
        connectionField.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        
        connectButton = createStyledButton("Connect", STATUS_GOOD, 12);
        connectButton.addActionListener(e -> connectToSource());
        
        disconnectButton = createStyledButton("Disconnect", STATUS_ERROR, 12);
        disconnectButton.addActionListener(e -> disconnect());
        disconnectButton.setEnabled(false);
        
        connectionStatus = createLabel("Disconnected", 14, DISCONNECTED, Font.BOLD);
        
        // Add connection type change listener
        connectionType.addActionListener(e -> updateConnectionField());
        updateConnectionField(); // Set initial value
        
        panel.add(typeLabel);
        panel.add(connectionType);
        panel.add(Box.createHorizontalStrut(8));
        panel.add(connectionField);
        panel.add(Box.createHorizontalStrut(10));
        panel.add(connectButton);
        panel.add(Box.createHorizontalStrut(5));
        panel.add(disconnectButton);
        panel.add(Box.createHorizontalStrut(15));
        panel.add(connectionStatus);
        
        return panel;
    }
    
    private JPanel createInstructionsPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(40, 40, 60));
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(80, 80, 120), 1),
            new EmptyBorder(10, 15, 10, 15)
        ));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        
        JLabel title = createLabel("Quick Setup Instructions:", 12, new Color(150, 200, 255), Font.BOLD);
        JLabel line1 = createLabel("1. For Wokwi: Start your ESP32 simulation and use network bridge", 11, TEXT_SECONDARY, Font.PLAIN);
        JLabel line2 = createLabel("2. For Real ESP32: Add WiFi code to send data to this IP:PORT", 11, TEXT_SECONDARY, Font.PLAIN);
        JLabel line3 = createLabel("3. Or use File Monitor to read serial output from a text file", 11, TEXT_SECONDARY, Font.PLAIN);
        
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        line1.setAlignmentX(Component.LEFT_ALIGNMENT);
        line2.setAlignmentX(Component.LEFT_ALIGNMENT);
        line3.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        panel.add(title);
        panel.add(line1);
        panel.add(line2);
        panel.add(line3);
        
        return panel;
    }
    
    private void updateConnectionField() {
        String selected = (String) connectionType.getSelectedItem();
        if (selected.contains("Wokwi")) {
            connectionField.setText("localhost:8080");
        } else if (selected.contains("WiFi")) {
            connectionField.setText("192.168.1.100:8080");
        } else {
            connectionField.setText("C:/temp/esp32_output.txt");
        }
    }
    
    private JPanel createStatusSection() {
        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBackground(CARD_BG);
        section.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(68, 68, 68), 1),
            new EmptyBorder(25, 30, 25, 30)
        ));
        section.setMaximumSize(new Dimension(450, 180));
        
        statusIndicator = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                int size = 70;
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                
                Color statusColor = STATUS_GOOD;
                if (needWater && needLight) {
                    statusColor = STATUS_ERROR;
                } else if (needWater || needLight) {
                    statusColor = STATUS_WARNING;
                }
                
                // Add pulsing effect if connected
                if (isConnected) {
                    long time = System.currentTimeMillis();
                    float alpha = 0.7f + 0.3f * (float) Math.sin(time / 500.0);
                    g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
                }
                
                g2d.setColor(statusColor);
                g2d.fillOval(x, y, size, size);
                g2d.setColor(statusColor.brighter());
                g2d.setStroke(new BasicStroke(3));
                g2d.drawOval(x, y, size, size);
                
                g2d.dispose();
            }
        };
        statusIndicator.setBackground(CARD_BG);
        statusIndicator.setPreferredSize(new Dimension(90, 90));
        statusIndicator.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        overallStatusLabel = createLabel("Waiting for Data...", 24, TEXT_PRIMARY, Font.BOLD);
        overallStatusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel subtitle = createLabel("Real-Time ESP32 Data", 14, TEXT_SECONDARY, Font.PLAIN);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        section.add(statusIndicator);
        section.add(Box.createVerticalStrut(12));
        section.add(overallStatusLabel);
        section.add(Box.createVerticalStrut(5));
        section.add(subtitle);
        
        return section;
    }
    
    private JPanel createMetricsSection() {
        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBackground(DARK_BG);
        
        JPanel soilCard = createMetricCard("H2O", "Soil Moisture", "0%", "Waiting...", new Color(33, 150, 243));
        JPanel lightCard = createMetricCard("SUN", "Light Progress", "0/8 min", "Collecting...", new Color(255, 152, 0));
        
        section.add(soilCard);
        section.add(Box.createVerticalStrut(12));
        section.add(lightCard);
        
        return section;
    }
    
    private JPanel createRawDataSection() {
        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBackground(CARD_BG);
        section.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(68, 68, 68), 1),
            new EmptyBorder(15, 20, 15, 20)
        ));
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        
        JLabel title = createLabel("Raw Sensor Data (ESP32)", 12, TEXT_SECONDARY, Font.PLAIN);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        rawSensorValues = createLabel("Soil ADC: 0, LDR ADC: 0", 14, TEXT_PRIMARY, Font.PLAIN);
        rawSensorValues.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        section.add(title);
        section.add(Box.createVerticalStrut(5));
        section.add(rawSensorValues);
        
        return section;
    }
    
    private JPanel createMetricCard(String icon, String title, String value, String status, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(68, 68, 68), 1),
            new EmptyBorder(18, 20, 18, 20)
        ));
        card.setMaximumSize(new Dimension(450, 75));
        card.setPreferredSize(new Dimension(450, 75));
        
        JLabel iconLabel = createLabel(icon, 18, TEXT_PRIMARY, Font.BOLD);
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        iconLabel.setPreferredSize(new Dimension(50, 40));
        
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(CARD_BG);
        
        JLabel titleLabel = createLabel(title, 13, TEXT_SECONDARY, Font.PLAIN);
        JLabel valueLabel = createLabel(value, 18, TEXT_PRIMARY, Font.BOLD);
        JLabel statusLabel = createLabel(status, 13, accentColor, Font.BOLD);
        
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        contentPanel.add(titleLabel);
        contentPanel.add(Box.createVerticalStrut(2));
        contentPanel.add(valueLabel);
        contentPanel.add(Box.createVerticalStrut(2));
        contentPanel.add(statusLabel);
        
        // Store references
        if (title.contains("Soil")) {
            soilMoistureValue = valueLabel;
            soilMoistureStatus = statusLabel;
        } else if (title.contains("Light")) {
            lightLevelValue = valueLabel;
            lightLevelStatus = statusLabel;
        }
        
        card.add(iconLabel, BorderLayout.WEST);
        card.add(contentPanel, BorderLayout.CENTER);
        
        return card;
    }
    
    private void connectToSource() {
        String selected = (String) connectionType.getSelectedItem();
        String address = connectionField.getText().trim();
        
        try {
            if (selected.contains("File")) {
                connectToFile(address);
            } else {
                connectToNetwork(address);
            }
            
            connectButton.setEnabled(false);
            disconnectButton.setEnabled(true);
            connectionField.setEnabled(false);
            connectionType.setEnabled(false);
            isConnected = true;
            
            connectionStatus.setText("Connected");
            connectionStatus.setForeground(CONNECTED);
            
            JOptionPane.showMessageDialog(this,
                "Connected successfully!\\n\\n" +
                "Now adjust your ESP32 sensors:\\n" +
                "• Move potentiometer (soil sensor)\\n" +
                "• Cover/uncover LDR (light sensor)\\n" +
                "• Watch real-time updates!",
                "Connection Success", JOptionPane.INFORMATION_MESSAGE);
                
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, 
                "Connection failed: " + e.getMessage() + "\\n\\n" +
                "Make sure your ESP32 is running and accessible!",
                "Connection Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void connectToNetwork(String address) throws Exception {
        String[] parts = address.split(":");
        String host = parts[0];
        int port = parts.length > 1 ? Integer.parseInt(parts[1]) : 8080;
        
        networkSocket = new Socket(host, port);
        dataReader = new BufferedReader(new InputStreamReader(networkSocket.getInputStream()));
        startNetworkReader();
    }
    
    private void connectToFile(String filePath) throws Exception {
        File file = new File(filePath);
        if (!file.exists()) {
            file.createNewFile(); // Create file if it doesn't exist
        }
        
        dataReader = new BufferedReader(new FileReader(file));
        startFileMonitor();
    }
    
    private void startNetworkReader() {
        Thread readerThread = new Thread(() -> {
            try {
                String line;
                while ((line = dataReader.readLine()) != null && isConnected) {
                    dataQueue.offer(line);
                }
            } catch (IOException e) {
                if (isConnected) {
                    SwingUtilities.invokeLater(() -> {
                        connectionStatus.setText("Connection Lost");
                        connectionStatus.setForeground(STATUS_ERROR);
                    });
                }
            }
        });
        readerThread.setDaemon(true);
        readerThread.start();
    }
    
    private void startFileMonitor() {
        connectionTimer = new Timer();
        connectionTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                try {
                    String line;
                    while ((line = dataReader.readLine()) != null && isConnected) {
                        dataQueue.offer(line);
                    }
                } catch (IOException e) {
                    // File might be temporarily locked, continue monitoring
                }
            }
        }, 0, 500); // Check file every 500ms
    }
    
    private void disconnect() {
        isConnected = false;
        
        try {
            if (dataReader != null) dataReader.close();
            if (networkSocket != null) networkSocket.close();
            if (connectionTimer != null) connectionTimer.cancel();
            
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        connectButton.setEnabled(true);
        disconnectButton.setEnabled(false);
        connectionField.setEnabled(true);
        connectionType.setEnabled(true);
        
        connectionStatus.setText("Disconnected");
        connectionStatus.setForeground(DISCONNECTED);
    }
    
    private void startDataProcessor() {
        Timer timer = new Timer();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                SwingUtilities.invokeLater(() -> {
                    processIncomingData();
                    updateUI();
                });
            }
        }, 0, 100);  // Process data every 100ms for real-time updates
    }
    
    private void processIncomingData() {
        String line;
        while ((line = dataQueue.poll()) != null) {
            Matcher matcher = dataPattern.matcher(line);
            if (matcher.find()) {
                try {
                    int rawSoil = Integer.parseInt(matcher.group(1));
                    currentSoilPct = Float.parseFloat(matcher.group(2));
                    currentRawLdr = Integer.parseInt(matcher.group(3));
                    currentLightMin = Integer.parseInt(matcher.group(4));
                    currentTarget = Integer.parseInt(matcher.group(5));
                    needWater = "1".equals(matcher.group(6));
                    needLight = "1".equals(matcher.group(7));
                    
                    rawSensorValues.setText(String.format("Soil ADC: %d, LDR ADC: %d, Live Updates: %s", 
                        rawSoil, currentRawLdr, isConnected ? "ACTIVE" : "STOPPED"));
                    
                } catch (NumberFormatException e) {
                    // Skip malformed data
                }
            }
        }
    }
    
    private void updateUI() {
        // Update soil moisture
        soilMoistureValue.setText(String.format("%.1f%%", currentSoilPct));
        String soilStatus = needWater ? "Water Needed!" : "Good";
        soilMoistureStatus.setText(soilStatus);
        soilMoistureStatus.setForeground(needWater ? STATUS_ERROR : STATUS_GOOD);
        
        // Update light level  
        lightLevelValue.setText(String.format("%d/%d min", currentLightMin, currentTarget));
        String lightStatus = needLight ? "More Light Needed!" : "Target Met";
        lightLevelStatus.setText(lightStatus);
        lightLevelStatus.setForeground(needLight ? STATUS_WARNING : STATUS_GOOD);
        
        // Update overall status
        if (!needWater && !needLight) {
            overallStatusLabel.setText("Excellent");
        } else if (needWater && needLight) {
            overallStatusLabel.setText("Critical Care Needed");
        } else if (needWater) {
            overallStatusLabel.setText("Water Plant Now");
        } else {
            overallStatusLabel.setText("Needs More Light");
        }
        
        statusIndicator.repaint();
    }
    
    // Helper methods
    private JButton createStyledButton(String text, Color bgColor, int fontSize) {
        JButton button = new JButton(text);
        button.setBackground(bgColor);
        button.setForeground(TEXT_PRIMARY);
        button.setBorderPainted(false);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fontSize));
        button.setBorder(new EmptyBorder(8, 15, 8, 15));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }
    
    private JLabel createLabel(String text, int fontSize, Color color, int style) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(Font.SANS_SERIF, style, fontSize));
        label.setForeground(color);
        return label;
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                System.setProperty("awt.useSystemAAFontSettings", "on");
                System.setProperty("swing.aatext", "true");
            } catch (Exception e) {
                // Ignore
            }
            
            new NetworkPlantMonitorGUI();
        });
    }
}