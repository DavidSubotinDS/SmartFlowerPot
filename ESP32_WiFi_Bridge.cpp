/*
 * ESP32 WiFi Bridge for Plant Monitor GUI
 * 
 * This code modifies your existing ESP32 plant monitor to send data over WiFi
 * instead of just serial. The GUI can then connect to this ESP32 over the network.
 * 
 * SETUP:
 * 1. Add this code to your existing ESP32 project
 * 2. Update WiFi credentials below
 * 3. Upload to ESP32
 * 4. Note the IP address shown in Serial Monitor
 * 5. Use that IP in the GUI's "ESP32 WiFi IP" connection
 */

#include <WiFi.h>
#include <WiFiServer.h>
#include <WiFiClient.h>

// ===== WiFi Configuration =====
const char* ssid = "YOUR_WIFI_NAME";         // Replace with your WiFi name
const char* password = "YOUR_WIFI_PASSWORD"; // Replace with your WiFi password

// Network server on port 8080
WiFiServer server(8080);
WiFiClient client;

// Add this to your existing setup() function
void setupWiFi() {
  Serial.println("Setting up WiFi...");
  
  WiFi.begin(ssid, password);
  Serial.print("Connecting to WiFi");
  
  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }
  
  Serial.println();
  Serial.println("WiFi connected!");
  Serial.print("ESP32 IP address: ");
  Serial.println(WiFi.localIP());
  Serial.println("Use this IP in the GUI connection field");
  
  server.begin();
  Serial.println("Server started on port 8080");
}

// Add this to your existing loop() function
void sendDataToGUI(float soilPct, int rawSoil, int rawLdr, int lightAccumMin, int target, bool needWater, bool needLight) {
  // Check for new client connections
  if (!client.connected()) {
    client = server.available();
    if (client) {
      Serial.println("GUI connected!");
    }
  }
  
  // Send data to connected GUI
  if (client && client.connected()) {
    // Format: Same as your current serial output for easy parsing
    String dataString = String("Soil=") + rawSoil + 
                       " (" + String(soilPct, 1) + "%), " +
                       "LDR=" + rawLdr + ", " +
                       "LightMin=" + lightAccumMin + "/" + target + ", " +
                       "Water=" + (needWater ? 1 : 0) + ", " +
                       "Light=" + (needLight ? 1 : 0);
    
    client.println(dataString);
  }
}

/*
 * INTEGRATION INSTRUCTIONS:
 * 
 * 1. In your setup() function, add:
 *    setupWiFi();
 * 
 * 2. In your loop() function, after calculating all values, add:
 *    sendDataToGUI(soilPct, rawSoil, rawLdr, lightAccumMin, target, needWater, needLight);
 * 
 * 3. Update WiFi credentials at the top of this file
 * 
 * 4. Upload to ESP32 and check Serial Monitor for IP address
 * 
 * 5. In the GUI, select "ESP32 WiFi IP" and enter the IP address shown
 * 
 * EXAMPLE INTEGRATION:
 * 
 * void setup() {
 *   // ... your existing setup code ...
 *   setupWiFi();  // Add this line
 * }
 * 
 * void loop() {
 *   // ... your existing sensor reading and calculation code ...
 *   
 *   // After all calculations, add this line:
 *   sendDataToGUI(soilPct, rawSoil, rawLdr, lightAccumMin, target, needWater, needLight);
 *   
 *   delay(250); // Your existing delay
 * }
 */