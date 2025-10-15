package com.plantmonitor.service;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

import java.awt.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Handles system notifications and in-app banners
 */
public class NotificationService {
    private static final String APP_NAME = "Plant Monitor";
    
    private TrayIcon trayIcon;
    private final AtomicBoolean traySupported = new AtomicBoolean(false);
    
    public NotificationService() {
        initializeSystemTray();
    }
    
    /**
     * Initialize system tray if supported
     */
    private void initializeSystemTray() {
        if (!SystemTray.isSupported()) {
            System.out.println("System tray not supported");
            return;
        }
        
        try {
            SystemTray tray = SystemTray.getSystemTray();
            
            // Create tray icon (simple colored circle)
            Image image = createTrayImage();
            trayIcon = new TrayIcon(image, APP_NAME);
            trayIcon.setImageAutoSize(true);
            
            tray.add(trayIcon);
            traySupported.set(true);
            
            System.out.println("System tray initialized");
        } catch (Exception e) {
            System.err.println("Failed to initialize system tray: " + e.getMessage());
        }
    }
    
    /**
     * Create a simple tray icon image
     */
    private Image createTrayImage() {
        int size = 16;
        var bufferedImage = new java.awt.image.BufferedImage(size, size, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = bufferedImage.createGraphics();
        
        // Anti-aliasing
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        // Draw green circle
        g2d.setColor(Color.GREEN);
        g2d.fillOval(2, 2, size - 4, size - 4);
        
        g2d.dispose();
        return bufferedImage;
    }
    
    /**
     * Send notification
     */
    public void sendNotification(String message) {
        if (traySupported.get() && trayIcon != null) {
            // Use system tray notification
            trayIcon.displayMessage(APP_NAME, message, TrayIcon.MessageType.WARNING);
        } else {
            // Fall back to in-app notification
            showInAppNotification(message);
        }
    }
    
    /**
     * Show in-app notification as fallback
     */
    private void showInAppNotification(String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle(APP_NAME);
            alert.setHeaderText("Plant Notification");
            alert.setContentText(message);
            alert.getButtonTypes().clear();
            alert.getButtonTypes().add(ButtonType.OK);
            
            // Make it non-blocking
            alert.show();
        });
    }
    
    /**
     * Check if system tray is supported
     */
    public boolean isSystemTraySupported() {
        return traySupported.get();
    }
    
    /**
     * Cleanup resources
     */
    public void cleanup() {
        if (trayIcon != null && SystemTray.isSupported()) {
            try {
                SystemTray.getSystemTray().remove(trayIcon);
            } catch (Exception e) {
                System.err.println("Error removing tray icon: " + e.getMessage());
            }
        }
    }
}