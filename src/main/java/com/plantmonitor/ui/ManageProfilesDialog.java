package com.plantmonitor.ui;

import com.plantmonitor.model.PlantProfile;
import com.plantmonitor.model.Range;
import com.plantmonitor.service.ConfigStore;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Dialog for managing plant profiles
 */
public class ManageProfilesDialog extends Dialog<List<PlantProfile>> {
    
    private final ObservableList<PlantProfile> profiles;
    private TableView<PlantProfile> profileTable;
    
    public ManageProfilesDialog(ConfigStore.Config config) {
        this.profiles = FXCollections.observableList(new ArrayList<>(config.getProfiles()));
        
        setTitle("Manage Plant Profiles");
        setHeaderText("Add, edit, or remove plant profiles");
        
        // Setup dialog buttons
        ButtonType okButtonType = new ButtonType("OK", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(okButtonType, ButtonType.CANCEL);
        
        // Create content
        VBox content = createContent();
        getDialogPane().setContent(content);
        
        // Set result converter
        setResultConverter(dialogButton -> {
            if (dialogButton == okButtonType) {
                return new ArrayList<>(profiles);
            }
            return null;
        });
        
        // Size the dialog
        getDialogPane().setPrefSize(600, 400);
    }
    
    private VBox createContent() {
        VBox vbox = new VBox(10);
        vbox.setPadding(new Insets(10));
        
        // Create table
        profileTable = createProfileTable();
        
        // Create buttons
        HBox buttonBox = createButtonBox();
        
        vbox.getChildren().addAll(profileTable, buttonBox);
        return vbox;
    }
    
    private TableView<PlantProfile> createProfileTable() {
        TableView<PlantProfile> table = new TableView<>();
        table.setItems(profiles);
        
        // Name column
        TableColumn<PlantProfile, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        nameCol.setPrefWidth(150);
        
        // Soil range column
        TableColumn<PlantProfile, String> soilCol = new TableColumn<>("Soil Range (%)");
        soilCol.setCellValueFactory(cellData -> {
            Range range = cellData.getValue().getSoilOk();
            return new SimpleStringProperty(String.format("%.0f - %.0f", range.min(), range.max()));
        });
        soilCol.setPrefWidth(120);
        
        // Light range column
        TableColumn<PlantProfile, String> lightCol = new TableColumn<>("Light Range (%)");
        lightCol.setCellValueFactory(cellData -> {
            Range range = cellData.getValue().getLightOk();
            return new SimpleStringProperty(String.format("%.0f - %.0f", range.min(), range.max()));
        });
        lightCol.setPrefWidth(120);
        
        table.getColumns().addAll(nameCol, soilCol, lightCol);
        return table;
    }
    
    private HBox createButtonBox() {
        HBox hbox = new HBox(10);
        
        Button addBtn = new Button("Add");
        Button editBtn = new Button("Edit");
        Button removeBtn = new Button("Remove");
        
        addBtn.setOnAction(e -> addProfile());
        editBtn.setOnAction(e -> editProfile());
        removeBtn.setOnAction(e -> removeProfile());
        
        // Enable/disable edit and remove buttons based on selection
        editBtn.disableProperty().bind(profileTable.getSelectionModel().selectedItemProperty().isNull());
        removeBtn.disableProperty().bind(profileTable.getSelectionModel().selectedItemProperty().isNull());
        
        hbox.getChildren().addAll(addBtn, editBtn, removeBtn);
        return hbox;
    }
    
    private void addProfile() {
        showEditProfileDialog(null).ifPresent(profiles::add);
    }
    
    private void editProfile() {
        PlantProfile selected = profileTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            showEditProfileDialog(selected).ifPresent(profile -> {
                int index = profiles.indexOf(selected);
                profiles.set(index, profile);
            });
        }
    }
    
