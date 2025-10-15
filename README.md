# 🌱 Plant Monitor System

A comprehensive real-time plant monitoring system combining ESP32 hardware with a Java GUI application. Monitor soil moisture, light levels, and plant health with live updates and multiple plant profiles.

## 📋 Project Overview

This project consists of two main components:
1. **ESP32 Firmware** - Hardware sensor monitoring with OLED display
2. **Java GUI Application** - Real-time desktop monitoring interface

## 🚀 Features

### Hardware (ESP32)
- **Soil Moisture Monitoring** - Potentiometer-based moisture sensing
- **Light Level Detection** - LDR (Light Dependent Resistor) sensor
- **OLED Display** - Real-time status and readings
- **Multiple Plant Profiles** - Succulent, Herb, and Tropical presets
- **Visual/Audio Alerts** - LED indicators and buzzer notifications
- **Wokwi Simulation** - Test without physical hardware

### Software (Java GUI)
- **Real-Time Data Display** - Live sensor readings with 1-second updates
- **Plant Status Dashboard** - Health indicators and care recommendations
- **Multiple Interface Options** - Simple and advanced GUI versions
- **File-Based Data Exchange** - Compatible with ESP32 output
- **Plant Profile Management** - Customizable care parameters

## 🏗️ Project Structure

```
├── ESP32 V1/                    # ESP32 Firmware & Wokwi Project
│   ├── src/main.cpp            # Main ESP32 code
│   ├── diagram.json            # Wokwi circuit diagram
│   ├── platformio.ini          # PlatformIO configuration
│   └── wokwi.toml             # Wokwi project settings
│
├── PlantMonitor/               # Java GUI Application
│   ├── pom.xml                 # Maven configuration (Java 21)
│   ├── NetworkPlantMonitorGUI.java    # Advanced real-time GUI
│   ├── PlantMonitorSwingGUI.java      # Standard GUI version
│   ├── SimpleRealtimeGUI.java          # Lightweight GUI
│   ├── DataGenerator.java              # Sensor data simulator
│   └── src/main/               # Maven project structure
│       ├── java/com/plantmonitor/     # Main application code
│       └── resources/                  # CSS and FXML files
│
└── README.md                   # This file
```

## 🔧 Setup Instructions

### Prerequisites
- **Java 17+** (tested with OpenJDK 17.0.15)
- **PlatformIO** (for ESP32 development)
- **Git** (for cloning the repository)

### Quick Start - Software Only

1. **Clone the repository:**
   ```bash
   git clone <your-repo-url>
   cd plant-monitor-system
   ```

2. **Navigate to PlantMonitor directory:**
   ```bash
   cd PlantMonitor
   ```

3. **Compile the applications:**
   ```bash
   javac SimpleRealtimeGUI.java
   javac DataGenerator.java
   javac NetworkPlantMonitorGUI.java
   ```

4. **Run the system:**
   ```bash
   # Terminal 1: Start data generator (simulates ESP32)
   java DataGenerator
   
   # Terminal 2: Start GUI (in a new terminal)
   java SimpleRealtimeGUI
   # OR for advanced GUI:
   java NetworkPlantMonitorGUI
   ```

### Hardware Setup (ESP32)

1. **Open ESP32 project in PlatformIO:**
   ```bash
   cd "ESP32 V1"
   pio run
   ```

2. **For Wokwi Simulation:**
   - Open `diagram.json` in [Wokwi.com](https://wokwi.com)
   - Run the simulation
   - Monitor serial output

3. **Hardware Connections:**
   - **Soil Sensor:** Connect potentiometer to GPIO 34
   - **Light Sensor:** Connect LDR to GPIO 35
   - **OLED Display:** I2C connection (SDA: GPIO 21, SCL: GPIO 22)
   - **LED Indicator:** GPIO 2
   - **Buzzer:** GPIO 4

## 🖥️ Usage

### GUI Applications

1. **SimpleRealtimeGUI** - Basic monitoring interface
   - Live sensor readings
   - Simple status display
   - Test data generation button

2. **NetworkPlantMonitorGUI** - Full-featured interface
   - Plant profile selection (Succulent, Herb, Tropical)
   - Health status indicators
   - Care recommendations
   - Real-time data visualization

3. **DataGenerator** - Sensor simulation
   - Generates realistic sensor data
   - Updates every 2 seconds
   - Writes to `sensor_data.txt`

### ESP32 Operation

- **Power On:** System initializes and shows plant profile
- **Sensor Readings:** Continuous monitoring every 2 seconds
- **Alerts:** LED and buzzer activate when care is needed
- **OLED Display:** Shows current readings and plant status

## 📊 Data Format

The system uses a simple text-based protocol for data exchange:

```
SENSOR_DATA: Soil: 750, Light: 300
Status: Active
Timestamp: 1729025400000
```

**Sensor Value Ranges:**
- **Soil Moisture:** 300-900 (higher = more moisture)
- **Light Level:** 100-800 (higher = brighter)

## 🌿 Plant Profiles

### Succulent
- **Soil Target:** 25% (drought-resistant)
- **Light Target:** 60 minutes/day
- **Care:** Low water, moderate light

### Herb (Basil/Parsley)
- **Soil Target:** 50% (moderate moisture)
- **Light Target:** 120 minutes/day
- **Care:** Regular water, good light

### Tropical
- **Soil Target:** 70% (high moisture)
- **Light Target:** 90 minutes/day
- **Care:** Consistent moisture, filtered light

## 🔄 Real-Time Features

- **Live Updates:** GUI refreshes every second
- **Immediate Response:** Changes in sensor values appear instantly
- **File Monitoring:** Automatic detection of new sensor data
- **Status Indicators:** Color-coded health status (Good/Warning/Critical)

## 🛠️ Development Notes

### Java Version Compatibility
- Project configured for Java 21 in `pom.xml`
- Tested and working with Java 17 runtime
- Uses Swing for GUI (no external dependencies)

### ESP32 Libraries Required
- `Adafruit SSD1306` - OLED display driver
- `Adafruit GFX Library` - Graphics library
- `Wire` - I2C communication

### File System Integration
- ESP32 can write to SD card or serial output
- Java GUI monitors `sensor_data.txt` for updates
- Cross-platform file-based communication

## 🔧 Troubleshooting

### Common Issues

1. **Java ClassNotFoundException:**
   ```bash
   # Use explicit classpath
   java -cp . SimpleRealtimeGUI
   ```

2. **ESP32 Compilation Errors:**
   ```bash
   # Update PlatformIO libraries
   pio lib update
   pio run --target clean
   pio run
   ```

3. **GUI Not Updating:**
   - Check if `sensor_data.txt` exists
   - Verify DataGenerator is running
   - Ensure file permissions allow read/write

### Windows PowerShell Launch
If having issues with java command:
```powershell
Start-Process java -ArgumentList "-cp", ".", "SimpleRealtimeGUI" -WindowStyle Normal
```

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Test with both simulation and hardware
5. Submit a pull request

## 📄 License

This project is open-source and available under the MIT License.

## 🏆 Achievements

- ✅ Java 21 LTS upgrade completed
- ✅ Real-time GUI with immediate sensor response
- ✅ ESP32 integration with multiple sensors
- ✅ Wokwi simulation support
- ✅ Multiple plant profile management
- ✅ Cross-platform compatibility
- ✅ File-based data exchange protocol

## 📞 Support

For questions or issues:
1. Check the troubleshooting section
2. Review the sensor data format
3. Test with DataGenerator simulation first
4. Verify hardware connections for ESP32

---
**Happy Plant Monitoring!** 🌱💚