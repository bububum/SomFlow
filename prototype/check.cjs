const fs=require('node:fs'),assert=require('node:assert/strict');
const els={};
const document={querySelector:s=>els[s]??={style:{},innerHTML:''}};
const source=['app.js','notifications.js'].map(name=>fs.readFileSync(__dirname+'/'+name,'utf-8')).join('\n');
eval(source+ `
for(let i=0;i<4;i++){jump(i);assert.ok(!root.innerHTML.includes("undefined"))}
for(let i=0;i<acc.length;i++){detail(i);hide()}
jump(0);demo();toggleTile();resume();for(let k of '350')key(k);
assert.ok(!canSave());pick(0);chooseFrom(0);assert.ok(!canSave());categories();chooseCat(3);assert.ok(canSave());miniLogo();resume();save();
assert.equal(available(),4690000);assert.equal(expense(),1879000);revert();leave();
// Two independent alerts, with a 96-minute gap. No account or payment type is assumed.
const clean=()=>{for(const a of alerts)Object.assign(a,{account:null,other:null,category:null,type:null,record:null,skipped:false})};
const baseline=()=>{assert.deepEqual(bal,initial);assert.equal(log.length,seed.length)};
assert.equal(alerts[0].n,150000);
assert.equal(parseExample('X','10:00','Зачисление 23,5 сом').n,2350);
assert.equal(parseExample('X','10:00','Код подтверждения 1234'),null);
assert.equal(parseExample('X','10:00','Списание 0 сом'),null);
for (const first of [0,2]) {
 clean();baseline();
 inbox();reviewAlert(first);assert.equal(alerts[first].type,null);
 setKind(first,2);assert.equal(alertReady(alerts[first]),false);
 setField(first,0,first===0?0:2);
 setField(first,1,first===0?0:2); // same account rejected
 assert.equal(alertReady(alerts[first]),false);
 setField(first,1,first===0?2:0);
 hide();reviewAlert(first);assert.ok(alertReady(alerts[first]));
 baseline();postAlert(first);postAlert(first);
 const second=2-first;
 assert.ok(pending(alerts[second]));
 assert.equal(log.length,seed.length+1);assert.equal(bal[0],2300000);assert.equal(bal[2],1000000);
 assert.equal(available(),4725000);assert.equal(expense(),1844000);
 linkList(second);confirmLink(second,1);attachAlert(second,1);
 assert.ok(pending(alerts[second]));
 confirmLink(second,0);attachAlert(second,0);
 assert.equal(alerts[second].record,log[0]);assert.equal(log.length,seed.length+1);
 assert.equal(bal[0],2300000);assert.equal(bal[2],1000000);
 revert();baseline();assert.ok(alerts.every(pending));
}
clean();setKind(0,0);setField(0,0,2);assert.equal(alerts[0].account,null);
setField(0,0,1);setField(0,2,2);postAlert(0);
assert.equal(bal[1],390000);assert.equal(expense(),1994000);
setKind(2,1);setField(2,0,2);setField(2,2,9);postAlert(2);
assert.equal(log.length,seed.length+2);assert.equal(sum(income),6150000);
assert.equal(bal[2],1000000);assert.equal(expense(),1994000);revert();revert();baseline();
clean();skipAlert(1);assert.ok(!pending(alerts[1]));restoreAlert(1);assert.ok(pending(alerts[1]));
setKind(1,2);setField(1,0,0);setField(1,1,SAV);setKind(1,0);
assert.equal(alerts[1].other,null);assert.equal(alertReady(alerts[1]),false);
setField(1,2,3);postAlert(1);assert.equal(expense(),1879000);revert();baseline();
clean();demo();toggleTile();resume();key('7');miniLogo();quick();
assert.ok(modal.innerHTML.includes('Уведомления банков'));inbox();
setKind(2,2);setField(2,0,2);setField(2,1,6);postAlert(2);baseline();
assert.ok(pending(alerts[2]));setField(2,1,0);postAlert(2);assert.equal(draft.raw,'7');
revert();discard(true);baseline();clean();
entry(2,null,10);chooseFrom(0);for(let k of '2000')key(k);save();
assert.equal(expense(),1844000);assert.equal(bal[ZERO],-1000000);assert.equal(total(bal),7025000);revert();
entry(2,null,4);chooseFrom(0);for(let k of '1500')key(k);save();
assert.equal(expense(),1844000);assert.equal(bal[SAV],3650000);assert.equal(total(bal),7025000);revert();
entry(0,ZERO);chooseCat(2);for(let k of '500,22')key(k);save();assert.equal(expense(),1894022);assert.equal(bal[ZERO],-1250022);revert();
assert.deepEqual(bal,initial);clearTimeout(timer);
console.log('Tests passed');
`);
