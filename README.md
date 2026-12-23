# Wall-E | ESP32 rover

Drive a four-wheel rover from a phone over local Wi-Fi. The ESP32 hosts the controller page and streams sensor readings over WebSocket. No cloud account is needed.

Hold a direction to drive and release to stop. Four downward IR sensors watch for edges. The front HC-SR04 blocks forward motion within 25 cm. The controller shows the affected corner or obstacle warning and requires a fresh press to resume.

**[Setup, wiring and WebSocket protocol](START.md)** · [Firmware](WallEController/) · [Optional Android client](android-walle-controller/)

## First run

Copy `WallEController/Secrets.h.example` to `WallEController/Secrets.h` and replace the placeholder password before compiling. Follow the wiring guide and verify all four IR readings with the wheels raised. A motor cutoff allows coasting.

## Local checks

From the repository root with a C++11 compiler and Node.js installed, run

```sh
g++ -std=c++11 checks/drive.cpp -o /tmp/walle-drive && /tmp/walle-drive
node checks/remote.cjs
```

These tests exercise the drive logic and simulated browser events. They do not compile the Arduino sketch or the Android client.
 