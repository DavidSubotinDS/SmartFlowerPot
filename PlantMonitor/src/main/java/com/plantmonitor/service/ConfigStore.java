package com.plantmonitor.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.plantmonitor.model.PlantProfile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Handles loading and saving application configuration
 */
public class ConfigStore {
    private static final String CONFIG_DIR = ".plant-monitor";
    private static final String CONFIG_FILE = "config.json";
    
    private final ObjectMapper objectMapper;
    private final Path configPath;
    
    public ConfigStore() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        
        String userHome = System.getProperty("user.home");
        this.configPath = Paths.get(userHome, CONFIG_DIR, CONFIG_FILE);
    }
    
    /**
     * Load configuration from file
     */
    public Config loadConfig() {
        try {
            if (Files.exists(configPath)) {
                return objectMapper.readValue(configPath.toFile(), Config.class);
            }
        } catch (IOException e) {
            System.err.println("Error loading config: " + e.getMessage());
        }
        
        // Return default config if file doesn't exist or has errors
        return createDefaultConfig();
    }
    
    /**
     * Save configuration to file
     */
    public void saveConfig(Config config) {
        try {
            // Create directory if it doesn't exist
            Files.createDirectories(configPath.getParent());
            
            // Write config to file
            objectMapper.writerWithDefaultPrettyPrinter()
                       .writeValue(configPath.toFile(), config);
        } catch (IOException e) {
            System.err.println("Error saving config: " + e.getMessage());
        }
    }
    
    /**
     * Create default configuration
     */
    private Config createDefaultConfig() {
        List<PlantProfile> profiles = new ArrayList<>(Arrays.asList(PlantProfile.getDefaultProfiles()));
        return new Config(profiles, "Succulent", null);
    }
    
    /**
     * Configuration data class
     */
    public static class Config {
        private List<PlantProfile> profiles;
        private String lastSelectedProfile;
        private String lastUsedSerialPort;
        
        public Config() {
            this.profiles = new ArrayList<>();
        }
        
        public Config(List<PlantProfile> profiles, String lastSelectedProfile, String lastUsedSerialPort) {
            this.profiles = profiles != null ? profiles : new ArrayList<>();
            this.lastSelectedProfile = lastSelectedProfile;
            this.lastUsedSerialPort = lastUsedSerialPort;
        }
        
        // Getters and setters
        public List<PlantProfile> getProfiles() {
            return profiles;
        }
        
        public void setProfiles(List<PlantProfile> profiles) {
            this.profiles = profiles != null ? profiles : new ArrayList<>();
        }
        
        public String getLastSelectedProfile() {
            return lastSelectedProfile;
        }
        
        public void setLastSelectedProfile(String lastSelectedProfile) {
            this.lastSelectedProfile = lastSelectedProfile;
        }
        
        public String getLastUsedSerialPort() {
            return lastUsedSerialPort;
        }
        
        public void setLastUsedSerialPort(String lastUsedSerialPort) {
            this.lastUsedSerialPort = lastUsedSerialPort;
        }
        
        /**
         * Find profile by name
         */
        public PlantProfile findProfileByName(String name) {
            return profiles.stream()
                          .filter(p -> p.getName().equals(name))
                          .findFirst()
                          .orElse(null);
        }
        
        /**
         * Add or update profile
         */
        public void addOrUpdateProfile(PlantProfile profile) {
            // Remove existing profile with same name
            profiles.removeIf(p -> p.getName().equals(profile.getName()));
            profiles.add(profile);
        }
        
        /**
         * Remove profile by name
         */
        public boolean removeProfile(String name) {
            return profiles.removeIf(p -> p.getName().equals(name));
        }
    }
}