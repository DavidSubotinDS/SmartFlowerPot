import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.*;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.ConcurrentLinkedQueue;
import gnu.io.*;
import java.util.Enumeration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Real-Time Plant Monitor GUI with Serial Communication to ESP32/Wokwi
 * Connects to your ESP32 hardware or Wokwi simulator via serial port
 */
public class RealTimePlantMonitorGUI extends JFrame {
    
    // Plant profiles (matching your ESP32 code)
    private static class PlantProfile {
        String name;
        int soilMin;
        int lightTarget;
        int ldrThreshold;
        
        PlantProfile(String name, int soilMin, int lightTarget, int ldrThreshold) {
            this.name = name;
            this.soilMin = soilMin;
            this.lightTarget = lightTarget;
            this.ldrThreshold = ldrThreshold;
        }
        
        @Override
        public String toString() {
            return name;
        }
    }
    
    // Matching your ESP32 profiles exactly
    private static final PlantProfile[] profiles = {
        new PlantProfile("Sukulent/Kaktus", 30, 8, 2800),
        new PlantProfile("Sobna zelenica", 40, 6, 2600),
        new PlantProfile("Zacinsko bilje", 45, 10, 3000)
    };
    
    // Serial communication
    private SerialPort serialPort;
    private BufferedReader serialInput;
    private PrintWriter serialOutput;
    private ConcurrentLinkedQueue<String> serialData = new ConcurrentLinkedQueue<>();
    
    // UI Components
    private JLabel overallStatusLabel;
    private JPanel statusIndicator;
    private JLabel soilMoistureValue;
    private JLabel soilMoistureStatus;
    private JLabel lightLevelValue;
    private JLabel lightLevelStatus;
    private JLabel rawSensorValues;
    private JComboBox<String> portSelector;
    private JButton connectButton;
    private JButton disconnectButton;
    private JLabel connectionStatus;
    
    // Current sensor data
    private volatile float currentSoilPct = 0;
    private volatile int currentRawLdr = 0;
    private volatile int currentLightMin = 0;
    private volatile int currentTarget = 8;
    private volatile boolean needWater = false;
    private volatile boolean needLight = false;
    
    // Data parsing pattern (matches your ESP32 serial output)
    private Pattern dataPattern = Pattern.compile(
        "Soil=(\\d+) \\(([\\d.]+)%\\), LDR=(\\d+), LightMin=(\\d+)/(\\d+), Water=([01]), Light=([01])"
    );
    
    // Colors (Xiaomi-inspired palette)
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
    
