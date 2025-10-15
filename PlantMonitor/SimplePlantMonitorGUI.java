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
 * Simple PlantMonitor GUI (no external dependencies)
 */
public class SimplePlantMonitorGUI extends Application {
    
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
        primaryStage.setTitle("🌱 Plant Monitor Pro");
        
        // Create main layout
        VBox root = createMainLayout();
        
        // Create scene with dark theme
        Scene scene = new Scene(root, 400, 650);
        scene.setFill(Color.web("#1a1a1a"));
        
        primaryStage.setScene(scene);
        primaryStage.setResizable(false);
        primaryStage.show();
        
        // Initialize data updates
        startDataSimulation();
    }
    
    private VBox createMainLayout() {
        VBox root = new VBox(25);
        root.setPadding(new Insets(30));
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: linear-gradient(to bottom, #1a1a1a, #2a2a2a);");
        
        // Header
        Label titleLabel = new Label("Plant Monitor Pro");
        titleLabel.setStyle("-fx-text-fill: white; -fx-font-size: 20px; -fx-font-weight: bold;");
        
        // Plant selector
        VBox plantSelectorBox = createPlantSelector();
        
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
    
    private VBox createPlantSelector() {
        VBox box = new VBox(10);
        box.setAlignment(Pos.CENTER);
        
        Label label = new Label("Select Plant Type");
        label.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 14px;");
        
        plantSelector = new ComboBox<>();
        for (PlantProfile profile : profiles) {
            plantSelector.getItems().add(profile.name);
        }
        plantSelector.setValue(profiles[0].name);
        plantSelector.setStyle(
            "-fx-background-color: #3a3a3a; " +
            "-fx-text-fill: white; " +
            "-fx-prompt-text-fill: #888888; " +
            "-fx-border-color: #555555; " +
            "-fx-border-radius: 8; " +
            "-fx-background-radius: 8; " +
            "-fx-padding: 8 12; " +
            "-fx-font-size: 14px;"
        );
        plantSelector.setPrefWidth(200);
        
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
        VBox section = new VBox(20);
        section.setAlignment(Pos.CENTER);
        section.setPadding(new Insets(30));
        section.setStyle(
            "-fx-background-color: radial-gradient(center 50% 50%, radius 80%, #3a3a3a, #2a2a2a); " +
            "-fx-background-radius: 20; " +
            "-fx-border-color: #444444; " +
            "-fx-border-radius: 20; " +
            "-fx-border-width: 1;"
        );
        
        // Status indicator circle (like Xiaomi's central display)
        statusIndicator = new Circle(50);
        statusIndicator.setFill(Color.web("#4CAF50")); // Good = Green
        statusIndicator.setStroke(Color.web("#66BB6A"));
        statusIndicator.setStrokeWidth(3);
        
        // Overall status text
        overallStatusLabel = new Label("Excellent");
        overallStatusLabel.setStyle("-fx-text-fill: white; -fx-font-size: 28px; -fx-font-weight: bold;");
        
        Label conditionsLabel = new Label("Plant Health Status");
        conditionsLabel.setStyle("-fx-text-fill: #aaaaaa; -fx-font-size: 16px;");
        
        section.getChildren().addAll(statusIndicator, overallStatusLabel, conditionsLabel);
        return section;
    }
    
    private VBox createMetricsSection() {
        VBox section = new VBox(20);
        section.setAlignment(Pos.CENTER);
        
        // Soil Moisture Card
        HBox soilCard = createMetricCard("H2O", "Soil Moisture", "65%", "Good", "#2196F3");
        
        // Light Level Card
        HBox lightCard = createMetricCard("SUN", "Light Level", "780 lx", "Good", "#FF9800");
        
        section.getChildren().addAll(soilCard, lightCard);
        return section;
    }
    
    private HBox createMetricCard(String icon, String title, String value, String status, String accentColor) {
        HBox card = new HBox(15);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(20));
        card.setStyle(
            "-fx-background-color: linear-gradient(to right, #2a2a2a, #3a3a3a); " +
            "-fx-background-radius: 15; " +
            "-fx-border-color: #444444; " +
            "-fx-border-radius: 15; " +
            "-fx-border-width: 1;"
        );
        card.setPrefWidth(340);
        
        // Icon
        Label iconLabel = new Label(icon);
        iconLabel.setStyle(
            "-fx-font-size: 24px; " +
            "-fx-min-width: 40px; " +
            "-fx-alignment: center;"
        );
        
        // Content
        VBox contentBox = new VBox(5);
        contentBox.setAlignment(Pos.CENTER_LEFT);
        
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-text-fill: #cccccc; -fx-font-size: 14px;");
        
        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-text-fill: white; -fx-font-size: 22px; -fx-font-weight: bold;");
        
        Label statusLabel = new Label(status);
        statusLabel.setStyle("-fx-text-fill: " + accentColor + "; -fx-font-size: 14px; -fx-font-weight: bold;");
        
        contentBox.getChildren().addAll(titleLabel, valueLabel, statusLabel);
        
        // Store references for updating
        if (title.equals("Soil Moisture")) {
            soilMoistureValue = valueLabel;
            soilMoistureStatus = statusLabel;
        } else if (title.equals("Light Level")) {
            lightLevelValue = valueLabel;
            lightLevelStatus = statusLabel;
        }
        
        card.getChildren().addAll(iconLabel, contentBox);
        return card;
    }
    
    private HBox createControlsSection() {
        HBox section = new HBox(20);
        section.setAlignment(Pos.CENTER);
        
        simulationToggle = new ToggleButton("Start Simulation");
        simulationToggle.setStyle(
            "-fx-background-color: linear-gradient(to bottom, #4CAF50, #45a049); " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 12 20; " +
            "-fx-background-radius: 25; " +
            "-fx-border-radius: 25; " +
            "-fx-cursor: hand;"
        );
        
        simulationToggle.setOnAction(e -> {
            if (simulationToggle.isSelected()) {
                simulationToggle.setText("Stop Simulation");
                simulationToggle.setStyle(
                    "-fx-background-color: linear-gradient(to bottom, #f44336, #da190b); " +
                    "-fx-text-fill: white; " +
                    "-fx-font-size: 14px; " +
                    "-fx-font-weight: bold; " +
                    "-fx-padding: 12 20; " +
                    "-fx-background-radius: 25; " +
                    "-fx-border-radius: 25; " +
                    "-fx-cursor: hand;"
                );
                isSimulationRunning = true;
            } else {
                simulationToggle.setText("Start Simulation");
                simulationToggle.setStyle(
                    "-fx-background-color: linear-gradient(to bottom, #4CAF50, #45a049); " +
                    "-fx-text-fill: white; " +
                    "-fx-font-size: 14px; " +
                    "-fx-font-weight: bold; " +
                    "-fx-padding: 12 20; " +
                    "-fx-background-radius: 25; " +
                    "-fx-border-radius: 25; " +
                    "-fx-cursor: hand;"
                );
                isSimulationRunning = false;
            }
        });
        
        Button infoButton = new Button("Info");
        infoButton.setStyle(
            "-fx-background-color: linear-gradient(to bottom, #607D8B, #455A64); " +
            "-fx-text-fill: white; " +
            "-fx-font-size: 14px; " +
            "-fx-font-weight: bold; " +
            "-fx-padding: 12 20; " +
            "-fx-background-radius: 25; " +
            "-fx-border-radius: 25; " +
            "-fx-cursor: hand;"
        );
        
        infoButton.setOnAction(e -> showInfoDialog());
        
        section.getChildren().addAll(simulationToggle, infoButton);
        return section;
    }
    
    private void showInfoDialog() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Plant Monitor Pro");
        alert.setHeaderText("About Your " + selectedProfile.name);
        alert.setContentText(String.format(
            "Optimal Conditions:\\n\\n" +
            "Plant: %s\\n" +
            "Soil Moisture: %.0f%% - %.0f%%\\n" +
            "Light Level: %.0f%% - %.0f%%\\n\\n" +
            "Use the simulation to see how the monitoring works!",
            selectedProfile.name,
            selectedProfile.soilMin, selectedProfile.soilMax,
            selectedProfile.lightMin, selectedProfile.lightMax
        ));
        alert.showAndWait();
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
        // Generate realistic sensor data with some variation
        double soilVariation = (random.nextGaussian() * 8); // More variation
        double lightVariation = (random.nextGaussian() * 10);
        
        double soilPct = selectedProfile.soilMin + 
                        random.nextDouble() * (selectedProfile.soilMax - selectedProfile.soilMin) +
                        soilVariation;
        
        double lightPct = selectedProfile.lightMin + 
                         random.nextDouble() * (selectedProfile.lightMax - selectedProfile.lightMin) +
                         lightVariation;
        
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
        soilMoistureStatus.setStyle(getStatusStyle(soilStatus, "#2196F3"));
        
        // Update light level (convert percentage to lux approximation)
        int luxValue = (int)(lightPct * 12); // Rough approximation for indoor plants
        lightLevelValue.setText(luxValue + " lx");
        String lightStatus = evaluateLightStatus(lightPct);
        lightLevelStatus.setText(lightStatus);
        lightLevelStatus.setStyle(getStatusStyle(lightStatus, "#FF9800"));
        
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
            statusIndicator.setFill(Color.web("#4CAF50")); // Green
            statusIndicator.setStroke(Color.web("#66BB6A"));
        } else if ("Good".equals(soilStatus) || "Good".equals(lightStatus)) {
            overallStatusLabel.setText("Fair");
            statusIndicator.setFill(Color.web("#FF9800")); // Orange
            statusIndicator.setStroke(Color.web("#FFB74D"));
        } else {
            overallStatusLabel.setText("Needs Care");
            statusIndicator.setFill(Color.web("#f44336")); // Red
            statusIndicator.setStroke(Color.web("#EF5350"));
        }
    }
    
    private String getStatusStyle(String status, String goodColor) {
        switch (status) {
            case "Good":
                return "-fx-text-fill: " + goodColor + "; -fx-font-size: 14px; -fx-font-weight: bold;";
            case "Too Dry":
            case "Too Dark":
                return "-fx-text-fill: #FF9800; -fx-font-size: 14px; -fx-font-weight: bold;";
            case "Too Wet":
            case "Too Bright":
                return "-fx-text-fill: #f44336; -fx-font-size: 14px; -fx-font-weight: bold;";
            default:
                return "-fx-text-fill: #cccccc; -fx-font-size: 14px; -fx-font-weight: bold;";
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