package com.plantmonitor.service;

import com.plantmonitor.model.PlantProfile;
import com.plantmonitor.model.SensorReading;
import com.plantmonitor.model.Status;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Evaluates sensor readings and manages debounced status transitions for notifications
 */
public class StatusEvaluator {
    private static final long DEBOUNCE_TIME_MS = 30_000; // 30 seconds
    
    private final ConcurrentHashMap<String, StatusTracker> trackers = new ConcurrentHashMap<>();
    private Consumer<String> notificationCallback;
    
    public StatusEvaluator() {
        trackers.put("soil", new StatusTracker());
        trackers.put("light", new StatusTracker());
    }
    
    /**
     * Set the callback for notifications
     */
    public void setNotificationCallback(Consumer<String> callback) {
        this.notificationCallback = callback;
    }
    
    /**
     * Evaluate a sensor reading against a plant profile
     */
    public void evaluate(SensorReading reading, PlantProfile profile) {
        if (profile == null) return;
        
        Status soilStatus = profile.getSoilStatus(reading.soilPct());
        Status lightStatus = profile.getLightStatus(reading.lightPct());
        
        checkStatusTransition("soil", soilStatus, reading.soilPct(), "soil");
        checkStatusTransition("light", lightStatus, reading.lightPct(), "light");
    }
    
    private void checkStatusTransition(String sensorType, Status newStatus, double value, String displayName) {
        StatusTracker tracker = trackers.get(sensorType);
        long now = System.currentTimeMillis();
        
        if (tracker.currentStatus != newStatus) {
            tracker.currentStatus = newStatus;
            tracker.statusChangeTime = now;
            tracker.notificationSent = false;
        }
        
        // Send notification if status has been non-OK for debounce period
        if (newStatus != Status.OK && 
            !tracker.notificationSent && 
            (now - tracker.statusChangeTime) >= DEBOUNCE_TIME_MS &&
            notificationCallback != null) {
            
            String message = createNotificationMessage(sensorType, newStatus, value);
            notificationCallback.accept(message);
            tracker.notificationSent = true;
        }
    }
    
    private String createNotificationMessage(String sensorType, Status status, double value) {
        String condition = switch (sensorType) {
            case "soil" -> status == Status.TOO_LOW ? 
                "needs water (soil too dry: %.1f%%)".formatted(value) :
                "has too much water (soil too wet: %.1f%%)".formatted(value);
            case "light" -> status == Status.TOO_LOW ?
                "needs more light (too dark: %.1f%%)".formatted(value) :
                "is getting too much sunlight (light: %.1f%%)".formatted(value);
            default -> "has an issue";
        };
        
        return "Plant " + condition;
    }
    
    /**
     * Reset all status trackers (e.g., when profile changes)
     */
    public void reset() {
        trackers.values().forEach(StatusTracker::reset);
    }
    
    /**
     * Get current soil status
     */
    public Status getCurrentSoilStatus() {
        return trackers.get("soil").currentStatus;
    }
    
    /**
     * Get current light status
     */
    public Status getCurrentLightStatus() {
        return trackers.get("light").currentStatus;
    }
    
    private static class StatusTracker {
        Status currentStatus = Status.OK;
        long statusChangeTime = 0;
        boolean notificationSent = false;
        
        void reset() {
            currentStatus = Status.OK;
            statusChangeTime = 0;
            notificationSent = false;
        }
    }
}