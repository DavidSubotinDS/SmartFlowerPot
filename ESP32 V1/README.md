# ESP32 Plant Monitor - Wokwi Simulation Project

Ovaj projekat je sistem za monitoring biljaka koji koristi ESP32 mikrokontroler sa senzorima vlage zemljišta, senzorima svetla (LDR), OLED ekranom i buzzer-om za alarme.

## Funkcionalnosti

- **Monitoring vlage zemljišta** - koristi potenciometar kao simulaciju senzora vlage
- **Monitoring svetla** - koristi LDR sensor za merenje intenziteta svetla
- **OLED ekran** - prikazuje status sistema, vrednosti senzora i alarme
- **Buzzer** - izdaje zvučne alarme kada je potrebno zalivanje ili više svetla
- **Izbor profila biljke** - 3 predefinisana profila sa različitim zahtevima

## Komponente (Wokwi simulacija)

- ESP32 Dev Kit v1
- Potenciometar (simulacija senzora vlage)
- LDR sensor (senzor svetla)
- SSD1306 OLED ekran (128x64)
- Buzzer
- Photoresistor sensor (dodatni LDR)

## Povezivanje

| Komponenta | ESP32 Pin | Napojanje |
|------------|-----------|-----------|
| Potenciometar (vlaga) | GPIO34 | 3V3, GND |
| LDR sensor | GPIO35 | 3V3, GND |
| OLED SSD1306 SDA | GPIO21 | 3V3, GND |
| OLED SSD1306 SCL | GPIO22 | - |
| Buzzer | GPIO13 | GND |

## Kako pokrenuti

### VS Code + PlatformIO + Wokwi

1. **Instaliranje biblioteka:**
   ```
   PlatformIO će automatski instalirati potrebne biblioteke iz platformio.ini
   ```

2. **Build:**
   - Otvorite Terminal u VS Code (Ctrl+`)
   - Pokrenite: `pio run`
   ili koristite PlatformIO toolbar

3. **Wokwi simulacija:**
   - Otvorite Command Palette (Ctrl+Shift+P)
   - Kucajte "Wokwi" i odaberite "Wokwi: Start Simulator"
   - Ili pritisnite F1 > "Wokwi: Start Simulator"

### Korišćenje

1. **Izbor biljke:**
   - Kada se sistem pokrene, Serial Monitor će prikazati meni
   - Unesite broj (1-3) za izbor profila biljke:
     - 1: Sukulent/Kaktus (30% vlaga, 8 min svetla)
     - 2: Sobna zelenica (40% vlaga, 6 min svetla)  
     - 3: Zacinsko bilje (45% vlaga, 10 min svetla)

2. **Monitoring:**
   - OLED ekran prikazuje trenutne vrednosti i status
   - Serial Monitor prikazuje detaljne informacije
   - Buzzer se aktivira kad su potrebni voda/svetlo

3. **Simulacija:**
   - Pomerajte potenciometar za simulaciju vlage zemljišta
   - Pomerajte slider na LDR sensoru za simulaciju svetla
   - 1 "minuta" = 5 sekundi u simulaciji

## Profili biljaka

| Profil | Min. vlaga | Cilj svetla (sim) | LDR prag |
|--------|------------|-------------------|----------|
| Sukulent/Kaktus | 30% | 8 min | 2800 |
| Sobna zelenica | 40% | 6 min | 2600 |
| Zacinsko bilje | 45% | 10 min | 3000 |

## Alarmi

- **ZALI BILJKU!** - kada je vlaga ispod praga 3+ "minuta"
- **VIŠE SVETLA!** - kada dnevni cilj svetla nije ispunjen

## Fajlovi projekta

- `src/main.cpp` - glavni kod
- `platformio.ini` - PlatformIO konfiguracija
- `diagram.json` - Wokwi simulacija
- `wokwi.toml` - Wokwi konfiguracija