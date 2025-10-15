# Plant Monitor

A Java desktop application for monitoring plant sensor data from ESP32 devices via USB serial connection.

## Features

- **Real-time monitoring**: Displays live soil moisture and light level readings
- **Plant profiles**: Predefined and customizable plant care profiles with threshold ranges
- **Visual dashboard**: Progress bars, color-coded status indicators, and live charts
- **Notifications**: System tray and in-app notifications when plants need attention
- **Persistent configuration**: Saves plant profiles and preferences between sessions
- **Cross-platform**: Runs on Windows, macOS, and Linux

## Requirements

- Java 21 or higher
- Maven 3.6+
- ESP32 device sending NDJSON data over USB serial at 115200 baud

## Expected Data Format

The ESP32 should send newline-delimited JSON (NDJSON) at 115200 baud, one JSON object per line:

```json
{"ts":123456,"soil_raw":2100,"soil_pct":47.5,"light_raw":1200,"light_pct":62.0,"led":false}
```

Required fields:
- `soil_pct`: Soil moisture percentage (0-100)
- `light_pct`: Light level percentage (0-100)
- `soil_raw`: Raw ADC value for soil sensor
- `light_raw`: Raw ADC value for light sensor

Optional fields:
- `ts`: Timestamp (defaults to current time if missing)
- `led`: LED status boolean

## Building and Running

### Quick Start

```bash
# Clone or download the project
cd PlantMonitor

# Run directly with Maven
mvn clean javafx:run
```

### Build Fat JAR

```bash
# Build executable JAR with all dependencies
mvn clean package -Pfatjar

# Run the JAR
java -jar target/plant-monitor-1.0.0-fat.jar
```

### Running Tests

```bash
mvn test
```

## Usage

### Serial Connection

1. Connect your ESP32 device via USB
2. Click "Refresh" to scan for available serial ports
3. Select your ESP32's port (typically COM3, COM4 on Windows or /dev/ttyUSB0, /dev/ttyACM0 on Linux)
4. Click "Connect" to start receiving data

### Plant Profiles

The application comes with built-in profiles:

- **Succulent**: Soil 20-40%, Light 60-100%
- **Basil**: Soil 45-70%, Light 50-90%  
- **Ficus**: Soil 35-60%, Light 40-80%
- **Tomato**: Soil 50-75%, Light 70-100%

#### Managing Profiles

1. Select a profile from the dropdown to change active monitoring thresholds
2. Use the sliders to adjust threshold ranges in real-time
3. Click "Manage Profiles..." to add, edit, or delete profiles
4. All changes are automatically saved

### Dashboard

- **Value displays**: Current sensor readings with large, clear text
- **Status indicators**: Color-coded labels (OK, TOO DRY/WET, TOO DARK/BRIGHT)
- **Progress bars**: Visual representation of current levels
- **Live charts**: 60-second rolling history of both sensors
- **Pause toggle**: Stops data collection without disconnecting

### Notifications

- System tray notifications appear when sensors are out of range for 30+ seconds
- In-app alert banner shows serial connection errors
- Notifications are debounced to prevent spam

## Troubleshooting

### Serial Port Issues

**Windows:**
- Check Device Manager for COM port assignments
- Try different USB cables/ports
- Install ESP32 USB drivers if needed

**macOS:**
- Ports typically appear as `/dev/cu.usbserial-*` or `/dev/cu.SLAB_USBtoUART`
- May need to install CP210x or CH340 drivers

**Linux:**  
- Ports usually at `/dev/ttyUSB*` or `/dev/ttyACM*`
- Add user to `dialout` group: `sudo usermod -a -G dialout $USER`
- Log out and back in after adding to group

### Connection Problems

1. **Port not found**: Click "Refresh" to rescan ports
2. **Permission denied**: Check user permissions (Linux/macOS)
3. **Connection failed**: Ensure ESP32 is not used by other software
4. **No data received**: Verify ESP32 is sending correct JSON format at 115200 baud
5. **Malformed data**: Check serial output - app ignores invalid JSON silently

### Performance Issues

- **High CPU usage**: Try pausing data collection when not needed
- **Memory usage**: App keeps only 60 seconds of chart data in memory
- **UI lag**: Reduce update frequency by modifying `Timeline` in `MainController`

### Configuration Issues

Configuration is stored in `${user.home}/.plant-monitor/config.json`:

- **Windows**: `C:\Users\[username]\.plant-monitor\config.json`
- **macOS**: `/Users/[username]/.plant-monitor/config.json`  
- **Linux**: `/home/[username]/.plant-monitor/config.json`

Delete this file to reset to default settings.

## Development

### Project Structure

```
src/main/java/com/plantmonitor/
├── MainApp.java                    # JavaFX application entry point
├── MainController.java             # Main UI controller
├── model/
│   ├── SensorReading.java         # Data model for sensor readings
│   ├── PlantProfile.java          # Plant profile with thresholds
│   ├── Range.java                 # Min/max range utility
│   └── Status.java                # Status enumeration
├── service/
│   ├── SerialService.java         # Serial communication handler
│   ├── StatusEvaluator.java       # Status evaluation and notifications
│   ├── ConfigStore.java           # Configuration persistence
│   └── NotificationService.java   # System tray notifications
└── ui/
    └── ManageProfilesDialog.java   # Profile management dialog

src/main/resources/
├── main.fxml                      # Main UI layout
└── style.css                     # Application styles

src/test/java/                     # Unit tests
```

### Key Technologies

- **JavaFX**: Modern UI framework with FXML layouts
- **jSerialComm**: Cross-platform serial communication
- **Jackson**: JSON parsing and configuration serialization
- **JUnit 5**: Unit testing framework

### Contributing

1. Fork the repository
2. Create a feature branch
3. Add tests for new functionality
4. Ensure all tests pass: `mvn test`
5. Submit a pull request

## License

This project is provided as-is for educational purposes.