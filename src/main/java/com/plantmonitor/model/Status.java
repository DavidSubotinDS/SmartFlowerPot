package com.plantmonitor.model;

/**
 * Status enumeration for sensor values
 */
public enum Status {
    TOO_LOW,
    OK,
    TOO_HIGH;
    
    /**
     * Get display text for soil moisture status
     */
    public String getSoilDisplayText() {
        return switch (this) {
            case TOO_LOW -> "TOO DRY";
            case OK -> "OK";
            case TOO_HIGH -> "TOO WET";
        };
    }
    
    /**
     * Get display text for light status
     */
    public String getLightDisplayText() {
        return switch (this) {
            case TOO_LOW -> "TOO DARK";
            case OK -> "OK";
            case TOO_HIGH -> "TOO BRIGHT";
        };
    }
    
    /**
     * Get CSS style class for the status
     */
    public String getStyleClass() {
        return switch (this) {
            case TOO_LOW -> "status-low";
            case OK -> "status-ok";
            case TOO_HIGH -> "status-high";
        };
    }
}