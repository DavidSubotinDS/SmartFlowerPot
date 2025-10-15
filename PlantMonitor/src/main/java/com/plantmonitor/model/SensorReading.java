package com.plantmonitor.model;

/**
 * Represents a sensor reading from the ESP32
 */
public record SensorReading(
    long ts,
    double soilPct,
    double lightPct,
    int soilRaw,
    int lightRaw,
    boolean led
) {
    
    /**
     * Creates a SensorReading with current timestamp
     */
    public static SensorReading create(double soilPct, double lightPct, int soilRaw, int lightRaw, boolean led) {
        return new SensorReading(System.currentTimeMillis(), soilPct, lightPct, soilRaw, lightRaw, led);
    }
}