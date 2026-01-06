# PeloSync

Android app that reads Peloton Bike+ metrics, calculates calories, stores workout history locally, and sends everything to Home Assistant via MQTT.

## Features

- **Live Metrics**: Power, cadence, resistance, speed
- **Calorie Tracking**: Based on power output and user profile (weight, age, fitness level)
- **Auto Workout Detection**: Starts when cadence >30 for 1s, ends after 60s of no movement
- **Workout History**: Stored locally on tablet
- **MQTT Publishing**: All metrics sent to Home Assistant
- **HA Auto-Discovery**: Sensors appear automatically in Home Assistant

## Requirements

- Peloton Bike+ (Gen 2) with Android tablet
- MQTT broker (e.g., Mosquitto)
- Home Assistant (optional, for dashboard/automations)

## Installation

1. Download APK from [Releases](https://github.com/doudar/PeloSync/releases)
2. Enable "Install from unknown sources" on Peloton tablet
3. Install APK via USB or file manager
4. Grant notification permission when prompted

## Setup

### Profile Setup
1. Open app → Profile tab
2. Enter weight, age, gender
3. Select fitness level (affects calorie accuracy)

### MQTT Setup
1. Go to Settings tab
2. Enter MQTT broker address and port
3. Add username/password if required
4. Set base topic (default: `pelosync`)
5. Tap "Connect" to test

### Home Assistant
1. Enable "Auto-Discovery" in Settings
2. Tap "Send Discovery Config"
3. Sensors appear under `sensor.pelosync_bike_*`

### Background Service
1. Tap "Start" in Background Service section
2. Enable "Start on boot" for auto-start

## MQTT Topics

| Topic | Description |
|-------|-------------|
| `pelosync/bike/power` | Current power (W) |
| `pelosync/bike/cadence` | Current cadence (RPM) |
| `pelosync/bike/resistance` | Current resistance (0-100) |
| `pelosync/bike/speed` | Calculated speed (km/h) |
| `pelosync/bike/calories` | Current workout calories |
| `pelosync/bike/calories_total` | Lifetime total calories |
| `pelosync/bike/workout_active` | true/false |
| `pelosync/bike/workout_duration` | Current workout seconds |
| `pelosync/bike/workout_summary` | JSON after each workout |
| `pelosync/bike/availability` | online/offline |

## Home Assistant Automations

```yaml
# Turn on fan when working hard
automation:
  - alias: "Workout Fan"
    trigger:
      - platform: numeric_state
        entity_id: sensor.pelosync_bike_power
        above: 150
    action:
      - service: fan.turn_on
        target:
          entity_id: fan.workout_room

# Notify when workout complete
  - alias: "Workout Complete"
    trigger:
      - platform: state
        entity_id: binary_sensor.pelosync_bike_workout_active
        from: "on"
        to: "off"
    action:
      - service: notify.mobile_app
        data:
          title: "Workout Complete!"
          message: "Burned {{ states('sensor.pelosync_bike_calories') }} calories"
```

## Building from Source

```bash
git clone https://github.com/doudar/PeloSync.git
cd PeloSync
./gradlew assembleRelease
```

APK will be at `app/build/outputs/apk/release/app-release.apk`

## Technical Details

- Reads sensor data via IPC to `com.onepeloton.affernetservice.AffernetService`
- Uses `transact(14)` to read BikeData parcel
- Calorie calculation: `(Power × Time) / (Efficiency × 1000) × 0.239`
- Speed calculation: Newton-Raphson solver for `P = Crr×m×g×v + 0.5×Cd×A×ρ×v³`

## Credits

- Sensor reading approach from [Grupetto](https://github.com/selalipop/grupetto)
- Part of the [OpenPelo](https://github.com/doudar/OpenPelo) ecosystem

## License

MIT
