package com.plantmonitor.service;

import com.fazecast.jSerialComm.SerialPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.plantmonitor.model.SensorReading;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Handles serial communication with ESP32
 */
public class SerialService {
    private static final int BAUD_RATE = 115200;
    private static final int TIMEOUT_MS = 1000;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AtomicBoolean isRunning = new AtomicBoolean(false);
    private final AtomicBoolean isPaused = new AtomicBoolean(false);
    private final BlockingQueue<SensorReading> readingQueue = new LinkedBlockingQueue<>();
    
    private SerialPort serialPort;
    private Thread readerThread;
    private Consumer<SensorReading> readingCallback;
    private Consumer<String> errorCallback;
    private Consumer<Boolean> connectionCallback;
    
    /**
     * Get available serial ports
     */
    public SerialPort[] getAvailablePorts() {
        return SerialPort.getCommPorts();
    }
    
    /**
     * Start simulation mode for testing without physical device
     */
    public boolean startSimulation() {
        if (isRunning.get()) {
            return false;
        }
        
        isRunning.set(true);
        isPaused.set(false);
        
        // Start simulation thread
        readerThread = new Thread(this::simulationLoop, "SimulationReader");
        readerThread.setDaemon(true);
        readerThread.start();
        
        if (connectionCallback != null) {
            connectionCallback.accept(true);
        }
        
        return true;
    }
    
    /**
     * Simulation loop that generates test data
     */
    private void simulationLoop() {
        long startTime = System.currentTimeMillis();
        
        while (isRunning.get() && !Thread.currentThread().isInterrupted()) {
            try {
                if (!isPaused.get()) {
                    // Generate realistic sensor data
                    long elapsed = (System.currentTimeMillis() - startTime) / 1000;
                    
                    // Simulate soil moisture changing slowly
                    double soilPct = 45 + 15 * Math.sin(elapsed * 0.01) + (Math.random() - 0.5) * 5;
                    soilPct = Math.max(0, Math.min(100, soilPct));
                    
                    // Simulate light changing more rapidly (day/night cycle)
                    double lightPct = 50 + 40 * Math.sin(elapsed * 0.02) + (Math.random() - 0.5) * 10;
                    lightPct = Math.max(0, Math.min(100, lightPct));
                    
                    // Calculate raw values (inverse of the ESP32 calculation)
                    int soilRaw = (int)(4095 - (soilPct / 100.0) * 2895 + 1200);
                    int lightRaw = (int)((lightPct / 100.0) * 4095);
                    
                    // Create JSON line (matching ESP32 output format)
                    String jsonLine = String.format(
                        "{\"ts\":%d,\"soil_raw\":%d,\"soil_pct\":%.1f,\"light_raw\":%d,\"light_pct\":%.1f,\"led\":%s}",
                        System.currentTimeMillis(), soilRaw, soilPct, lightRaw, lightPct, 
                        (soilPct < 30 || lightPct < 40) ? "true" : "false"
                    );
                    
                    // Log simulated line for debugging
                    System.out.println("[SerialService][SIM] TX: " + jsonLine);
                    processLine(jsonLine);
                }
                
                Thread.sleep(500); // 2 Hz update rate
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                if (isRunning.get() && errorCallback != null) {
                    errorCallback.accept("Simulation error: " + e.getMessage());
                }
            }
        }
    }
    
    /**
     * Set callbacks
     */
    public void setReadingCallback(Consumer<SensorReading> callback) {
        this.readingCallback = callback;
    }
    
    public void setErrorCallback(Consumer<String> callback) {
        this.errorCallback = callback;
    }
    
    public void setConnectionCallback(Consumer<Boolean> callback) {
        this.connectionCallback = callback;
    }
    
