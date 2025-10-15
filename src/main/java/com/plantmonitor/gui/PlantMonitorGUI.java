package com.plantmonitor.gui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import javafx.stage.Stage;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

import java.util.Random;

/**
 * Modern PlantMonitor GUI inspired by Xiaomi Air Purifier interface
 */
public class PlantMonitorGUI extends Application {
    
    // Plant profiles (same as simulator)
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
    
    private static final PlantProfile[] profiles = {
        new PlantProfile("Succulent", 20, 40, 60, 100),
        new PlantProfile("Basil", 45, 70, 50, 90),
        new PlantProfile("Ficus", 35, 60, 40, 80),
        new PlantProfile("Tomato", 50, 75, 70, 100)
    };
    
    // UI Components
    private Label overallStatusLabel;
    private Circle statusIndicator;
    private Label soilMoistureValue;
    private Label soilMoistureStatus;
    private Label lightLevelValue;
    private Label lightLevelStatus;
    private ComboBox<String> plantSelector;
    private ToggleButton simulationToggle;
    
    // Data
    private PlantProfile selectedProfile = profiles[0];
    private Random random = new Random();
    private Timeline dataUpdateTimeline;
    private boolean isSimulationRunning = false;
    
    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Plant Monitor Pro");
        
        // Create main layout
        VBox root = createMainLayout();
        
        // Create scene
        Scene scene = new Scene(root, 400, 600);
        scene.getStylesheets().add(getClass().getResource("/plant-monitor.css").toExternalForm());
        
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.show();
        
