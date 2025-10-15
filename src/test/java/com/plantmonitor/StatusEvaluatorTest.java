package com.plantmonitor;

import com.plantmonitor.service.StatusEvaluator;

import com.plantmonitor.model.PlantProfile;
import com.plantmonitor.model.Range;
import com.plantmonitor.model.SensorReading;
import com.plantmonitor.model.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for StatusEvaluator
 */
class StatusEvaluatorTest {
    
    private StatusEvaluator evaluator;
    private PlantProfile testProfile;
    private AtomicReference<String> lastNotification;
    
    @BeforeEach
    void setUp() {
        evaluator = new StatusEvaluator();
        testProfile = new PlantProfile("Test Plant", 
            new Range(30, 70), // Soil: 30-70%
            new Range(40, 80)  // Light: 40-80%
        );
        
        lastNotification = new AtomicReference<>();
        evaluator.setNotificationCallback(lastNotification::set);
    }
    
    @Test
    void testStatusEvaluationOK() {
        SensorReading reading = new SensorReading(System.currentTimeMillis(), 50.0, 60.0, 2000, 1500, false);
        evaluator.evaluate(reading, testProfile);
        
        assertEquals(Status.OK, evaluator.getCurrentSoilStatus());
        assertEquals(Status.OK, evaluator.getCurrentLightStatus());
    }
    
    @Test
    void testStatusEvaluationSoilTooLow() {
        SensorReading reading = new SensorReading(System.currentTimeMillis(), 20.0, 60.0, 2000, 1500, false);
        evaluator.evaluate(reading, testProfile);
        
        assertEquals(Status.TOO_LOW, evaluator.getCurrentSoilStatus());
        assertEquals(Status.OK, evaluator.getCurrentLightStatus());
    }
    
    @Test
    void testStatusEvaluationSoilTooHigh() {
        SensorReading reading = new SensorReading(System.currentTimeMillis(), 80.0, 60.0, 2000, 1500, false);
        evaluator.evaluate(reading, testProfile);
        
        assertEquals(Status.TOO_HIGH, evaluator.getCurrentSoilStatus());
        assertEquals(Status.OK, evaluator.getCurrentLightStatus());
    }
    
    @Test
    void testStatusEvaluationLightTooLow() {
        SensorReading reading = new SensorReading(System.currentTimeMillis(), 50.0, 30.0, 2000, 1500, false);
        evaluator.evaluate(reading, testProfile);
        
        assertEquals(Status.OK, evaluator.getCurrentSoilStatus());
        assertEquals(Status.TOO_LOW, evaluator.getCurrentLightStatus());
    }
    
    @Test
    void testStatusEvaluationLightTooHigh() {
        SensorReading reading = new SensorReading(System.currentTimeMillis(), 50.0, 90.0, 2000, 1500, false);
        evaluator.evaluate(reading, testProfile);
        
        assertEquals(Status.OK, evaluator.getCurrentSoilStatus());
        assertEquals(Status.TOO_HIGH, evaluator.getCurrentLightStatus());
    }
    
    @Test
    void testBoundaryConditions() {
        // Test exact boundary values
        SensorReading reading1 = new SensorReading(System.currentTimeMillis(), 30.0, 40.0, 2000, 1500, false);
        evaluator.evaluate(reading1, testProfile);
        
        assertEquals(Status.OK, evaluator.getCurrentSoilStatus());
        assertEquals(Status.OK, evaluator.getCurrentLightStatus());
        
        SensorReading reading2 = new SensorReading(System.currentTimeMillis(), 70.0, 80.0, 2000, 1500, false);
        evaluator.evaluate(reading2, testProfile);
        
        assertEquals(Status.OK, evaluator.getCurrentSoilStatus());
        assertEquals(Status.OK, evaluator.getCurrentLightStatus());
        
        // Just outside boundaries
        SensorReading reading3 = new SensorReading(System.currentTimeMillis(), 29.9, 39.9, 2000, 1500, false);
        evaluator.evaluate(reading3, testProfile);
        
        assertEquals(Status.TOO_LOW, evaluator.getCurrentSoilStatus());
        assertEquals(Status.TOO_LOW, evaluator.getCurrentLightStatus());
        
        SensorReading reading4 = new SensorReading(System.currentTimeMillis(), 70.1, 80.1, 2000, 1500, false);
        evaluator.evaluate(reading4, testProfile);
        
        assertEquals(Status.TOO_HIGH, evaluator.getCurrentSoilStatus());
        assertEquals(Status.TOO_HIGH, evaluator.getCurrentLightStatus());
    }
    
    @Test
    void testReset() {
        SensorReading reading = new SensorReading(System.currentTimeMillis(), 20.0, 30.0, 2000, 1500, false);
        evaluator.evaluate(reading, testProfile);
        
        assertEquals(Status.TOO_LOW, evaluator.getCurrentSoilStatus());
        assertEquals(Status.TOO_LOW, evaluator.getCurrentLightStatus());
        
        evaluator.reset();
        
        assertEquals(Status.OK, evaluator.getCurrentSoilStatus());
        assertEquals(Status.OK, evaluator.getCurrentLightStatus());
    }
    
    @Test
    void testNullProfile() {
        SensorReading reading = new SensorReading(System.currentTimeMillis(), 50.0, 60.0, 2000, 1500, false);
        
        // Should not throw exception
        assertDoesNotThrow(() -> evaluator.evaluate(reading, null));
    }
}