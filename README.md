# Robolig Control - Teknofest Robot Control Platform

A production-grade Android application for controlling UGV (Unmanned Ground Vehicle) robots in Teknofest competitions and industrial applications.

## System Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        PHONE APP                            │
│  ┌──────────────────────┐    ┌─────────────────────────┐   │
│  │    USB Serial        │    │   WiFi Direct Video     │   │
│  │   (Deneyap Mini v2)  │    │      MJPEG Stream       │   │
│  └──────────┬───────────┘    └───────────┬─────────────┘   │
└─────────────┼──────────────────────────────┼─────────────────┘
              │                              │
              ▼                              ▼
┌─────────────────────────────────────────────────────────────┐
│                  DENEYAP MINI v2                            │
│           (Transparent NRF24 Bridge)                        │
│           NO PACKET PROCESSING - PASS THROUGH               │
└──────────────────────────────────────┬──────────────────────┘
                                       │
                                       │ NRF24
                                       ▼
┌─────────────────────────────────────────────────────────────┐
│                        ROBOT                                │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌─────────────────┐ │
│  │  NRF24   │ │  Motors  │ │    Arm   │ │   PTZ Camera    │ │
│  │ Receiver │ │  Control │ │  System  │ │   + Streaming   │ │
│  └──────────┘ └──────────┘ └──────────┘ └─────────────────┘ │
└─────────────────────────────────────────────────────────────┘
```

## Features

### Control Pages

**1. Vehicle Control Page**
- Fullscreen tactical camera feed with overlay
- Movement joystick with deadzone filtering
- Steering controls with real-time feedback
- Throttle/boost/brake controls
- Speedometer and telemetry
- Emergency stop

**2. Arm + PTZ Control Page**
- Persistent video feed
- PTZ camera joystick control
- 6-axis robotic arm control (servo sliders)
- Gripper open/close controls
- Arm presets (HOME, PICK, PLACE)
- Precision mode toggle
- Arm lock functionality

### Communication

- **32-byte binary packet protocol** optimized for NRF24
- **60Hz control loop** for vehicle movement
- **30Hz control loop** for arm/PTZ
- **10Hz telemetry** requests
- **500ms heartbeat** monitoring with watchdog timeout

### Safety Systems

- Emergency stop with hardware verification
- Watchdog timeout (2000ms)
- Auto-stop on disconnect
- Packet checksum validation
- Arm/vehicle lock states
- Low battery warnings
- Signal strength monitoring

## Technical Stack

- **Kotlin** - Primary language
- **Jetpack Compose** - Modern UI toolkit
- **MVVM** - Architecture pattern
- **Coroutines + Flow** - Reactive programming
- **Material 3** - Design system
- **Hilt** - Dependency injection
- **Navigation Compose** - In-app navigation
- **USB Serial** - felhr85/usb-serial-for-android
- **OkHttp** - Video streaming
- **MJPEG** - Video codec

## Packet Protocol

All packets are **exactly 32 bytes** for NRF24 compatibility:

| Byte | Field | Description |
|------|-------|-------------|
| 0 | Header | 0xAA (fixed) |
| 1 | Type | Packet type identifier |
| 2 | Sequence | Rolling sequence ID |
| 3 | Flags | Status flags |
| 4-27 | Payload | Data (24 bytes) |
| 28-30 | Timestamp | 3-byte timestamp |
| 31 | Checksum | XOR checksum |

### Packet Types

- `0x01` - Vehicle Control
- `0x02` - Arm Control
- `0x03` - PTZ Control
- `0x04` - Telemetry Request
- `0x05` - Telemetry Response
- `0x0E` - Emergency Stop
- `0x0F` - Heartbeat

## Hardware Requirements

### Android Device
- Android 8.0+ (API 26)
- USB OTG support
- WiFi Direct capability
- Landscape orientation locked

### Deneyap Mini v2 (Bridge)
- USB Serial at 115200 baud
- Transparent pass-through to NRF24
- No packet processing

### Robot
- NRF24 receiver (matching address)
- Motor controllers
- Servo-based arm system
- PTZ camera with MJPEG streaming

## Setup Instructions

1. **Install Android Studio** with latest stable version
2. **Connect Deneyap Mini v2** via USB OTG
3. **Configure WiFi Direct** connection to robot AP
4. **Grant USB permissions** when prompted
5. **Launch app** in landscape mode

## Building

```bash
# Clone and build
./gradlew assembleDebug

# Or install directly
./gradlew installDebug
```

## Project Structure

```
app/src/main/java/com/robolig/control/
├── data/
│   └── repository/
│       └── RobotRepository.kt
├── domain/
│   └── model/
│       └── RobotState.kt
├── presentation/
│   ├── components/
│   │   ├── Joystick.kt
│   │   ├── TelemetryDisplays.kt
│   │   └── VideoDisplay.kt
│   ├── screens/
│   │   ├── MainControlScreen.kt
│   │   ├── VehicleControlPage.kt
│   │   └── ArmControlPage.kt
│   ├── theme/
│   │   ├── Color.kt
│   │   ├── Theme.kt
│   │   └── Type.kt
│   ├── viewmodel/
│   │   └── MainViewModel.kt
│   └── MainActivity.kt
├── service/
│   ├── RobotControlService.kt
│   └── VideoStreamService.kt
├── usb/
│   └── UsbSerialManager.kt
├── video/
│   └── VideoStreamManager.kt
├── packets/
│   └── PacketProtocol.kt
└── di/
    └── AppModule.kt
```

## Development Team

Built for Teknofest 2024 Robolig Competition

## License

MIT License - For educational and competition use

---

**Note:** This is a high-performance real-time control application. Ensure proper safety protocols when operating hardware.
