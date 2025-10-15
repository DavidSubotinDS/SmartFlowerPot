/*  ESP32 + Soil (potenciometar) + LDR + SSD1306 (OLED) + Buzzer
    - Serial meni za izbor biljke
    - Prag vlage (%), dnevni cilj "svetlo-minuta"
    - Sim režim: 1 "minuta" = 5 sekundi (SIM_MIN_MS)
    - Alarm "ZALI BILJKU!" / "VIŠE SVETLA!" na OLED + Serial (+ beep)

   POVEZIVANJE (Wokwi):
   - Potentiometer (soil):  SIG -> GPIO34, VCC -> 3V3, GND -> GND
   - Photoresistor sensor:  AO  -> GPIO35, VCC -> 3V3, GND -> GND
   - SSD1306 (128x64 I2C):  SDA -> GPIO21, SCL -> GPIO22, VCC -> 3V3, GND -> GND
   - Buzzer (opciono):      +   -> GPIO13,  -  -> GND
   - (opciono RGB LED):     preskočeno u ovom kodu radi jednostavnosti
*/

#include <Wire.h>
#include <Adafruit_GFX.h>
#include <Adafruit_SSD1306.h>

#define SOIL_PIN   34   // potenciometar = "vlaga"
#define LDR_PIN    35   // LDR analog
#define BUZZER_PIN 13   // opciono

// OLED
#define SCREEN_WIDTH 128
#define SCREEN_HEIGHT 64
Adafruit_SSD1306 display(SCREEN_WIDTH, SCREEN_HEIGHT, &Wire, -1);

// --- Kalibracija vlage (prilagodi u Wokwi pomeranjem potenciometra) ---
int dryCal = 3500;  // "suvo" (veća ADC vrednost)
int wetCal = 1200;  // "vlažno" (manja ADC vrednost)

// --- Simulacija vremena ---
const unsigned long SIM_MIN_MS = 5000; // 5 s = 1 "svetlo-minuta" (za brzi test)
const int SOIL_DWELL_MIN = 3;          // 3 "minuta" ispod praga -> alarm za vodu

// Map float
float mapf(long x, long in_min, long in_max, float out_min, float out_max) {
  return (float)(x - in_min) * (out_max - out_min) / (float)(in_max - in_min) + out_min;
}

// Profil biljke
struct PlantProfile {
  const char* name;
  int soilMinPercent;      // minimalna vlaga (%)
  int lightTargetMin;      // dnevni cilj svetla (realno)
  int lightTargetSimMin;   // target za simulaciju (brzi test)
  int ldrThresholdRaw;     // prag LDR (0..4095) - "sada je dovoljno svetlo"
};

// Primeri (pragove možeš menjati po potrebi)
PlantProfile profiles[] = {
  { "Sukulent/Kaktus",      30, 240,  8,  2800 },
  { "Sobna zelenica",       40, 180,  6,  2600 },
  { "Zacinsko bilje",       45, 300, 10,  3000 }
};
const int PROFILES = sizeof(profiles)/sizeof(profiles[0]);

// Izbor profila
int selected = 0;
bool simMode = true; // u Wokwi koristimo sim target

// Stanje merenja
unsigned long lastMinTick = 0;
int lightAccumMin = 0;     // skupljeni "svetlo-minuti" u toku dana
int soilBelowCount = 0;    // koliko "minuta" smo ispod praga vlage uzastopno

// Helper: beep
void beep(uint16_t freq = 2000, uint16_t ms = 150) {
  tone(BUZZER_PIN, freq);   // pokreni ton
  delay(ms);
  noTone(BUZZER_PIN);       // zaustavi ton
}


// OLED prikaz glavnog ekrana
void drawUI(float soilPct, int rawLdr, bool needWater, bool needLight) {
  display.clearDisplay();
  display.setTextColor(SSD1306_WHITE);
  display.setTextSize(1);

  display.setCursor(0, 0);
  display.printf("Biljka: %s\n", profiles[selected].name);

  display.setCursor(0, 12);
  display.printf("Vlaga: %5.1f%%  (min %d%%)\n", soilPct, profiles[selected].soilMinPercent);

  int target = simMode ? profiles[selected].lightTargetSimMin : profiles[selected].lightTargetMin;
  display.setCursor(0, 24);
  display.printf("Svetlo: %d/%d min", lightAccumMin, target);

  display.setCursor(0, 36);
  display.printf("LDR raw: %d  thr:%d", rawLdr, profiles[selected].ldrThresholdRaw);

  // Istaknute poruke
  if (needWater || needLight) {
    display.setTextSize(2);
    display.setCursor(0, 48);
    if (needWater && needLight) {
      display.print("VODA + SVETLO!");
    } else if (needWater) {
      display.print("ZALI BILJKU!");
    } else if (needLight) {
      display.print("VISE SVETLA!");
    }
  }
  display.display();
}

