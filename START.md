# 🚀 Getting Started

Welcome to the **[Project Name]**! This guide will help you set up the project on your local machine for development and testing purposes.

## 📋 Table of Contents
- [Prerequisites](#-prerequisites)
- [Installation](#-installation)
- [Configuration](#-configuration)
- [Usage](#-usage)
- [Running Tests](#-running-tests)
- [Contributing](#-contributing)
- [License](#-license)

## 📦 Prerequisites

Before you begin, ensure you have the following software installed on your system:
- **Node.js** (v18.x or higher) - [Download here](https://nodejs.org/)
- **npm** or **yarn** (comes with Node.js)
- **Git** - [Download here](https://git-scm.com/downloads)

## ⚙️ Installation

1. **Clone the repository**
   ```bash
   git clone https://github.com/your-username/your-repo.git
   cd your-repo
# Wall-E | ESP32 rover

## Upload and connect

1. Copy `WallEController/Secrets.h.example` to `WallEController/Secrets.h` and set a unique 8–63 character Wi-Fi password. Keep Secrets.h local. Open WallEController.ino in Arduino IDE.
2. In Arduino IDE, use ESP32 Dev Module with esp32 by Espressif Systems 3.x. In Library Manager search for **WebSockets** by **Markus Sattler** (Links2004) and install **ArduinoJson** by Benoit Blanchon 7.x. The board package includes WiFi, WebServer and LEDC PWM. This version holds the servo straight using LEDC.
3. If WebSocketsServer.h is missing, download the ZIP from https://github.com/Links2004/arduinoWebSockets using Code → Download ZIP, then choose Sketch → Include Library → Add .ZIP Library. Click Verify.
4. Disconnect the battery and isolate external 5 V from the ESP32 while uploading over USB. Unplug USB before reconnecting buck power. Keep the wheels suspended. Start with the motor power branch off.
5. Join **Wall-E** with your private password and choose to stay on the network without internet. Open http://192.168.4.1/ in Chrome. The browser remote is built in. Refresh if an older remote is cached. A native APK is optional.

## Check the warning before driving

Use all four downward-facing digital IR modules at 3.3 V with common ground. Do not feed 5 V outputs to ESP32 pins. If an open-collector module lacks a pull-up, add an external pull-up to 3.3 V. A floating or constant reading cannot detect a ledge reliably.

Place the normal floor surface under each sensor at its mounted height, keeping wheels free. With the default FLOOR_LEVEL all four digits should be 0. Remove the surface from under one sensor at a time. The matching digit should become 1 and the corner should show EDGE. If a sensor consistently reads 1 on the floor and 0 over a gap, change just its FLOOR_LEVEL entry to HIGH and upload again. For a reading that never changes, check OUT, power, sensor height and the module trim pot. Dark surfaces can look like gaps.

With power off, reconnect the motor supply only after checking motor ratings. With wheels still suspended, test briefly at low power. Move a card away under one corner during a held command. Both sides must lose drive, even when turning or reversing. Restore the card while still holding the button. No motion should resume until you release and press again. If physical forward or steering is reversed, correct REVERSE_A, REVERSE_B or A_IS_LEFT before floor use.

- Any lost corner cuts both enable outputs. Place the robot back on a supported surface by hand. No automatic steering or backing up.
- The centered front sensor blocks forward at 25 cm or less, with no echo, or when a reading is stale. Reverse and turns remain manual when all four corners detect floor. No rear ultrasonic is used.
- Releasing the direction, losing the controller, or missing drive updates for 500 ms cuts drive. Emergency stop stays latched until explicitly released or rebooted. A new press is required. The motors can coast after power is cut. Allow room and test on the ground, away from actual drops.

## Wiring

| Signal | ESP32 GPIO |
|---|---|
| ENA, IN1, IN2 | 13, 12, 14 |
| IN3, IN4, ENB | 27, 26, 25 |
| Front TRIG, ECHO | 16, 4 via 1 kΩ from Echo and 2 kΩ to ground |
| Servo signal | 2 |
| FL, FR, RL, RR | 5, 17, 33, 32 |

Keep ENA and ENB jumpers off. Use a common ground. Regulated 5 V feeds ESP32 5V/VIN, HC-SR04 and servo with adequate current. When feeding the driver's 5 V logic externally, remove its separate 5V-EN jumper. Keep raw motor supply off the breadboard.

## WebSocket

Use ws://192.168.4.1:81/ with one active remote. First press sends `{"type":"drive","direction":"forward","speed":35,"start":true}`. Send the same with start false every 150 ms while held. Directions are forward, backward, left, right. Release sends `{"type":"stop"}`. Emergency latch uses `{"type":"estop","active":true}` and an explicit false to release. The first moving client owns the drive until a stop. Observers can read telemetry.

Telemetry includes direction, speed (% duty), frontDistanceCm (null if invalid), servoAngle (commanded center), irRaw (0/1), ir (true means lost floor), edgeMask, lastEdgeMask, warning, emergencyStop, interventionReason and watchdogTimeoutMs. Corner order is FL, FR, RL, RR from bit 0 up. The heading and speed are motor commands, not measured wheel feedback.

The checks directory contains host logic tests and a Node.js test of the page handlers with simulated WebSocket events. These do not validate electrical connections or substitute for an ESP32 build.

Hardware API references: https://docs.espressif.com/projects/arduino-esp32/en/latest/api/ledc.html and https://docs.espressif.com/projects/esp-idf/en/latest/esp32/api-reference/peripherals/gpio.html
