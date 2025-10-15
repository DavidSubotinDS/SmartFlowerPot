package com.plantmonitor;

import com.plantmonitor.model.PlantProfile;
import com.plantmonitor.model.SensorReading;
import com.plantmonitor.model.Status;
import com.plantmonitor.service.*;
import com.plantmonitor.ui.ManageProfilesDialog;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import com.fazecast.jSerialComm.SerialPort;

import java.net.URL;
//import java.time.LocalDateTime;
//import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Main controller for the Plant Monitor application
 */
public class MainController implements Initializable {
    
    // Serial connection controls
    @FXML private ComboBox<SerialPortItem> serialPortCombo;
    @FXML private Button refreshPortsBtn;
    @FXML private Button connectBtn;
    @FXML private Button simulationBtn;
    @FXML private Label connectionStatus;
    @FXML private CheckBox pauseCheckBox;
    
    // Plant profile controls
    @FXML private ComboBox<PlantProfile> profileCombo;
    @FXML private Button manageProfilesBtn;
    @FXML private Label soilRangeLabel;
    @FXML private Label lightRangeLabel;
    @FXML private Slider soilMinSlider;
    @FXML private Slider soilMaxSlider;
    @FXML private Slider lightMinSlider;
    @FXML private Slider lightMaxSlider;
    @FXML private Label soilMinLabel;
    @FXML private Label soilMaxLabel;
    @FXML private Label lightMinLabel;
    @FXML private Label lightMaxLabel;
    
    // Dashboard controls
    @FXML private Label soilValueLabel;
    @FXML private Label soilStatusLabel;
    @FXML private ProgressBar soilProgressBar;
    @FXML private Label lightValueLabel;
    @FXML private Label lightStatusLabel;
    @FXML private ProgressBar lightProgressBar;
    @FXML private LineChart<Number, Number> soilChart;
    @FXML private LineChart<Number, Number> lightChart;
    @FXML private VBox alertBanner;
    @FXML private Label alertMessage;
    @FXML private Button dismissAlertBtn;
    
    // Services
    private SerialService serialService;
    private ConfigStore configStore;
    private ConfigStore.Config config;
    private StatusEvaluator statusEvaluator;
    private NotificationService notificationService;
    
