package com.plantmonitor.service;

import com.plantmonitor.model.PlantProfile;
import com.plantmonitor.model.Range;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ConfigStore
 */
class ConfigStoreTest {
    
    @TempDir
    Path tempDir;
    
    private ConfigStore configStore;
    
    @BeforeEach
    void setUp() {
        // Override system property for user.home to use temp directory
        System.setProperty("user.home", tempDir.toString());
        configStore = new ConfigStore();
    }
    
    @Test
    void testLoadDefaultConfig() {
        ConfigStore.Config config = configStore.loadConfig();
        
        assertNotNull(config);
        assertNotNull(config.getProfiles());
        assertFalse(config.getProfiles().isEmpty());
        assertEquals("Succulent", config.getLastSelectedProfile());
    }
    
    @Test
    void testSaveAndLoadConfig() {
        // Create test config
        List<PlantProfile> profiles = new ArrayList<>();
        profiles.add(new PlantProfile("Test Plant", new Range(25, 75), new Range(30, 90)));
        profiles.add(new PlantProfile("Another Plant", new Range(40, 80), new Range(50, 100)));
        
        ConfigStore.Config originalConfig = new ConfigStore.Config(profiles, "Test Plant", "COM3");
        
        // Save config
        configStore.saveConfig(originalConfig);
        
        // Load config
        ConfigStore.Config loadedConfig = configStore.loadConfig();
        
        // Verify
        assertNotNull(loadedConfig);
        assertEquals(2, loadedConfig.getProfiles().size());
        assertEquals("Test Plant", loadedConfig.getLastSelectedProfile());
        assertEquals("COM3", loadedConfig.getLastUsedSerialPort());
        
        PlantProfile firstProfile = loadedConfig.getProfiles().get(0);
        assertEquals("Test Plant", firstProfile.getName());
        assertEquals(25.0, firstProfile.getSoilOk().min());
        assertEquals(75.0, firstProfile.getSoilOk().max());
        assertEquals(30.0, firstProfile.getLightOk().min());
        assertEquals(90.0, firstProfile.getLightOk().max());
    }
    
    @Test
    void testRoundTripSerialization() {
        // Create complex config
        List<PlantProfile> profiles = new ArrayList<>();
        profiles.add(new PlantProfile("Succulent", new Range(20, 40), new Range(60, 100)));
        profiles.add(new PlantProfile("Fern", new Range(50, 80), new Range(20, 60)));
        
        ConfigStore.Config originalConfig = new ConfigStore.Config(profiles, "Fern", "/dev/ttyUSB0");
        
        // Save and load multiple times
        for (int i = 0; i < 3; i++) {
            configStore.saveConfig(originalConfig);
            ConfigStore.Config loadedConfig = configStore.loadConfig();
            
            assertEquals(originalConfig.getProfiles().size(), loadedConfig.getProfiles().size());
            assertEquals(originalConfig.getLastSelectedProfile(), loadedConfig.getLastSelectedProfile());
            assertEquals(originalConfig.getLastUsedSerialPort(), loadedConfig.getLastUsedSerialPort());
            
            originalConfig = loadedConfig;
        }
    }
    
    @Test
    void testFindProfileByName() {
        List<PlantProfile> profiles = new ArrayList<>();
        profiles.add(new PlantProfile("Plant A", new Range(20, 40), new Range(60, 100)));
        profiles.add(new PlantProfile("Plant B", new Range(50, 80), new Range(20, 60)));
        
        ConfigStore.Config config = new ConfigStore.Config(profiles, "Plant A", null);
        
        PlantProfile found = config.findProfileByName("Plant B");
        assertNotNull(found);
        assertEquals("Plant B", found.getName());
        
        PlantProfile notFound = config.findProfileByName("Plant C");
        assertNull(notFound);
    }
    
    @Test
    void testAddOrUpdateProfile() {
        ConfigStore.Config config = new ConfigStore.Config(new ArrayList<>(), null, null);
        
        // Add new profile
        PlantProfile newProfile = new PlantProfile("New Plant", new Range(30, 70), new Range(40, 80));
        config.addOrUpdateProfile(newProfile);
        
        assertEquals(1, config.getProfiles().size());
        assertEquals("New Plant", config.getProfiles().get(0).getName());
        
        // Update existing profile
        PlantProfile updatedProfile = new PlantProfile("New Plant", new Range(35, 75), new Range(45, 85));
        config.addOrUpdateProfile(updatedProfile);
        
        assertEquals(1, config.getProfiles().size());
        PlantProfile stored = config.getProfiles().get(0);
        assertEquals(35.0, stored.getSoilOk().min());
        assertEquals(75.0, stored.getSoilOk().max());
    }
    
    @Test
    void testRemoveProfile() {
        List<PlantProfile> profiles = new ArrayList<>();
        profiles.add(new PlantProfile("Plant A", new Range(20, 40), new Range(60, 100)));
        profiles.add(new PlantProfile("Plant B", new Range(50, 80), new Range(20, 60)));
        
        ConfigStore.Config config = new ConfigStore.Config(profiles, null, null);
        
        assertTrue(config.removeProfile("Plant A"));
        assertEquals(1, config.getProfiles().size());
        assertEquals("Plant B", config.getProfiles().get(0).getName());
        
        assertFalse(config.removeProfile("Plant C"));
        assertEquals(1, config.getProfiles().size());
    }
    
    @Test
    void testLoadCorruptedConfig() throws IOException {
        // Create corrupted config file
        Path configDir = tempDir.resolve(".plant-monitor");
        Files.createDirectories(configDir);
        Path configFile = configDir.resolve("config.json");
        Files.write(configFile, "invalid json content".getBytes());
        
        // Should fall back to default config
        ConfigStore.Config config = configStore.loadConfig();
        
        assertNotNull(config);
        assertNotNull(config.getProfiles());
        assertFalse(config.getProfiles().isEmpty());
    }
}