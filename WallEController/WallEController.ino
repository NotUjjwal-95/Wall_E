#include "Secrets.h"
#include <Arduino.h>
#include <WiFi.h>
#include <WebServer.h>
#include <WebSocketsServer.h>
#include <ArduinoJson.h>
#include "Drive.h"
#include "Remote.h"

// Edit these only if your raw IR readings on solid floor differ.
// Order: front left, front right, rear left, rear right.
constexpr uint8_t FLOOR_LEVEL[] = { LOW, LOW, LOW, LOW };
constexpr uint8_t IR_PIN[] = {5, 17, 33, 32};
constexpr uint8_t ENA=13, IN1=12, IN2=14, IN3=27, IN4=26, ENB=25;
constexpr uint8_t TRIG=16, ECHO=4, PAN=2;
constexpr bool REVERSE_A=false, REVERSE_B=false; // flip if a side runs backwards
constexpr bool A_IS_LEFT=true;
constexpr int CENTER_US=1450; // same midpoint as the 500–2400 us servo test
const char* const NAMES[] = {"frontLeft","frontRight","rearLeft","rearRight"};
const char* const CORNERS[] = {"FL","FR","RL","RR"};
WebSocketsServer ws(81);
WebServer web(80);
SemaphoreHandle_t gate;
Drive car;
bool dirty=true;
uint32_t nextPing=0, lastReport=0;

const char* motionName(Motion m) {
  switch (m) {
    case Motion::Forward: return "forward";
    case Motion::Backward: return "backward";
    case Motion::Left: return "left";
    case Motion::Right: return "right";
    default: return "stop";
  }
}

Motion decode(const char* word) {
  if (!strcmp(word,"forward")) return Motion::Forward;
  if (!strcmp(word,"backward")) return Motion::Backward;
  if (!strcmp(word,"left")) return Motion::Left;
  if (!strcmp(word,"right")) return Motion::Right;
  return Motion::Stop;
}

void sampleFloor() {
  uint8_t raw=0, floorBits=0;
  for (int i=0;i<4;i++) {
    if (digitalRead(IR_PIN[i])) raw |= 1U<<i;
    if (FLOOR_LEVEL[i]) floorBits |= 1U<<i;
  }
  car.sampleIR(raw,floorBits,millis());
}

void outputMotors(Motion m,int pct) {
  static Motion previous=Motion::Stop;
  static int previousSpeed=-1;
  if (m==previous && pct==previousSpeed) return;
  if (m!=previous || !pct) {
    ledcWrite(ENA,0);
    ledcWrite(ENB,0);
    digitalWrite(IN1,LOW); digitalWrite(IN2,LOW);
    digitalWrite(IN3,LOW); digitalWrite(IN4,LOW);
  }
  if (m!=Motion::Stop && pct>0) {
    const bool lf=m==Motion::Forward || m==Motion::Right;
    const bool rf=m==Motion::Forward || m==Motion::Left;
    const bool a=(A_IS_LEFT?lf:rf)!=REVERSE_A;
    const bool b=(A_IS_LEFT?rf:lf)!=REVERSE_B;
    digitalWrite(IN1,!a); digitalWrite(IN2,a);
    digitalWrite(IN3,!b); digitalWrite(IN4,b);
    const int duty=pct*255/100;
    ledcWrite(ENA,duty); ledcWrite(ENB,duty);
  }
  previous=m;
  previousSpeed=pct;
}

// Never hold this mutex during networking, echo waits or JSON operations.
void motorTask(void*) {
  for (;;) {
    xSemaphoreTake(gate,portMAX_DELAY);
    sampleFloor();
    outputMotors(car.motion,car.speed);
    xSemaphoreGive(gate);
    vTaskDelay(pdMS_TO_TICKS(5) ? pdMS_TO_TICKS(5) : 1);
  }
}

void pingFront() {
  digitalWrite(TRIG, LOW);
  delayMicroseconds(2);
  digitalWrite(TRIG, HIGH);
  delayMicroseconds(10);
  digitalWrite(TRIG, LOW);
  unsigned long duration=pulseIn(ECHO,HIGH,25000UL);
  xSemaphoreTake(gate,portMAX_DELAY);
  car.range(duration*0.01715f,millis());
  xSemaphoreGive(gate);
}

