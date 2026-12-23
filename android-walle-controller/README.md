# Wall-E Android controller · 0.2.0

For immediate use, open the ESP32's built-in remote on your phone. See START.md.

This directory is the optional native Kotlin/Compose client source. Open this directory in Android Studio with SDK 35 and JDK 17. The original export lacks the Gradle wrapper JAR and launch scripts. If needed, use a local Gradle 8.9 distribution to run `gradle wrapper --gradle-version 8.9`, then `gradlew.bat assembleDebug` on Windows or `./gradlew assembleDebug` on Linux. The expected output is app/build/outputs/apk/debug/app-debug.apk. The native build and hardware are unverified.

Join Wall-E Wi-Fi before opening the app. Use Link to reconnect. Only the local address 192.168.4.1 is permitted for cleartext traffic. The four IR digits show raw readings. Follow the floor check in START.md. Use one controller at a time. Test a link drop only with wheels clear of the ground. The 0.1 remote lacks the fresh-press flag required by the new firmware.
