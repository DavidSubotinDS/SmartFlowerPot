# 🚀 Quick Start Guide

## For Your Friend - Getting Started in 5 Minutes

### 1. **Prerequisites**
Make sure you have Java installed:
```bash
java -version
# Should show Java 11+ (tested with Java 17)
```

### 2. **Clone & Navigate**
```bash
git clone <your-github-repo-url>
cd plant-monitor-system/PlantMonitor
```

### 3. **Test the System (No Hardware Needed!)**

**Option A: PowerShell (Windows)**
```powershell
# Compile everything
javac *.java

# Terminal 1: Start sensor simulator
Start-Process java -ArgumentList "-cp", ".", "DataGenerator" -WindowStyle Normal

# Terminal 2: Start GUI
Start-Process java -ArgumentList "-cp", ".", "SimpleRealtimeGUI" -WindowStyle Normal
```

**Option B: Command Line (Any OS)**
```bash
# Compile
javac SimpleRealtimeGUI.java DataGenerator.java

# Terminal 1: Start sensor simulator  
java -cp . DataGenerator

# Terminal 2: Start GUI (new terminal)
java -cp . SimpleRealtimeGUI
```

### 4. **What You'll See**
- 📊 **DataGenerator window**: Shows simulated sensor data being generated
- 🖥️ **GUI window**: Live plant monitoring interface with real-time updates
- 🔄 **Live updates**: GUI refreshes every second with new sensor readings

### 5. **Try the Advanced GUI**
```bash
javac NetworkPlantMonitorGUI.java
java -cp . NetworkPlantMonitorGUI
```
- Select different plant types (Succulent, Herb, Tropical)
- See health status indicators
- Get care recommendations

### 6. **Understanding the Data**
The simulator generates:
- **Soil Moisture**: 400-800 (higher = more wet)
- **Light Level**: 200-600 (higher = brighter)
- **Updates**: Every 2 seconds

### 7. **ESP32 Hardware (Optional)**
If you want to try with real sensors:
1. Open `ESP32 V1/` folder in PlatformIO
2. Or simulate at [Wokwi.com](https://wokwi.com) using `diagram.json`
3. Connect: Soil sensor → GPIO 34, Light sensor → GPIO 35

## 🎯 That's It!
You now have a fully working real-time plant monitoring system! The GUI will immediately respond to any changes in plant conditions.

**Need help?** Check the main README.md for troubleshooting and detailed documentation.