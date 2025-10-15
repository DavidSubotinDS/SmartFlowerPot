package com.plantmonitor.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Objects;

/**
 * Represents a plant profile with optimal ranges for soil moisture and light
 */
public class PlantProfile {
    private String name;
    private Range soilOk;
    private Range lightOk;
    
    @JsonCreator
    public PlantProfile(@JsonProperty("name") String name,
                       @JsonProperty("soilOk") Range soilOk,
                       @JsonProperty("lightOk") Range lightOk) {
        this.name = Objects.requireNonNull(name, "Name cannot be null");
        this.soilOk = Objects.requireNonNull(soilOk, "Soil range cannot be null");
        this.lightOk = Objects.requireNonNull(lightOk, "Light range cannot be null");
    }
    
    // Getters
    public String getName() { return name; }
    public Range getSoilOk() { return soilOk; }
    public Range getLightOk() { return lightOk; }
    
    // Setters
    public void setName(String name) {
        this.name = Objects.requireNonNull(name, "Name cannot be null");
    }
    
    public void setSoilOk(Range soilOk) {
        this.soilOk = Objects.requireNonNull(soilOk, "Soil range cannot be null");
    }
    
    public void setLightOk(Range lightOk) {
        this.lightOk = Objects.requireNonNull(lightOk, "Light range cannot be null");
    }
    
    /**
     * Get soil status for a reading
     */
    public Status getSoilStatus(double soilPct) {
        return soilOk.getStatus(soilPct);
    }
    
    /**
     * Get light status for a reading
     */
    public Status getLightStatus(double lightPct) {
        return lightOk.getStatus(lightPct);
    }
    
    /**
     * Create default plant profiles
     */
    public static PlantProfile[] getDefaultProfiles() {
        return new PlantProfile[] {
            new PlantProfile("Succulent", new Range(20, 40), new Range(60, 100)),
            new PlantProfile("Basil", new Range(45, 70), new Range(50, 90)),
            new PlantProfile("Ficus", new Range(35, 60), new Range(40, 80)),
            new PlantProfile("Tomato", new Range(50, 75), new Range(70, 100))
        };
    }
    
    @Override
    public String toString() {
        return name;
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        PlantProfile that = (PlantProfile) obj;
        return Objects.equals(name, that.name) &&
               Objects.equals(soilOk, that.soilOk) &&
               Objects.equals(lightOk, that.lightOk);
    }
    
    @Override
    public int hashCode() {
        return Objects.hash(name, soilOk, lightOk);
    }
}