// Serijski meni
void printMenu() {
  Serial.println();
  Serial.println(F("=== Izbor biljke ==="));
  for (int i = 0; i < PROFILES; i++) {
    Serial.printf("%d) %s (min vlaga %d%%, cilj svetla %d min, LDR thr %d)\n",
                  i + 1, profiles[i].name, profiles[i].soilMinPercent,
                  simMode ? profiles[i].lightTargetSimMin : profiles[i].lightTargetMin,
                  profiles[i].ldrThresholdRaw);
  }
  Serial.println(F("Unesi broj [1..n] + ENTER, ili samo ENTER za podrazumevani (1)."));
}

// Čitanje izbora s tastature (sa kratkim timeout-om)
int readSelection(unsigned long timeoutMs = 7000) {
  unsigned long start = millis();
  String line = "";
  while (millis() - start < timeoutMs) {
    if (Serial.available()) {
      char c = Serial.read();
      if (c == '\r') continue;
      if (c == '\n') break;
      if (isDigit((unsigned char)c)) line += c;
    }
  }
  if (line.length() == 0) return 0; // default 0
  int v = line.toInt();
  if (v < 1 || v > PROFILES) return 0;
  return v - 1;
}

void setup() {
  Serial.begin(115200);
  delay(200);

  // OLED
  Wire.begin(21, 22); // ESP32: SDA=21, SCL=22
  if (!display.begin(SSD1306_SWITCHCAPVCC, 0x3C)) {
    Serial.println(F("SSD1306 init fail!"));
    for (;;);
  }
  display.clearDisplay();
  display.display();

  // Buzzer (opciono)
  pinMode(BUZZER_PIN, OUTPUT);

  // Meni i izbor
  printMenu();
  selected = readSelection(); // 0-based
  Serial.printf(">> Izabrano: %s\n", profiles[selected].name);
  Serial.println(simMode ? "SIM REZIM: ciljevi svetla su skraceni." : "REALNI REZIM: puni ciljevi svetla.");

  // Start tick
  lastMinTick = millis();
}

void loop() {
  // --- Citanje senzora ---
  int rawSoil = analogRead(SOIL_PIN); // 0..4095
  int rawLdr  = analogRead(LDR_PIN);  // 0..4095

  // Vlaga u %
  float soilPct = 100.0 - constrain(mapf(rawSoil, wetCal, dryCal, 0, 100), 0, 100);

  // Da li trenutno ima dovoljno svetla (LDR iznad praga)?
  bool lightOk = (rawLdr >= profiles[selected].ldrThresholdRaw);

  // Akumulacija "svetlo-minuta" na svakih SIM_MIN_MS
  if (millis() - lastMinTick >= SIM_MIN_MS) {
    lastMinTick += SIM_MIN_MS;
    if (lightOk) {
      lightAccumMin++;
    }
  }

  // Logika alarma za VLAGU (potreba za vodom) – uzastopno ispod praga
  bool soilLow = (soilPct < profiles[selected].soilMinPercent);
  if (soilLow) soilBelowCount++;
  else soilBelowCount = 0;

  bool needWater = (soilBelowCount >= SOIL_DWELL_MIN);

  // Logika za SVETLO – treba vise svetla ako na kraju "dana" nismo ispunili cilj
  // Ovde "dan" ne merimo realno; jednostavno poredi akumulirano sa ciljem i
  // daje preporuku dok ne dostignes target (za simulaciju je OK).
  int target = simMode ? profiles[selected].lightTargetSimMin : profiles[selected].lightTargetMin;
  bool needLight = (lightAccumMin < target);

  // OLED + Serial poruka
  drawUI(soilPct, rawLdr, needWater, needLight);

  // "Popup" poruke u Serial + kratak beep kada prvi put detektuje potrebu
  static bool prevWater = false, prevLight = false;
  if (needWater && !prevWater) {
    Serial.println("ALARM: ZALI BILJKU! (vlaga ispod praga u kontinuitetu)");
    beep(1800, 120);
  }
  if (needLight && !prevLight) {
    Serial.println("UPOZORENJE: VISE SVETLA! (dnevni cilj svetla jos nije ispunjen)");
    beep(2500, 80);
  }
  prevWater = needWater;
  prevLight = needLight;

  // JSON output for PlantMonitor Java app
  Serial.printf("{\"ts\":%lu,\"soil_raw\":%d,\"soil_pct\":%.1f,\"light_raw\":%d,\"light_pct\":%.1f,\"led\":%s}\n",
                millis(), rawSoil, soilPct, rawLdr, (rawLdr / 4095.0) * 100.0, needWater || needLight ? "true" : "false");
  
  // Debug output (can be commented out when testing with Java app)
  // Serial.printf("Soil=%d (%.1f%%), LDR=%d, LightMin=%d/%d, Water=%d, Light=%d\n",
  //              rawSoil, soilPct, rawLdr, lightAccumMin, target, needWater, needLight);

  delay(250); // glavni ciklus
}