    // Data management
    private final Queue<SensorReading> recentReadings = new ConcurrentLinkedQueue<>();
    private final int MAX_CHART_POINTS = 60; // 60 seconds of data
    private Timeline uiUpdateTimeline;
    private XYChart.Series<Number, Number> soilSeries;
    private XYChart.Series<Number, Number> lightSeries;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializeServices();
        initializeUI();
        loadConfiguration();
        startUIUpdateTimer();
    }
    
    private void initializeServices() {
        serialService = new SerialService();
        configStore = new ConfigStore();
        statusEvaluator = new StatusEvaluator();
        notificationService = new NotificationService();
        
        // Setup service callbacks
        serialService.setReadingCallback(this::onSensorReading);
        serialService.setErrorCallback(this::onSerialError);
        serialService.setConnectionCallback(this::onConnectionChanged);
        
        statusEvaluator.setNotificationCallback(notificationService::sendNotification);
    }
    
    private void initializeUI() {
        // Initialize charts
        setupCharts();
        
        // Setup serial port controls
        refreshSerialPorts();
        connectBtn.setOnAction(e -> toggleConnection());
        simulationBtn.setOnAction(e -> startSimulation());
        refreshPortsBtn.setOnAction(e -> refreshSerialPorts());
        pauseCheckBox.setOnAction(e -> serialService.setPaused(pauseCheckBox.isSelected()));
        
        // Setup profile controls
        manageProfilesBtn.setOnAction(e -> showManageProfilesDialog());
        profileCombo.setOnAction(e -> onProfileChanged());
        
        // Setup threshold sliders
        setupThresholdSliders();
        
        // Setup alert banner
        alertBanner.setVisible(false);
        dismissAlertBtn.setOnAction(e -> alertBanner.setVisible(false));
        
        // Initial UI state
        updateConnectionUI(false);
    }
    
    private void setupCharts() {
        // Setup soil chart
        soilSeries = new XYChart.Series<>();
        soilSeries.setName("Soil Moisture %");
        soilChart.getData().add(soilSeries);
        soilChart.setCreateSymbols(false);
        soilChart.setLegendVisible(false);
        
        // Setup light chart
        lightSeries = new XYChart.Series<>();
        lightSeries.setName("Light %");
        lightChart.getData().add(lightSeries);
        lightChart.setCreateSymbols(false);
        lightChart.setLegendVisible(false);
        
        // Configure axes
        NumberAxis soilXAxis = (NumberAxis) soilChart.getXAxis();
        NumberAxis lightXAxis = (NumberAxis) lightChart.getXAxis();
        soilXAxis.setAutoRanging(false);
        lightXAxis.setAutoRanging(false);
        soilXAxis.setLowerBound(0);
        soilXAxis.setUpperBound(60);
        lightXAxis.setLowerBound(0);
        lightXAxis.setUpperBound(60);
    }
    
    private void setupThresholdSliders() {
        // Soil sliders
        soilMinSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            soilMinLabel.setText(String.format("%.0f%%", newVal.doubleValue()));
            updateProfileThresholds();
        });
        
        soilMaxSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            soilMaxLabel.setText(String.format("%.0f%%", newVal.doubleValue()));
            updateProfileThresholds();
        });
        
        // Light sliders
        lightMinSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            lightMinLabel.setText(String.format("%.0f%%", newVal.doubleValue()));
            updateProfileThresholds();
        });
        
        lightMaxSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            lightMaxLabel.setText(String.format("%.0f%%", newVal.doubleValue()));
            updateProfileThresholds();
        });
    }
    
    private void loadConfiguration() {
        config = configStore.loadConfig();
        
        // Load profiles into combo box
        ObservableList<PlantProfile> profiles = FXCollections.observableList(config.getProfiles());
        profileCombo.setItems(profiles);
        
        // Select last used profile
        if (config.getLastSelectedProfile() != null) {
            PlantProfile lastProfile = config.findProfileByName(config.getLastSelectedProfile());
            if (lastProfile != null) {
                profileCombo.setValue(lastProfile);
            }
        }
        
        // Select first profile if none selected
        if (profileCombo.getValue() == null && !profiles.isEmpty()) {
            profileCombo.setValue(profiles.get(0));
        }
        
        // Select last used serial port
        if (config.getLastUsedSerialPort() != null) {
            serialPortCombo.getItems().stream()
                .filter(item -> item.getPortName().equals(config.getLastUsedSerialPort()))
                .findFirst()
                .ifPresent(item -> serialPortCombo.setValue(item));
        }
        
        updateProfileUI();
    }
    
    private void refreshSerialPorts() {
        SerialPort[] ports = serialService.getAvailablePorts();
        ObservableList<SerialPortItem> portItems = FXCollections.observableArrayList();
        
        for (SerialPort port : ports) {
            portItems.add(new SerialPortItem(port));
        }
        
        serialPortCombo.setItems(portItems);
        
        if (!portItems.isEmpty() && serialPortCombo.getValue() == null) {
            serialPortCombo.setValue(portItems.get(0));
        }
    }
    
    private void toggleConnection() {
        if (serialService.isConnected()) {
            serialService.disconnect();
        } else {
            SerialPortItem selectedPort = serialPortCombo.getValue();
            if (selectedPort != null) {
                serialService.connect(selectedPort.getPortName());
            }
        }
    }
    
    private void startSimulation() {
        if (serialService.isConnected()) {
            serialService.disconnect();
        }
        serialService.startSimulation();
    }
    
    private void onConnectionChanged(boolean connected) {
        Platform.runLater(() -> updateConnectionUI(connected));
        
        if (connected) {
            // Save last used port
            SerialPortItem selectedPort = serialPortCombo.getValue();
            if (selectedPort != null) {
                config.setLastUsedSerialPort(selectedPort.getPortName());
                configStore.saveConfig(config);
            }
        }
    }
    
    private void updateConnectionUI(boolean connected) {
        connectBtn.setText(connected ? "Disconnect" : "Connect");
        connectionStatus.setText(connected ? "Connected" : "Disconnected");
        connectionStatus.getStyleClass().removeAll("status-ok", "status-error");
        connectionStatus.getStyleClass().add(connected ? "status-ok" : "status-error");
        
        serialPortCombo.setDisable(connected);
        refreshPortsBtn.setDisable(connected);
        pauseCheckBox.setDisable(!connected);
    }
    
    private void onProfileChanged() {
        PlantProfile selectedProfile = profileCombo.getValue();
        if (selectedProfile != null) {
            config.setLastSelectedProfile(selectedProfile.getName());
            configStore.saveConfig(config);
            statusEvaluator.reset();
            updateProfileUI();
        }
    }
    
    private void updateProfileUI() {
        PlantProfile profile = profileCombo.getValue();
        if (profile == null) return;
        
        // Update range labels
        soilRangeLabel.setText(String.format("Soil: %.0f%% - %.0f%%", 
            profile.getSoilOk().min(), profile.getSoilOk().max()));
        lightRangeLabel.setText(String.format("Light: %.0f%% - %.0f%%",
            profile.getLightOk().min(), profile.getLightOk().max()));
        
        // Update sliders
        soilMinSlider.setValue(profile.getSoilOk().min());
        soilMaxSlider.setValue(profile.getSoilOk().max());
        lightMinSlider.setValue(profile.getLightOk().min());
        lightMaxSlider.setValue(profile.getLightOk().max());
    }
    
    private void updateProfileThresholds() {
        PlantProfile profile = profileCombo.getValue();
        if (profile == null) return;
        
        // Update profile with new threshold values
        profile.setSoilOk(new com.plantmonitor.model.Range(
            soilMinSlider.getValue(), soilMaxSlider.getValue()));
        profile.setLightOk(new com.plantmonitor.model.Range(
            lightMinSlider.getValue(), lightMaxSlider.getValue()));
        
        // Save configuration
        configStore.saveConfig(config);
        
        // Reset status evaluator to re-evaluate with new thresholds
        statusEvaluator.reset();
        
        // Update UI
        updateProfileUI();
    }
    
    private void onSensorReading(SensorReading reading) {
        Platform.runLater(() -> {
            recentReadings.offer(reading);
            
            // Trim to keep only recent readings
            while (recentReadings.size() > MAX_CHART_POINTS) {
                recentReadings.poll();
            }
            
            // Evaluate status
            PlantProfile profile = profileCombo.getValue();
            if (profile != null) {
                statusEvaluator.evaluate(reading, profile);
            }
        });
    }
    
    private void onSerialError(String error) {
        Platform.runLater(() -> {
            alertMessage.setText("Serial Error: " + error);
            alertBanner.setVisible(true);
        });
    }
    
    private void updateUI() {
        if (recentReadings.isEmpty()) return;
        
        // Get the most recent reading
        SensorReading latest = null;
        for (SensorReading reading : recentReadings) {
            latest = reading;
        }
        if (latest == null) return;
        
        PlantProfile profile = profileCombo.getValue();
        if (profile == null) return;
        
        // Update values and progress bars
        soilValueLabel.setText(String.format("%.1f%%", latest.soilPct()));
        lightValueLabel.setText(String.format("%.1f%%", latest.lightPct()));
        
        soilProgressBar.setProgress(latest.soilPct() / 100.0);
        lightProgressBar.setProgress(latest.lightPct() / 100.0);
        
        // Update status labels
        Status soilStatus = statusEvaluator.getCurrentSoilStatus();
        Status lightStatus = statusEvaluator.getCurrentLightStatus();
        
        soilStatusLabel.setText(soilStatus.getSoilDisplayText());
        lightStatusLabel.setText(lightStatus.getLightDisplayText());
        
        soilStatusLabel.getStyleClass().removeAll("status-low", "status-ok", "status-high");
        soilStatusLabel.getStyleClass().add(soilStatus.getStyleClass());
        
        lightStatusLabel.getStyleClass().removeAll("status-low", "status-ok", "status-high");
        lightStatusLabel.getStyleClass().add(lightStatus.getStyleClass());
        
        // Update charts
        updateCharts();
    }
    
    private void updateCharts() {
        soilSeries.getData().clear();
        lightSeries.getData().clear();
        
        long now = System.currentTimeMillis();
        //int secondsAgo = 0;
        
        for (SensorReading reading : recentReadings) {
            long ageMs = now - reading.ts();
            double secondsFromNow = MAX_CHART_POINTS - (ageMs / 1000.0);
            
            if (secondsFromNow >= 0) {
                soilSeries.getData().add(new XYChart.Data<>(secondsFromNow, reading.soilPct()));
                lightSeries.getData().add(new XYChart.Data<>(secondsFromNow, reading.lightPct()));
            }
        }
    }
    
    private void startUIUpdateTimer() {
        uiUpdateTimeline = new Timeline(new KeyFrame(Duration.millis(500), e -> updateUI()));
        uiUpdateTimeline.setCycleCount(Timeline.INDEFINITE);
        uiUpdateTimeline.play();
    }
    
    private void showManageProfilesDialog() {
        ManageProfilesDialog dialog = new ManageProfilesDialog(config);
        dialog.showAndWait().ifPresent(profiles -> {
            config.setProfiles(new ArrayList<>(profiles));
            configStore.saveConfig(config);
            
            // Update profile combo box
            PlantProfile selectedProfile = profileCombo.getValue();
            ObservableList<PlantProfile> newProfiles = FXCollections.observableList(config.getProfiles());
            profileCombo.setItems(newProfiles);
            
            // Restore selection if profile still exists
            if (selectedProfile != null) {
                PlantProfile updatedProfile = config.findProfileByName(selectedProfile.getName());
                if (updatedProfile != null) {
                    profileCombo.setValue(updatedProfile);
                } else if (!newProfiles.isEmpty()) {
                    profileCombo.setValue(newProfiles.get(0));
                }
            }
            
            updateProfileUI();
        });
    }
    
    public void shutdown() {
        if (uiUpdateTimeline != null) {
            uiUpdateTimeline.stop();
        }
        
        if (serialService != null) {
            serialService.disconnect();
        }
        
        if (notificationService != null) {
            notificationService.cleanup();
        }
    }
    
    /**
     * Wrapper class for serial port combo box items
     */
    private static class SerialPortItem {
        private final SerialPort port;
        
        public SerialPortItem(SerialPort port) {
            this.port = port;
        }
        
        public String getPortName() {
            return port.getSystemPortName();
        }
        
        @Override
        public String toString() {
            return port.getSystemPortName() + " - " + port.getDescriptivePortName();
        }
    }
}