    private void removeProfile() {
        PlantProfile selected = profileTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
            confirmation.setTitle("Confirm Removal");
            confirmation.setHeaderText("Remove Profile");
            confirmation.setContentText("Are you sure you want to remove the profile '" + selected.getName() + "'?");
            
            confirmation.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    profiles.remove(selected);
                }
            });
        }
    }
    
    private Optional<PlantProfile> showEditProfileDialog(PlantProfile existingProfile) {
        Dialog<PlantProfile> dialog = new Dialog<>();
        dialog.setTitle(existingProfile == null ? "Add Profile" : "Edit Profile");
        dialog.setHeaderText(existingProfile == null ? "Create a new plant profile" : "Edit plant profile");
        
        ButtonType okButtonType = new ButtonType("OK", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(okButtonType, ButtonType.CANCEL);
        
        // Create form
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));
        
        TextField nameField = new TextField();
        Spinner<Double> soilMinSpinner = new Spinner<>(0.0, 100.0, 0.0, 1.0);
        Spinner<Double> soilMaxSpinner = new Spinner<>(0.0, 100.0, 100.0, 1.0);
        Spinner<Double> lightMinSpinner = new Spinner<>(0.0, 100.0, 0.0, 1.0);
        Spinner<Double> lightMaxSpinner = new Spinner<>(0.0, 100.0, 100.0, 1.0);
        
        // Make spinners editable
        soilMinSpinner.setEditable(true);
        soilMaxSpinner.setEditable(true);
        lightMinSpinner.setEditable(true);
        lightMaxSpinner.setEditable(true);
        
        if (existingProfile != null) {
            nameField.setText(existingProfile.getName());
            soilMinSpinner.getValueFactory().setValue(existingProfile.getSoilOk().min());
            soilMaxSpinner.getValueFactory().setValue(existingProfile.getSoilOk().max());
            lightMinSpinner.getValueFactory().setValue(existingProfile.getLightOk().min());
            lightMaxSpinner.getValueFactory().setValue(existingProfile.getLightOk().max());
        }
        
        grid.add(new Label("Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Soil Min (%):"), 0, 1);
        grid.add(soilMinSpinner, 1, 1);
        grid.add(new Label("Soil Max (%):"), 0, 2);
        grid.add(soilMaxSpinner, 1, 2);
        grid.add(new Label("Light Min (%):"), 0, 3);
        grid.add(lightMinSpinner, 1, 3);
        grid.add(new Label("Light Max (%):"), 0, 4);
        grid.add(lightMaxSpinner, 1, 4);
        
        dialog.getDialogPane().setContent(grid);
        
        // Enable/disable OK button based on validation
        Button okButton = (Button) dialog.getDialogPane().lookupButton(okButtonType);
        okButton.disableProperty().bind(nameField.textProperty().isEmpty());
        
        // Convert result
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == okButtonType) {
                try {
                    String name = nameField.getText().trim();
                    double soilMin = soilMinSpinner.getValue();
                    double soilMax = soilMaxSpinner.getValue();
                    double lightMin = lightMinSpinner.getValue();
                    double lightMax = lightMaxSpinner.getValue();
                    
                    if (soilMin >= soilMax || lightMin >= lightMax) {
                        Alert alert = new Alert(Alert.AlertType.ERROR);
                        alert.setTitle("Invalid Range");
                        alert.setHeaderText("Invalid range values");
                        alert.setContentText("Minimum values must be less than maximum values.");
                        alert.showAndWait();
                        return null;
                    }
                    
                    // Check for duplicate names (except when editing existing profile)
                    if (profiles.stream().anyMatch(p -> p.getName().equals(name) && 
                        (existingProfile == null || !p.equals(existingProfile)))) {
                        Alert alert = new Alert(Alert.AlertType.ERROR);
                        alert.setTitle("Duplicate Name");
                        alert.setHeaderText("Profile name already exists");
                        alert.setContentText("A profile with this name already exists. Please choose a different name.");
                        alert.showAndWait();
                        return null;
                    }
                    
                    return new PlantProfile(name, 
                        new Range(soilMin, soilMax),
                        new Range(lightMin, lightMax));
                } catch (Exception e) {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Invalid Input");
                    alert.setHeaderText("Invalid input values");
                    alert.setContentText("Please check your input values and try again.");
                    alert.showAndWait();
                    return null;
                }
            }
            return null;
        });
        
        return dialog.showAndWait();
    }
}