        // Initialize data updates
        startDataSimulation();
    }
    
    private VBox createMainLayout() {
        VBox root = new VBox(20);
        root.setPadding(new Insets(30));
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: #1a1a1a;");
        
        // Header
        Label titleLabel = new Label("Plant Monitor Pro");
        titleLabel.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: bold;");
        
        // Plant selector
        HBox plantSelectorBox = createPlantSelector();
        
        // Overall status section (inspired by Xiaomi interface)
        VBox statusSection = createStatusSection();
        
        // Metrics section
        VBox metricsSection = createMetricsSection();
        
        // Control buttons
        HBox controlsSection = createControlsSection();
        
        root.getChildren().addAll(
            titleLabel,
            plantSelectorBox,
            statusSection,
            metricsSection,
            controlsSection
        );
        
        return root;
    }
    
    private HBox createPlantSelector() {
        HBox box = new HBox(10);
        box.setAlignment(Pos.CENTER);
        
        Label label = new Label("Plant Type:");
        label.setStyle("-fx-text-fill: #888888; -fx-font-size: 14px;");
        
        plantSelector = new ComboBox<>();
        for (PlantProfile profile : profiles) {
            plantSelector.getItems().add(profile.name);
        }
        plantSelector.setValue(profiles[0].name);
        plantSelector.setStyle("-fx-background-color: #2a2a2a; -fx-text-fill: white;");
        
        plantSelector.setOnAction(e -> {
            String selected = plantSelector.getValue();
            for (PlantProfile profile : profiles) {
                if (profile.name.equals(selected)) {
                    selectedProfile = profile;
                    break;
                }
            }
            updateUI();
        });
        
        box.getChildren().addAll(label, plantSelector);
        return box;
    }
    
    private VBox createStatusSection() {
        VBox section = new VBox(15);
        section.setAlignment(Pos.CENTER);
        section.setPadding(new Insets(20));
        section.setStyle("-fx-background-color: #2a2a2a; -fx-background-radius: 15;");
        
        // Status indicator circle (like Xiaomi's central display)
        statusIndicator = new Circle(60);
        statusIndicator.setFill(Color.web("#4CAF50")); // Good = Green
        statusIndicator.setEffect(new javafx.scene.effect.DropShadow(10, Color.web("#4CAF50")));
        
        // Overall status text
        overallStatusLabel = new Label("Excellent");
        overallStatusLabel.setStyle("-fx-text-fill: white; -fx-font-size: 24px; -fx-font-weight: bold;");
        
        Label conditionsLabel = new Label("Plant Conditions");
        conditionsLabel.setStyle("-fx-text-fill: #888888; -fx-font-size: 14px;");
        
        section.getChildren().addAll(statusIndicator, overallStatusLabel, conditionsLabel);
        return section;
    }
    
    private VBox createMetricsSection() {
        VBox section = new VBox(15);
        section.setAlignment(Pos.CENTER);
        
        // Soil Moisture Card
        VBox soilCard = createMetricCard("💧", "Soil Moisture", "65%", "Good");
        soilMoistureValue = (Label) ((VBox) soilCard.getChildren().get(1)).getChildren().get(0);
        soilMoistureStatus = (Label) ((VBox) soilCard.getChildren().get(1)).getChildren().get(1);
        
        // Light Level Card
        VBox lightCard = createMetricCard("☀️", "Light Level", "780 lx", "Good");
        lightLevelValue = (Label) ((VBox) lightCard.getChildren().get(1)).getChildren().get(0);
        lightLevelStatus = (Label) ((VBox) lightCard.getChildren().get(1)).getChildren().get(1);
        
        section.getChildren().addAll(soilCard, lightCard);
        return section;
    }
    
    private VBox createMetricCard(String icon, String title, String value, String status) {
        VBox card = new VBox(10);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(15));
        card.setStyle("-fx-background-color: #2a2a2a; -fx-background-radius: 10;");
        card.setPrefWidth(340);
        
        // Header with icon and title
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        
        Label iconLabel = new Label(icon);
        iconLabel.setStyle("-fx-font-size: 20px;");
        
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-text-fill: #888888; -fx-font-size: 14px;");
        
        header.getChildren().addAll(iconLabel, titleLabel);
        
        // Value and status
        VBox valueBox = new VBox(5);
        valueBox.setAlignment(Pos.CENTER);
        
        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-text-fill: white; -fx-font-size: 20px; -fx-font-weight: bold;");
        
        Label statusLabel = new Label(status);
        statusLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 14px;");
        
        valueBox.getChildren().addAll(valueLabel, statusLabel);
        
        card.getChildren().addAll(header, valueBox);
        return card;
    }
    
    private HBox createControlsSection() {
        HBox section = new HBox(15);
        section.setAlignment(Pos.CENTER);
        
        simulationToggle = new ToggleButton("Start Simulation");
        simulationToggle.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; " +
                                 "-fx-font-size: 14px; -fx-padding: 10 20; -fx-background-radius: 20;");
        
        simulationToggle.setOnAction(e -> {
            if (simulationToggle.isSelected()) {
                simulationToggle.setText("Stop Simulation");
                simulationToggle.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; " +
                                        "-fx-font-size: 14px; -fx-padding: 10 20; -fx-background-radius: 20;");
                isSimulationRunning = true;
            } else {
                simulationToggle.setText("Start Simulation");
                simulationToggle.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; " +
                                        "-fx-font-size: 14px; -fx-padding: 10 20; -fx-background-radius: 20;");
                isSimulationRunning = false;
            }
        });
        
        Button settingsButton = new Button("⚙️ Settings");
        settingsButton.setStyle("-fx-background-color: #2a2a2a; -fx-text-fill: white; " +
                               "-fx-font-size: 14px; -fx-padding: 10 20; -fx-background-radius: 20;");
        
        section.getChildren().addAll(simulationToggle, settingsButton);
        return section;
    }
    
    private void startDataSimulation() {
        dataUpdateTimeline = new Timeline(new KeyFrame(Duration.seconds(2), e -> {
            if (isSimulationRunning) {
                updateSensorData();
            }
            updateUI();
        }));
        dataUpdateTimeline.setCycleCount(Timeline.INDEFINITE);
        dataUpdateTimeline.play();
    }
    
    private void updateSensorData() {
        // Generate realistic sensor data
        // Simulate some variation but mostly good conditions
        double soilPct = selectedProfile.soilMin + 
                        random.nextDouble() * (selectedProfile.soilMax - selectedProfile.soilMin) +
                        (random.nextGaussian() * 5); // Add some noise
        
        double lightPct = selectedProfile.lightMin + 
                         random.nextDouble() * (selectedProfile.lightMax - selectedProfile.lightMin) +
                         (random.nextGaussian() * 8);
        
        // Clamp values
        final double finalSoilPct = Math.max(0, Math.min(100, soilPct));
        final double finalLightPct = Math.max(0, Math.min(100, lightPct));
        
        // Update UI on JavaFX thread
        Platform.runLater(() -> updateMetrics(finalSoilPct, finalLightPct));
    }
    
    private void updateMetrics(double soilPct, double lightPct) {
        // Update soil moisture
        soilMoistureValue.setText(String.format("%.0f%%", soilPct));
        String soilStatus = evaluateSoilStatus(soilPct);
        soilMoistureStatus.setText(soilStatus);
        soilMoistureStatus.setStyle(getStatusStyle(soilStatus));
        
        // Update light level (convert percentage to lux approximation)
        int luxValue = (int)(lightPct * 10); // Rough approximation
        lightLevelValue.setText(luxValue + " lx");
        String lightStatus = evaluateLightStatus(lightPct);
        lightLevelStatus.setText(lightStatus);
        lightLevelStatus.setStyle(getStatusStyle(lightStatus));
        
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
        if (soilPct < selectedProfile.soilMin) {
            return "Too Dry";
        } else if (soilPct > selectedProfile.soilMax) {
            return "Too Wet";
        } else {
            return "Good";
        }
    }
    
    private String evaluateLightStatus(double lightPct) {
        if (lightPct < selectedProfile.lightMin) {
            return "Too Dark";
        } else if (lightPct > selectedProfile.lightMax) {
            return "Too Bright";
        } else {
            return "Good";
        }
    }
    
    private void updateOverallStatus(String soilStatus, String lightStatus) {
        if ("Good".equals(soilStatus) && "Good".equals(lightStatus)) {
            overallStatusLabel.setText("Excellent");
            statusIndicator.setFill(Color.web("#4CAF50")); // Green
            statusIndicator.setEffect(new javafx.scene.effect.DropShadow(15, Color.web("#4CAF50")));
        } else if ("Good".equals(soilStatus) || "Good".equals(lightStatus)) {
            overallStatusLabel.setText("Fair");
            statusIndicator.setFill(Color.web("#FF9800")); // Orange
            statusIndicator.setEffect(new javafx.scene.effect.DropShadow(15, Color.web("#FF9800")));
        } else {
            overallStatusLabel.setText("Needs Attention");
            statusIndicator.setFill(Color.web("#f44336")); // Red
            statusIndicator.setEffect(new javafx.scene.effect.DropShadow(15, Color.web("#f44336")));
        }
    }
    
    private String getStatusStyle(String status) {
        switch (status) {
            case "Good":
                return "-fx-text-fill: #4CAF50; -fx-font-size: 14px;";
            case "Too Dry":
            case "Too Dark":
                return "-fx-text-fill: #FF9800; -fx-font-size: 14px;";
            case "Too Wet":
            case "Too Bright":
                return "-fx-text-fill: #f44336; -fx-font-size: 14px;";
            default:
                return "-fx-text-fill: #888888; -fx-font-size: 14px;";
        }
    }
    
    @Override
    public void stop() {
        if (dataUpdateTimeline != null) {
            dataUpdateTimeline.stop();
        }
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}