    public RealTimePlantMonitorGUI() {
        setTitle("Real-Time Plant Monitor Pro - ESP32 Connected");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        
        createUI();
        startDataProcessor();
        refreshSerialPorts();
        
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
        
        // Overall status section
        JPanel statusSection = createStatusSection();
        
        // Metrics section  
        JPanel metricsSection = createMetricsSection();
        
        // Raw sensor data
        JPanel rawDataSection = createRawDataSection();
        
        // Add all sections
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createVerticalStrut(15));
        mainPanel.add(connectionPanel);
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
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));
        
        JLabel portLabel = createLabel("Serial Port:", 14, TEXT_SECONDARY, Font.PLAIN);
        
        portSelector = new JComboBox<>();
        portSelector.setBackground(ACCENT_BG);
        portSelector.setForeground(TEXT_PRIMARY);
        portSelector.setPreferredSize(new Dimension(120, 30));
        
        connectButton = createStyledButton("Connect", STATUS_GOOD, 12);
        connectButton.addActionListener(e -> connectToSerial());
        
        disconnectButton = createStyledButton("Disconnect", STATUS_ERROR, 12);
        disconnectButton.addActionListener(e -> disconnectSerial());
        disconnectButton.setEnabled(false);
        
        JButton refreshButton = createStyledButton("Refresh", new Color(96, 125, 139), 12);
        refreshButton.addActionListener(e -> refreshSerialPorts());
        
        connectionStatus = createLabel("Disconnected", 14, DISCONNECTED, Font.BOLD);
        
        panel.add(portLabel);
        panel.add(Box.createHorizontalStrut(8));
        panel.add(portSelector);
        panel.add(Box.createHorizontalStrut(10));
        panel.add(connectButton);
        panel.add(Box.createHorizontalStrut(5));
        panel.add(disconnectButton);
        panel.add(Box.createHorizontalStrut(5));
        panel.add(refreshButton);
        panel.add(Box.createHorizontalStrut(15));
        panel.add(connectionStatus);
        
        return panel;
    }
    
    private JPanel createStatusSection() {
        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBackground(CARD_BG);
        section.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(68, 68, 68), 1),
            new EmptyBorder(25, 30, 25, 30)
        ));
        section.setMaximumSize(new Dimension(400, 180));
        
        // Status indicator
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
        
        // Soil Moisture Card
        JPanel soilCard = createMetricCard("💧", "Soil Moisture", "0%", "Waiting...", new Color(33, 150, 243));
        
        // Light Level Card
        JPanel lightCard = createMetricCard("☀️", "Light Progress", "0/8 min", "Collecting...", new Color(255, 152, 0));
        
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
        card.setMaximumSize(new Dimension(400, 75));
        card.setPreferredSize(new Dimension(400, 75));
        
        // Icon (simplified for compatibility)
        JLabel iconLabel = createLabel(icon.replaceAll("[^A-Za-z0-9 ]", "H2O"), 18, TEXT_PRIMARY, Font.BOLD);
        if (title.contains("Light")) {
            iconLabel.setText("SUN");
        }
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        iconLabel.setPreferredSize(new Dimension(50, 40));
        
        // Content
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(CARD_BG);
        
        JLabel titleLabel = createLabel(title, 13, TEXT_SECONDARY, Font.PLAIN);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JLabel valueLabel = createLabel(value, 18, TEXT_PRIMARY, Font.BOLD);
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JLabel statusLabel = createLabel(status, 13, accentColor, Font.BOLD);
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
    
    private void refreshSerialPorts() {
        portSelector.removeAllItems();
        Enumeration portEnum = CommPortIdentifier.getPortIdentifiers();
        while (portEnum.hasMoreElements()) {
            CommPortIdentifier portId = (CommPortIdentifier) portEnum.nextElement();
            if (portId.getPortType() == CommPortIdentifier.PORT_SERIAL) {
                portSelector.addItem(portId.getName());
            }
        }
        
        // Add common ports for different OS
        portSelector.addItem("COM3");  // Common Windows ESP32 port
        portSelector.addItem("COM4");
        portSelector.addItem("COM5");
        portSelector.addItem("/dev/ttyUSB0");  // Linux
        portSelector.addItem("/dev/ttyACM0");
        portSelector.addItem("/dev/cu.usbserial");  // macOS
    }
    
    private void connectToSerial() {
        String portName = (String) portSelector.getSelectedItem();
        if (portName == null) {
            JOptionPane.showMessageDialog(this, "Please select a serial port!");
            return;
        }
        
        try {
            CommPortIdentifier portId = CommPortIdentifier.getPortIdentifier(portName);
            serialPort = (SerialPort) portId.open("PlantMonitor", 2000);
            serialPort.setSerialPortParams(115200, SerialPort.DATABITS_8, SerialPort.STOPBITS_1, SerialPort.PARITY_NONE);
            
            serialInput = new BufferedReader(new InputStreamReader(serialPort.getInputStream()));
            serialOutput = new PrintWriter(serialPort.getOutputStream(), true);
            
            // Start reading data
            startSerialReader();
            
            // Update UI
            connectButton.setEnabled(false);
            disconnectButton.setEnabled(true);
            portSelector.setEnabled(false);
            connectionStatus.setText("Connected to " + portName);
            connectionStatus.setForeground(CONNECTED);
            
            JOptionPane.showMessageDialog(this, 
                "Connected to ESP32!\\n\\n" +
                "The GUI will now show REAL sensor data from your ESP32.\\n" +
                "Move the potentiometer (soil sensor) and cover the LDR (light sensor) to see live updates!",
                "Connection Success", JOptionPane.INFORMATION_MESSAGE);
                
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Connection failed: " + e.getMessage());
        }
    }
    
    private void disconnectSerial() {
        try {
            if (serialInput != null) serialInput.close();
            if (serialOutput != null) serialOutput.close();
            if (serialPort != null) serialPort.close();
            
            connectButton.setEnabled(true);
            disconnectButton.setEnabled(false);
            portSelector.setEnabled(true);
            connectionStatus.setText("Disconnected");
            connectionStatus.setForeground(DISCONNECTED);
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void startSerialReader() {
        Thread serialThread = new Thread(() -> {
            try {
                String line;
                while ((line = serialInput.readLine()) != null) {
                    serialData.offer(line);
                }
            } catch (IOException e) {
                SwingUtilities.invokeLater(() -> {
                    connectionStatus.setText("Connection Lost");
                    connectionStatus.setForeground(STATUS_ERROR);
                });
            }
        });
        serialThread.setDaemon(true);
        serialThread.start();
    }
    
    private void startDataProcessor() {
        Timer timer = new Timer();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                SwingUtilities.invokeLater(() -> {
                    processSerialData();
                    updateUI();
                });
            }
        }, 0, 100);  // Process data every 100ms for real-time feel
    }
    
    private void processSerialData() {
        String line;
        while ((line = serialData.poll()) != null) {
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
                    
                    // Update raw sensor display
                    rawSensorValues.setText(String.format("Soil ADC: %d, LDR ADC: %d", rawSoil, currentRawLdr));
                    
                } catch (NumberFormatException e) {
                    // Skip malformed data
                }
            }
        }
    }
    
    private void updateUI() {
        // Update soil moisture
        soilMoistureValue.setText(String.format("%.1f%%", currentSoilPct));
        String soilStatus = needWater ? "Too Dry - Water Needed!" : "Good";
        soilMoistureStatus.setText(soilStatus);
        soilMoistureStatus.setForeground(needWater ? STATUS_ERROR : STATUS_GOOD);
        
        // Update light level
        lightLevelValue.setText(String.format("%d/%d min", currentLightMin, currentTarget));
        String lightStatus = needLight ? "Needs More Light!" : "Target Reached";
        lightLevelStatus.setText(lightStatus);
        lightLevelStatus.setForeground(needLight ? STATUS_WARNING : STATUS_GOOD);
        
        // Update overall status
        if (!needWater && !needLight) {
            overallStatusLabel.setText("Excellent");
        } else if (needWater && needLight) {
            overallStatusLabel.setText("Critical - Water & Light!");
        } else if (needWater) {
            overallStatusLabel.setText("Water Needed!");
        } else {
            overallStatusLabel.setText("More Light Needed");
        }
        
        // Repaint status indicator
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
                // Ignore if properties can't be set
            }
            
            new RealTimePlantMonitorGUI();
        });
    }
}