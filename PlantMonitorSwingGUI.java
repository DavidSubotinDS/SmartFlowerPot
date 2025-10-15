import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Random;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Simple Plant Monitor GUI using Swing (no external dependencies)
 * Inspired by Xiaomi Air Purifier interface - clean and modern
 */
public class PlantMonitorSwingGUI extends JFrame {
    
    // Plant profiles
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
        
        @Override
        public String toString() {
            return name;
        }
    }
    
    private static final PlantProfile[] profiles = {
        new PlantProfile("Succulent", 20, 40, 60, 100),
        new PlantProfile("Basil", 45, 70, 50, 90),
        new PlantProfile("Ficus", 35, 60, 40, 80),
        new PlantProfile("Tomato", 50, 75, 70, 100)
    };
    
    // UI Components
    private JLabel overallStatusLabel;
    private JPanel statusIndicator;
    private JLabel soilMoistureValue;
    private JLabel soilMoistureStatus;
    private JLabel lightLevelValue;
    private JLabel lightLevelStatus;
    private JComboBox<PlantProfile> plantSelector;
    private JButton simulationToggle;
    
    // Data
    private PlantProfile selectedProfile = profiles[0];
    private Random random = new Random();
    private Timer dataUpdateTimer;
    private boolean isSimulationRunning = false;
    
    // Colors (Xiaomi-inspired palette)
    private static final Color DARK_BG = new Color(26, 26, 26);
    private static final Color CARD_BG = new Color(42, 42, 42);
    private static final Color ACCENT_BG = new Color(58, 58, 58);
    private static final Color TEXT_PRIMARY = Color.WHITE;
    private static final Color TEXT_SECONDARY = new Color(170, 170, 170);
    private static final Color STATUS_GOOD = new Color(76, 175, 80);
    private static final Color STATUS_WARNING = new Color(255, 152, 0);
    private static final Color STATUS_ERROR = new Color(244, 67, 54);
    
    public PlantMonitorSwingGUI() {
        setTitle("Plant Monitor Pro");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        
        // Use default look and feel
        
        createUI();
        startDataSimulation();
        
        pack();
        setLocationRelativeTo(null); // Center window
        setVisible(true);
    }
    
    private void createUI() {
        setBackground(DARK_BG);
        
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(new EmptyBorder(30, 30, 30, 30));
        mainPanel.setBackground(DARK_BG);
        
        // Header
        JLabel titleLabel = createLabel("Plant Monitor Pro", 24, TEXT_PRIMARY, Font.BOLD);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        // Plant selector
        JPanel selectorPanel = createPlantSelector();
        
        // Overall status section (inspired by Xiaomi interface)
        JPanel statusSection = createStatusSection();
        
        // Metrics section
        JPanel metricsSection = createMetricsSection();
        
        // Control buttons
        JPanel controlsSection = createControlsSection();
        
        // Add spacing between sections
        mainPanel.add(titleLabel);
        mainPanel.add(Box.createVerticalStrut(20));
        mainPanel.add(selectorPanel);
        mainPanel.add(Box.createVerticalStrut(25));
        mainPanel.add(statusSection);
        mainPanel.add(Box.createVerticalStrut(25));
        mainPanel.add(metricsSection);
        mainPanel.add(Box.createVerticalStrut(25));
        mainPanel.add(controlsSection);
        
        add(mainPanel);
    }
    
    private JPanel createPlantSelector() {
        JPanel panel = new JPanel();
        panel.setLayout(new FlowLayout(FlowLayout.CENTER));
        panel.setBackground(DARK_BG);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        
        JLabel label = createLabel("Select Plant Type:", 14, TEXT_SECONDARY, Font.PLAIN);
        
        plantSelector = new JComboBox<>(profiles);
        plantSelector.setSelectedItem(profiles[0]);
        plantSelector.setBackground(ACCENT_BG);
        plantSelector.setForeground(TEXT_PRIMARY);
        plantSelector.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        
        plantSelector.addActionListener(e -> {
            selectedProfile = (PlantProfile) plantSelector.getSelectedItem();
            updateUI();
        });
        
        panel.add(label);
        panel.add(Box.createHorizontalStrut(10));
        panel.add(plantSelector);
        
        return panel;
    }
    
    private JPanel createStatusSection() {
        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBackground(CARD_BG);
        section.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(68, 68, 68), 1),
            new EmptyBorder(30, 30, 30, 30)
        ));
        section.setMaximumSize(new Dimension(350, 200));
        
        // Status indicator circle (like Xiaomi's central display)
        statusIndicator = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                int size = 80;
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                
                g2d.setColor(STATUS_GOOD);
                g2d.fillOval(x, y, size, size);
                g2d.setColor(STATUS_GOOD.brighter());
                g2d.setStroke(new BasicStroke(3));
                g2d.drawOval(x, y, size, size);
                
                g2d.dispose();
            }
        };
        statusIndicator.setBackground(CARD_BG);
        statusIndicator.setPreferredSize(new Dimension(100, 100));
        statusIndicator.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        // Overall status text
        overallStatusLabel = createLabel("Excellent", 28, TEXT_PRIMARY, Font.BOLD);
        overallStatusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JLabel conditionsLabel = createLabel("Plant Health Status", 16, TEXT_SECONDARY, Font.PLAIN);
        conditionsLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        section.add(statusIndicator);
        section.add(Box.createVerticalStrut(15));
        section.add(overallStatusLabel);
        section.add(Box.createVerticalStrut(5));
        section.add(conditionsLabel);
        
        return section;
    }
    
    private JPanel createMetricsSection() {
        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBackground(DARK_BG);
        
        // Soil Moisture Card
        JPanel soilCard = createMetricCard("H2O", "Soil Moisture", "65%", "Good", new Color(33, 150, 243));
        
        // Light Level Card  
        JPanel lightCard = createMetricCard("SUN", "Light Level", "780 lx", "Good", new Color(255, 152, 0));
        
        section.add(soilCard);
        section.add(Box.createVerticalStrut(15));
        section.add(lightCard);
        
        return section;
    }
    
    private JPanel createMetricCard(String icon, String title, String value, String status, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(68, 68, 68), 1),
            new EmptyBorder(20, 20, 20, 20)
        ));
        card.setMaximumSize(new Dimension(350, 80));
        card.setPreferredSize(new Dimension(350, 80));
        
        // Icon
        JLabel iconLabel = createLabel(icon, 20, TEXT_PRIMARY, Font.BOLD);
        iconLabel.setHorizontalAlignment(SwingConstants.CENTER);
        iconLabel.setPreferredSize(new Dimension(50, 40));
        
        // Content
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));
        contentPanel.setBackground(CARD_BG);
        
        JLabel titleLabel = createLabel(title, 14, TEXT_SECONDARY, Font.PLAIN);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JLabel valueLabel = createLabel(value, 20, TEXT_PRIMARY, Font.BOLD);
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JLabel statusLabel = createLabel(status, 14, accentColor, Font.BOLD);
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        contentPanel.add(titleLabel);
        contentPanel.add(Box.createVerticalStrut(2));
        contentPanel.add(valueLabel);
        contentPanel.add(Box.createVerticalStrut(2));
        contentPanel.add(statusLabel);
        
        // Store references for updating
        if (title.equals("Soil Moisture")) {
            soilMoistureValue = valueLabel;
            soilMoistureStatus = statusLabel;
        } else if (title.equals("Light Level")) {
            lightLevelValue = valueLabel;
            lightLevelStatus = statusLabel;
        }
        
        card.add(iconLabel, BorderLayout.WEST);
        card.add(contentPanel, BorderLayout.CENTER);
        
        return card;
    }
    
    private JPanel createControlsSection() {
        JPanel section = new JPanel(new FlowLayout(FlowLayout.CENTER));
        section.setBackground(DARK_BG);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        
        simulationToggle = createStyledButton("Start Simulation", STATUS_GOOD);
        simulationToggle.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!isSimulationRunning) {
                    simulationToggle.setText("Stop Simulation");
                    simulationToggle.setBackground(STATUS_ERROR);
                    isSimulationRunning = true;
                } else {
                    simulationToggle.setText("Start Simulation");
                    simulationToggle.setBackground(STATUS_GOOD);
                    isSimulationRunning = false;
                }
            }
        });
        
        JButton infoButton = createStyledButton("Plant Info", new Color(96, 125, 139));
        infoButton.addActionListener(e -> showInfoDialog());
        
        section.add(simulationToggle);
        section.add(Box.createHorizontalStrut(15));
        section.add(infoButton);
        
        return section;
    }
    
    private JButton createStyledButton(String text, Color bgColor) {
        JButton button = new JButton(text);
        button.setBackground(bgColor);
        button.setForeground(TEXT_PRIMARY);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        button.setBorder(new EmptyBorder(12, 20, 12, 20));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        
        // Add hover effect
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor.brighter());
            }
            
            @Override
            public void mouseExited(java.awt.event.MouseEvent evt) {
                button.setBackground(bgColor);
            }
        });
        
        return button;
    }
    
    private JLabel createLabel(String text, int fontSize, Color color, int style) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(Font.SANS_SERIF, style, fontSize));
        label.setForeground(color);
        return label;
    }
    
    private void showInfoDialog() {
        String message = String.format(
            "About Your %s:\\n\\n" +
            "Plant: %s\\n" +
            "Soil Moisture: %.0f%% - %.0f%%\\n" +
            "Light Level: %.0f%% - %.0f%%\\n\\n" +
            "Use the simulation to see how the monitoring works!",
            selectedProfile.name,
            selectedProfile.name,
            selectedProfile.soilMin, selectedProfile.soilMax,
            selectedProfile.lightMin, selectedProfile.lightMax
        );
        
        JOptionPane.showMessageDialog(this, message, "Plant Monitor Pro", JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void startDataSimulation() {
        dataUpdateTimer = new Timer();
        dataUpdateTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                SwingUtilities.invokeLater(() -> {
                    if (isSimulationRunning) {
                        updateSensorData();
                    }
                    updateUI();
                });
            }
        }, 0, 2000); // Update every 2 seconds
    }
    
    private void updateSensorData() {
        // Generate realistic sensor data with some variation
        double soilVariation = (random.nextGaussian() * 8);
        double lightVariation = (random.nextGaussian() * 10);
        
        double soilPct = selectedProfile.soilMin + 
                        random.nextDouble() * (selectedProfile.soilMax - selectedProfile.soilMin) +
                        soilVariation;
        
        double lightPct = selectedProfile.lightMin + 
                         random.nextDouble() * (selectedProfile.lightMax - selectedProfile.lightMin) +
                         lightVariation;
        
        // Clamp values
        soilPct = Math.max(0, Math.min(100, soilPct));
        lightPct = Math.max(0, Math.min(100, lightPct));
        
        updateMetrics(soilPct, lightPct);
    }
    
    private void updateMetrics(double soilPct, double lightPct) {
        // Update soil moisture
        soilMoistureValue.setText(String.format("%.0f%%", soilPct));
        String soilStatus = evaluateSoilStatus(soilPct);
        soilMoistureStatus.setText(soilStatus);
        soilMoistureStatus.setForeground(getStatusColor(soilStatus));
        
        // Update light level (convert percentage to lux approximation)
        int luxValue = (int)(lightPct * 12);
        lightLevelValue.setText(luxValue + " lx");
        String lightStatus = evaluateLightStatus(lightPct);
        lightLevelStatus.setText(lightStatus);
        lightLevelStatus.setForeground(getStatusColor(lightStatus));
        
        // Update overall status
        updateOverallStatus(soilStatus, lightStatus);
    }
    
    private void updateUI() {
        // Update with default values if simulation isn't running
        if (!isSimulationRunning) {
            double midSoil = (selectedProfile.soilMin + selectedProfile.soilMax) / 2;
            double midLight = (selectedProfile.lightMin + selectedProfile.lightMax) / 2;
            updateMetrics(midSoil, midLight);
        }
    }
    
    private String evaluateSoilStatus(double soilPct) {
        if (soilPct < selectedProfile.soilMin - 5) {
            return "Too Dry";
        } else if (soilPct > selectedProfile.soilMax + 5) {
            return "Too Wet";
        } else {
            return "Good";
        }
    }
    
    private String evaluateLightStatus(double lightPct) {
        if (lightPct < selectedProfile.lightMin - 8) {
            return "Too Dark";
        } else if (lightPct > selectedProfile.lightMax + 8) {
            return "Too Bright";
        } else {
            return "Good";
        }
    }
    
    private void updateOverallStatus(String soilStatus, String lightStatus) {
        if ("Good".equals(soilStatus) && "Good".equals(lightStatus)) {
            overallStatusLabel.setText("Excellent");
            updateStatusIndicator(STATUS_GOOD);
        } else if ("Good".equals(soilStatus) || "Good".equals(lightStatus)) {
            overallStatusLabel.setText("Fair");
            updateStatusIndicator(STATUS_WARNING);
        } else {
            overallStatusLabel.setText("Needs Care");
            updateStatusIndicator(STATUS_ERROR);
        }
    }
    
    private void updateStatusIndicator(final Color color) {
        statusIndicator.removeAll();
        statusIndicator = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();
                g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                int size = 80;
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                
                g2d.setColor(color);
                g2d.fillOval(x, y, size, size);
                g2d.setColor(color.brighter());
                g2d.setStroke(new BasicStroke(3));
                g2d.drawOval(x, y, size, size);
                
                g2d.dispose();
            }
        };
        statusIndicator.setBackground(CARD_BG);
        statusIndicator.setPreferredSize(new Dimension(100, 100));
        statusIndicator.repaint();
    }
    
    private Color getStatusColor(String status) {
        switch (status) {
            case "Good":
                return STATUS_GOOD;
            case "Too Dry":
            case "Too Dark":
                return STATUS_WARNING;
            case "Too Wet":
            case "Too Bright":
                return STATUS_ERROR;
            default:
                return TEXT_SECONDARY;
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Enable anti-aliasing for better text rendering
                System.setProperty("awt.useSystemAAFontSettings", "on");
                System.setProperty("swing.aatext", "true");
            } catch (Exception e) {
                // Ignore if properties can't be set
            }
            
            new PlantMonitorSwingGUI();
        });
    }
}