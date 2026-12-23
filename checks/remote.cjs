// Exercise the production page's event handlers using a fake transport and clock.
const fs=require('fs'),vm=require('vm'),assert=require('node:assert/strict');
const page=fs.readFileSync(__dirname+'/../WallEController/Remote.h','utf8');
const sent=[], intervals=new Map(), elements={};
let socket,now=1000; 
function element(){return {classList:{add(){},remove(){},toggle(){}},addEventListener(k,cb){this['on'+k]=cb},setPointerCapture(){},querySelector(){return this}}}
for(const [,id] of page.matchAll(/id="([^"]+)"/g)) elements[id]=element();
elements.speed.value='35';
const buttons=[...page.matchAll(/data-d="(\w+)"/g)].map(([,d])=>({...element(),dataset:{d}}));
const cells=buttons.map(element);
const ctx={window:{},location:{hostname:'192.168.4.1'},document:{getElementById:id=>elements[id],querySelectorAll:s=>s==='.ir div'?cells:buttons},
 WebSocket:class{constructor(){socket=this;this.readyState=1}send(s){sent.push(JSON.parse(s))}close(){this.readyState=3;this.onclose()}},
 setInterval(fn,ms){intervals.set(ms,fn);return ms},clearInterval(ms){intervals.delete(ms)},setTimeout(){},Date:{now:()=>now},confirm:()=>true};
vm.runInNewContext(page.split('<script>')[1].split('</script>')[0],ctx);
function frame(edge,cm=55){socket.onmessage({data:JSON.stringify({type:'telemetry',direction:'stop',speed:0,frontDistanceCm:cm,irRaw:{frontLeft:edge,frontRight:0,rearLeft:0,rearRight:0},edgeMask:edge,ir:{frontLeft:!!edge},warning:edge?'EDGE FL':''})})}
const press=()=>buttons[0].onpointerdown({button:0,pointerId:1,preventDefault(){}});
frame(0);press();intervals.get(150)();
assert.equal(sent[0].start,true);assert.equal(sent[1].start,false);
frame(1);assert.equal(elements.msg.textContent,'EDGE FL');assert.equal(cells[0].textContent,1);
assert(buttons.every(b=>b.disabled));assert.equal(sent.at(-1).type,'stop');
frame(0);assert(!intervals.has(150));
frame(0,null);assert(buttons[0].disabled&&!buttons[3].disabled);
frame(0,25);assert(buttons[0].disabled);
frame(0,26);press();buttons[0].onpointercancel({pointerId:1});assert.equal(sent.at(-1).type,'stop');
press();elements.halt.onclick();assert.equal(sent.at(-1).active,true);
frame(0);press();now+=800;intervals.get(100)();assert(buttons.every(b=>b.disabled));
assert.equal(sent.at(-1).type,'stop');
console.log('PASS embedded remote event handlers and mock WebSocket');
