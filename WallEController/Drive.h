#pragma once
#include <stdint.h>

enum class Motion { Stop, Forward, Backward, Left, Right };

struct Drive {
  static constexpr uint32_t TIMEOUT = 500;
  static constexpr uint32_t FRONT_FRESH = 300;
  static constexpr float LIMIT = 25.0f;
  Motion motion = Motion::Stop;
  int owner = -1, speed = 0;
  uint32_t lastDrive = 0, sampledAt = 0;
  float front = 0;
  uint8_t levels = 0, edges = 15, lastEdges = 0;
  bool emergency = false;
  const char* reason = "idle";

  bool valid(uint32_t now) const {
    return front >= 2 && front <= 400 && now - sampledAt < FRONT_FRESH;
  }
  const char* blocked(Motion dir, uint32_t now) const {
    if (emergency) return "emergency_stop";
    if (edges) return "edge";
    if (dir == Motion::Forward) {
      if (!valid(now)) return "no_echo";
      if (front <= LIMIT) return "front_obstacle";
    }
    return nullptr;
  }
  void stop(const char* why) {
    motion = Motion::Stop;
    owner = -1;
    speed = 0;
    reason = why;
    lastEdges = edges;
  }
  void check(uint32_t now) {
    if (motion == Motion::Stop) return;
    if (const char* why = blocked(motion, now)) stop(why);
    else if (now - lastDrive >= TIMEOUT) stop("watchdog");
  }
  void sampleIR(uint8_t raw, uint8_t floorLevels, uint32_t now) {
    levels = raw;
    edges = (raw ^ floorLevels) & 15;
    check(now);
  }
  void range(float cm, uint32_t now) {
    front = cm;
    sampledAt = now;
    check(now);
  }
  void latch(bool active) {
    emergency = active;
    stop(active ? "emergency_stop" : "released");
  }
  void release(int client, const char* why = "released") {
    if (client == owner) stop(why);
  }
  // Only a fresh button press can start motion. Held-button repeats cannot
  // restart after a trip, a disconnect, a timeout, or an emergency stop.
  void drive(int client, Motion dir, int pct, bool start, uint32_t now) {
    check(now);
    if (dir == Motion::Stop || pct <= 0 || pct > 100) {
      release(client);
      return;
    }
    if (motion == Motion::Stop) {
      if (!start) return;
    } else if (owner != client || dir != motion) return;
    if (const char* why = blocked(dir, now)) {
      stop(why);
      return;
    }
    motion = dir;
    speed = pct;
    owner = client;
    lastDrive = now;
    reason = "none";
    lastEdges = 0;
  }
};
 