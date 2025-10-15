package com.plantmonitor.model;

/**
 * Represents a range of acceptable values
 */
public record Range(double min, double max) {
    
    public Range {
        if (min > max) {
            throw new IllegalArgumentException("Min cannot be greater than max");
        }
    }
    
    /**
     * Checks if a value is within this range
     */
    public boolean contains(double value) {
        return value >= min && value <= max;
    }
    
    /**
     * Determines the status of a value relative to this range
     */
    public Status getStatus(double value) {
        if (value < min) {
            return Status.TOO_LOW;
        } else if (value > max) {
            return Status.TOO_HIGH;
        } else {
            return Status.OK;
        }
    }
}