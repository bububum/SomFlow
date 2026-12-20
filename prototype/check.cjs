const fs=require('node:fs'),assert=require('node:assert/strict');
const els={};
const document={querySelector:s=>els[s]??={style:{},innerHTML:''}};
eval(fs.readFileSync(__dirname+'/app.js','utf-8')+ `
for(let i=0;i<4;i++){jump(i);assert.ok(!root.innerHTML.includes("undefined"))}
for(let i=0;i<acc.length;i++){detail(i);hide()}
jump(0);demo();toggleTile();resume();for(let k of '350')key(k);
assert.ok(!canSave());pick(0);chooseFrom(0);assert.ok(!canSave());categories();chooseCat(3);assert.ok(canSave());miniLogo();resume();save();
assert.equal(available(),4690000);assert.equal(expense(),1879000);revert();leave();
accept();assert.equal(bal[0],2300000);assert.equal(bal[2],1000000);assert.equal(available(),4725000);assert.equal(expense(),1844000);revert();
entry(2,null,10);chooseFrom(0);for(let k of '2000')key(k);save();
assert.equal(expense(),1844000);assert.equal(bal[ZERO],-1000000);assert.equal(total(bal),7025000);revert();
entry(2,null,4);chooseFrom(0);for(let k of '1500')key(k);save();
assert.equal(expense(),1844000);assert.equal(bal[SAV],3650000);assert.equal(total(bal),7025000);revert();
entry(0,ZERO);chooseCat(2);for(let k of '500,22')key(k);save();assert.equal(expense(),1894022);assert.equal(bal[ZERO],-1250022);revert();
assert.deepEqual(bal,initial);clearTimeout(timer);
console.log('Tests passed');
`);