    /**
     * Connect to serial port
     */
    public boolean connect(String portName) {
        if (isRunning.get()) {
            disconnect();
        }
        
        try {
            serialPort = SerialPort.getCommPort(portName);
            serialPort.setBaudRate(BAUD_RATE);
            serialPort.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, TIMEOUT_MS, 0);
            
            if (!serialPort.openPort()) {
                if (errorCallback != null) {
                    errorCallback.accept("Failed to open port: " + portName);
                }
                return false;
            }

            System.out.println("[SerialService] Connected to " + portName + " at " + BAUD_RATE + "bps");
            
            isRunning.set(true);
            isPaused.set(false);
            
            // Start reader thread
            readerThread = new Thread(this::readLoop, "SerialReader");
            readerThread.setDaemon(true);
            readerThread.start();
            
            if (connectionCallback != null) {
                connectionCallback.accept(true);
            }
            
            return true;
        } catch (Exception e) {
            if (errorCallback != null) {
                errorCallback.accept("Connection error: " + e.getMessage());
            }
            return false;
        }
    }
    
    /**
     * Disconnect from serial port
     */
    public void disconnect() {
        isRunning.set(false);
        
        if (readerThread != null) {
            readerThread.interrupt();
            try {
                readerThread.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        
        if (serialPort != null && serialPort.isOpen()) {
            serialPort.closePort();
        }

        if (serialPort != null) {
            System.out.println("[SerialService] Disconnected from " + serialPort.getSystemPortName());
        }
        
        readingQueue.clear();
        
        if (connectionCallback != null) {
            connectionCallback.accept(false);
        }
    }
    
    /**
     * Pause/resume reading (without disconnecting)
     */
    public void setPaused(boolean paused) {
        isPaused.set(paused);
    }
    
    public boolean isPaused() {
        return isPaused.get();
    }
    
    public boolean isConnected() {
        return isRunning.get() && serialPort != null && serialPort.isOpen();
    }
    
    /**
     * Main reading loop
     */
    private void readLoop() {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(serialPort.getInputStream()))) {
            
            String line;
            while (isRunning.get() && !Thread.currentThread().isInterrupted()) {
                try {
                    line = reader.readLine();
                    if (line != null && !line.trim().isEmpty() && !isPaused.get()) {
                        // Log raw received line for debugging
                        System.out.println("[SerialService] RX: " + line.trim());
                        processLine(line.trim());
                    }
                } catch (Exception e) {
                    if (isRunning.get() && errorCallback != null) {
                        errorCallback.accept("Read error: " + e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            if (isRunning.get() && errorCallback != null) {
                errorCallback.accept("Reader error: " + e.getMessage());
            }
        }
    }
    
    /**
     * Process a line of JSON data
     */
    private void processLine(String line) {
        try {
            // Parse JSON line into SensorReading
            var jsonNode = objectMapper.readTree(line);
            
            long ts = jsonNode.has("ts") ? jsonNode.get("ts").asLong() : System.currentTimeMillis();
            double soilPct = jsonNode.get("soil_pct").asDouble();
            double lightPct = jsonNode.get("light_pct").asDouble();
            int soilRaw = jsonNode.get("soil_raw").asInt();
            int lightRaw = jsonNode.get("light_raw").asInt();
            boolean led = jsonNode.has("led") && jsonNode.get("led").asBoolean();
            
            SensorReading reading = new SensorReading(ts, soilPct, lightPct, soilRaw, lightRaw, led);
            
            // Add to queue and notify callback
            readingQueue.offer(reading);
            if (readingCallback != null) {
                readingCallback.accept(reading);
            }
            
        } catch (Exception e) {
            // Log malformed lines for debugging
            System.err.println("[SerialService] Malformed JSON line ignored: " + line + " -> " + e.getMessage());

            // Fallback: try to parse plain-text lines from older firmware
            // Example: "Soil=0 (100.0%), LDR=0, LightMin=0/8, Water=0, Light=1"
            try {
                SensorReading fallback = parsePlainTextLine(line);
                if (fallback != null) {
                    readingQueue.offer(fallback);
                    if (readingCallback != null) {
                        readingCallback.accept(fallback);
                    }
                    return;
                }
            } catch (Exception ex) {
                // ignore fallback parse errors
            }
        }
    }

    /**
     * Fallback parser for non-JSON lines produced by older ESP firmware.
     */
    private SensorReading parsePlainTextLine(String line) {
        try {
            // Extract soil percent like: "Soil=0 (100.0%)"
            double soilPct = -1;
            int soilRaw = -1;
            double lightPct = -1;
            int lightRaw = -1;
            boolean led = false;

            // Soil percent inside parentheses
            int pStart = line.indexOf('(');
            int pEnd = line.indexOf(')');
            if (pStart >= 0 && pEnd > pStart) {
                String inside = line.substring(pStart + 1, pEnd).trim();
                if (inside.endsWith("%")) {
                    String num = inside.substring(0, inside.length() - 1).trim();
                    soilPct = Double.parseDouble(num);
                }
            }

            // Find 'Soil=' raw value before the parenthesis
            int soilEq = line.indexOf("Soil=");
            if (soilEq >= 0) {
                int spaceAfter = line.indexOf(' ', soilEq);
                String rawStr = (spaceAfter > soilEq) ? line.substring(soilEq + 5, spaceAfter).trim() : line.substring(soilEq + 5).trim();
                try { soilRaw = Integer.parseInt(rawStr.replaceAll("[^0-9]", "")); } catch (Exception ignored) {}
            }

            // Light percent may not exist; try to find 'Light=' or 'LDR='
            int lightPctIdx = line.indexOf("Light=");
            if (lightPctIdx >= 0) {
                String after = line.substring(lightPctIdx + 6).trim();
                // Light value could be '1' or numeric percent elsewhere
                try { lightRaw = Integer.parseInt(after.replaceAll("[^0-9]", "")); } catch (Exception ignored) {}
            }

            // Heuristic: if soil percent exists but light percent doesn't, map light raw to a percent using 0-4095 scale
            if (soilPct >= 0 && lightRaw >= 0) {
                lightPct = Math.max(0, Math.min(100, (lightRaw / 4095.0) * 100.0));
            }

            // LED state may be shown as 'Light=1' or 'Water=0' — treat 'Light=1' as led=true
            if (line.contains("Light=1")) {
                led = true;
            }

            long ts = System.currentTimeMillis();
            // If we didn't find sensible data, return null
            if (soilPct < 0 && lightPct < 0 && soilRaw < 0 && lightRaw < 0) return null;

            return new SensorReading(ts,
                (soilPct >= 0) ? soilPct : 0.0,
                (lightPct >= 0) ? lightPct : 0.0,
                soilRaw >= 0 ? soilRaw : 0,
                lightRaw >= 0 ? lightRaw : 0,
                led);
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * Get and remove next reading from queue
     */
    public SensorReading pollReading() {
        return readingQueue.poll();
    }
}