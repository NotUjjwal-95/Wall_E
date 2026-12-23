#pragma once
const char REMOTE_PAGE[] PROGMEM = R"wall(<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Wall-E · Remote</title>
<style>
*{box-sizing:border-box}body{margin:0;background:#090d12;color:#eef4fa;font:15px system-ui,sans-serif;user-select:none;-webkit-user-select:none}
main{width:min(100%,450px);margin:auto;padding:14px 16px 18px}
header,.line{display:flex;align-items:center;justify-content:space-between;gap:6px}header{margin:0 0 12px}
h1{font-size:22px;margin:0;letter-spacing:1px}small,#link{color:#a1b1c4;font-size:12px}#link.live{color:#53e6c3}
section{background:#121a24;border:1px solid #233042;padding:14px;border-radius:18px}
#range{font:700 24px monospace}.ir{display:grid;grid-template-columns:repeat(4,1fr);gap:6px;margin:12px 0}
.ir div{padding:8px 0;color:#adc1d6;background:#1e2b3c;border-radius:8px;text-align:center;font:14px monospace}
.ir b{color:white;font-size:17px}.ir .alert{background:#792836;color:#fff}
#msg{padding:9px;text-align:center;background:#123732;color:#72f3cc;font-weight:600;border-radius:9px;font-size:14px}
#msg.warn{background:#501a21;color:#ffd2ca}
.pad{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;width:min(100%,39svh,325px);margin:12px auto}
button{background:#172332;border:1px solid #32465c;border-radius:18px;font:650 14px system-ui;color:white;touch-action:none;-webkit-tap-highlight-color:transparent}
.pad button{aspect-ratio:1;font-size:25px}.pad span{display:block;font:600 12px system-ui;margin-top:3px}
.pad button:disabled{opacity:.33}.pad button:active,.pad .down{background:#ffb238;color:#17120b}
[data-d=forward],[data-d=backward]{grid-column:2}[data-d=left]{grid-column:1}#stop{font-size:14px;border-radius:50%;color:#81ebd3}
input{width:100%;accent-color:#ffb238;height:26px;margin:6px 0 0}#pct{color:#ffb238;font-size:18px}
#halt{background:#bb2232;width:100%;height:54px;border-color:#ff5964;margin-top:10px;font-size:16px}
#halt.reset{background:#483210;color:#ffe69f;border-color:#eab345}footer{font-size:12px;text-align:center;color:#acbcd0;margin-top:10px}
</style></head><body><main>
<header><h1>WALL-E</h1><span id="link">Connecting…</span></header>
<section><div class="line"><small>FRONT</small><b id="range">—</b><b id="motion">—</b></div>
<div class="ir"><div>FL <b>–</b></div><div>FR <b>–</b></div><div>RL <b>–</b></div><div>RR <b>–</b></div></div>
<div id="msg" role="alert" class="warn">Waiting for Wall-E</div></section>
<div class="pad">
<button disabled data-d="forward">▲<span>Forward</span></button>
<button disabled data-d="left">◀<span>Left</span></button>
<button id="stop">STOP</button>
<button disabled data-d="right">▶<span>Right</span></button>
<button disabled data-d="backward">▼<span>Back</span></button>
</div>
<section><label for="speed" class="line">Motor power <b id="pct">35%</b></label>
<input id="speed" type="range" min="0" max="100" step="5" value="35"></section>
<button id="halt">EMERGENCY STOP</button>
<footer>Hold to drive · Release to stop</footer>
</main><script>
const el=id=>document.getElementById(id), buttons=[...document.querySelectorAll('[data-d]')];
const keys=['frontLeft','frontRight','rearLeft','rearRight'], cells=[...document.querySelectorAll('.ir div')];
let ws, last=0, active=null, pointer=null, interval, emergency=false, live=false;
function send(msg){if(ws?.readyState===1)ws.send(JSON.stringify(msg))}
function stop(always=false){
  clearInterval(interval);
  if(active||always)send({type:'stop'});
  active?.classList.remove('down');active=null;pointer=null;
}
function drive(start){
  if(!active||!live||active.disabled||Number(el('speed').value)===0){stop();return}
  send({type:'drive',direction:active.dataset.d,speed:Number(el('speed').value),start});
}
function show(m){
  live=!!m;
  el('link').textContent=live?'●  Connected':'Offline';
  el('link').classList.toggle('live',live);
  emergency=!!m?.emergencyStop;
  el('halt').classList.toggle('reset',emergency);
  el('halt').textContent=emergency?'Release emergency stop':'EMERGENCY STOP';
  const cm=m?.frontDistanceCm;
  el('range').textContent=Number.isFinite(cm)?cm.toFixed(1)+' cm':'—';
  el('motion').textContent=live?m.direction.toUpperCase()+' · '+m.speed+'%':'—';
  cells.forEach((c,i)=>{
    c.querySelector('b').textContent=m?.irRaw?.[keys[i]]??'–';
    c.classList.toggle('alert',!!m?.ir?.[keys[i]]);
  });
  el('msg').textContent=live?(m.warning||'Floor detected'):'Connection lost';
  el('msg').classList.toggle('warn',!live||!!m.warning);
  for(const b of buttons)b.disabled=!live||emergency||m.edgeMask!==0||
    (b.dataset.d==='forward'&&(!Number.isFinite(cm)||cm<=25));
  if(active&&(active.disabled||m.interventionReason==='watchdog'))stop();
}
function connect(){
  const socket=ws=new WebSocket('ws://'+location.hostname+':81/');
  socket.onmessage=e=>{
    if(ws!==socket)return;
    const m=JSON.parse(e.data);
    if(m.type==='telemetry'&&m.irRaw){last=Date.now();show(m)}
  };
  socket.onclose=()=>{if(ws===socket){show(null);setTimeout(connect,1000)}};
}
for(const b of buttons){
  b.oncontextmenu=e=>e.preventDefault();
  b.onpointerdown=e=>{
    e.preventDefault();
    if(active||!live||emergency||b.disabled||e.button!==0||!Number(el('speed').value))return;
    pointer=e.pointerId;b.setPointerCapture(pointer);active=b;b.classList.add('down');
    drive(true);interval=setInterval(()=>drive(false),150);
  };
  for(const name of ['pointerup','pointercancel','lostpointercapture'])b.addEventListener(name,e=>{if(e.pointerId===pointer)stop()});
}
el('stop').onclick=()=>stop(true);
el('speed').oninput=e=>{el('pct').textContent=e.target.value+'%';if(+e.target.value===0)stop()};
el('halt').onclick=()=>{
  stop(true);
  if(!emergency||confirm('Release emergency stop?'))send({type:'estop',active:!emergency});
};
window.onblur=window.onpagehide=()=>stop();
document.onvisibilitychange=()=>{if(document.hidden)stop()};
setInterval(()=>{if(live&&Date.now()-last>650){show(null);ws.close()}},100);
connect();
</script></body></html>)wall";
 