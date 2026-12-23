#include "../WallEController/Drive.h"
#include <cassert>
#include <cstdio>
#include <cstring>
#include <initializer_list>
int main() {
  for(auto direction:{Motion::Forward,Motion::Backward,Motion::Left,Motion::Right}) {
    for(int i=0; i<4;i++) {
      Drive d;
      d.range(68,0);
      d.sampleIR(0,0,0);
      d.drive(1,direction,35,true,2);
      assert(d.speed==35);
      d.sampleIR(1<<i,0,3);
      assert(!d.speed && d.lastEdges==(1<<i));
      d.drive(1,direction,35,true,4);
      assert(!d.speed);
      d.sampleIR(0,0,5);
      d.drive(1,direction,35,false,6);
      assert(!d.speed);
      d.drive(1,direction,35,true,7);
      assert(d.speed==35);
      d.latch(true);
      d.drive(1,direction,35,true,8);
      assert(!d.speed);
      d.latch(false);
      d.drive(1,direction,35,false,9);
      assert(!d.speed);
    }
  } 
  Drive d;
  d.sampleIR(15,15,0);
  d.drive(1,Motion::Forward,50,true,10);
  assert(!d.speed);
  d.range(25,15);
  d.drive(1,Motion::Forward,50,true,16);
  assert(!d.speed);
  d.drive(1,Motion::Backward,30,true,16);
  assert(d.speed==30);
  d.release(2);
  assert(d.speed==30);
  d.check(515);assert(d.speed==30);
  d.check(516);assert(!d.speed && !strcmp(d.reason,"watchdog"));
  d.drive(1,Motion::Backward,35,false,517);assert(!d.speed);
  d.range(26,520);d.drive(1,Motion::Forward,65,true,521);
  assert(d.speed==65);d.range(25,530);assert(!d.speed);
  d.range(50,540);d.drive(1,Motion::Forward,65,true,541);
  d.range(0,550);assert(!d.speed);
  d.range(50,560);d.drive(1,Motion::Forward,65,true,561);
  d.check(860);assert(!d.speed);
  d.drive(1,Motion::Left,65,true,900);d.release(1,"disconnected");
  assert(!d.speed); d.drive(1,Motion::Left,65,false,920);assert(!d.speed);
  puts("PASS corner/direction matrix, re-press, polarity, front, E-stop, timeout, disconnect");
}