void eventWS(uint8_t id,WStype_t event,uint8_t* data,size_t len) {
  if (event==WStype_CONNECTED) { dirty=true; return; }
  if (event==WStype_DISCONNECTED) {
    xSemaphoreTake(gate,portMAX_DELAY);
    car.release(id,"disconnected");
    xSemaphoreGive(gate);
    dirty=true;
    return;
  }
  if (event!=WStype_TEXT || len>256) return;
  JsonDocument msg;
  if (deserializeJson(msg,data,len)) return;
  const char* kind=msg["type"] | "";
  xSemaphoreTake(gate,portMAX_DELAY);
  sampleFloor();
  if (!strcmp(kind,"estop") && msg["active"].is<bool>()) {
    car.latch(msg["active"].as<bool>());
  } else if (!strcmp(kind,"stop")) {
    car.release(id);
  } else if (!strcmp(kind,"drive")) {
    car.drive(id,decode(msg["direction"] | ""),msg["speed"] | 0,
              msg["start"].is<bool>() && msg["start"].as<bool>(),millis());
  }
  xSemaphoreGive(gate);
  dirty=true;
}

void report() {
  xSemaphoreTake(gate,portMAX_DELAY);
  Drive s=car;
  xSemaphoreGive(gate);
  const uint32_t now=millis();
  JsonDocument doc;
  doc["type"]="telemetry";
  doc["direction"]=motionName(s.motion);
  doc["speed"]=s.speed;
  if (s.valid(now)) doc["frontDistanceCm"]=s.front;
  else doc["frontDistanceCm"]=nullptr;
  doc["servoAngle"]=90;
  doc["emergencyStop"]=s.emergency;
  doc["interventionReason"]=s.reason;
  doc["watchdogTimeoutMs"]=Drive::TIMEOUT;
  doc["commandAgeMs"]=now-s.lastDrive;
  doc["edgeMask"]=s.edges;
  doc["lastEdgeMask"]=s.lastEdges;
  String warning;
  if (s.emergency) warning="Emergency stop";
  if (s.edges) {
    if (warning.length()) warning+=" / ";
    warning+="EDGE";
  } else if (s.lastEdges && !s.emergency) warning="Stopped at edge";
  for (int i=0;i<4;i++) {
    doc["irRaw"][NAMES[i]]=int((s.levels>>i)&1);
    doc["ir"][NAMES[i]]=bool(s.edges & (1U<<i));
    if ((s.edges?s.edges:s.lastEdges) & (1U<<i)) {
      warning+=" ";
      warning+=CORNERS[i];
    }
  }
  if (!warning.length()) {
    if (!s.valid(now)) warning="No echo / forward blocked";
    else if (s.front<=Drive::LIMIT) warning="Obstacle / forward blocked";
    else if (!strcmp(s.reason,"watchdog")) warning="Control timeout";
    else if (!strcmp(s.reason,"disconnected")) warning="Controller lost";
    else if (!strcmp(s.reason,"no_echo") || !strcmp(s.reason,"front_obstacle"))
      warning="Stopped / press again";
  }
  doc["warning"]=warning;
  String frame;
  serializeJson(doc,frame);
  ws.broadcastTXT(frame);
}

void setup() {
  Serial.begin(115200);
  for (auto pin : {ENA,ENB,IN1,IN2,IN3,IN4,TRIG}) {
    pinMode(pin,OUTPUT);
    digitalWrite(pin,LOW);
  }
  pinMode(ECHO,INPUT);
  for (auto pin : IR_PIN) pinMode(pin,INPUT);
  gate=xSemaphoreCreateMutex();
  // Dedicated servo PWM timer, separate from both motor outputs.
  if (!gate || !ledcAttachChannel(ENA,1000,8,0) ||
      !ledcAttachChannel(ENB,1000,8,1) || !ledcAttachChannel(PAN,50,14,2)) {
    Serial.println("PWM or mutex setup failed");
    for (;;) delay(1000);
  }
  outputMotors(Motion::Stop,0);
  ledcWrite(PAN,(CENTER_US*16384UL+10000)/20000);
  sampleFloor();
  if (xTaskCreate(motorTask,"motors",4096,nullptr,3,nullptr)!=pdPASS) {
    Serial.println("Motor task failed");
    for (;;) delay(1000);
  }
  WiFi.mode(WIFI_AP);
  if (!WiFi.softAP("Wall-E",WALLE_PASSWORD)) {
    Serial.println("Wi-Fi failed");
    for (;;) delay(1000);
  }
  Serial.println(WiFi.softAPIP());
  ws.begin();
  ws.onEvent(eventWS);
  web.on("/",[](){
    web.sendHeader("Cache-Control","no-store");
    web.send_P(200,"text/html; charset=utf-8",REMOTE_PAGE);
  });
  web.begin();
  nextPing=millis()+450;
}

void loop() {
  if (int32_t(millis()-nextPing)>=0) {
    nextPing=millis()+85;
    pingFront();
  }
  web.handleClient();
  ws.loop();
  if (dirty || millis()-lastReport>=100) {
    dirty=false;
    lastReport=millis();
    report();
  }
  delay(1);
}
 