const assert = require('node:assert/strict');
const fs=require('node:fs'),vm=require('node:vm');
const html=fs.readFileSync(__dirname+'/app/src/main/assets/index.html','utf8');
const script=html.match(/<script>([\s\S]+)<\/script>/)[1];
// Evaluate the same routing implementation and demo data independently of DOM.
const from=script.indexOf('const nodes=');
const to=script.indexOf('function persist()');
const context=vm.createContext({localStorage:{getItem:()=>null}});
vm.runInContext(script.slice(from,to),context);
const result=vm.runInContext(`({
 truck:findRoute('E',profile),
 car:findRoute('E',{...profile,mode:'car'}),
 noToll:findRoute('E',{...profile,avoidToll:true}),
 blocked:findRoute('C',{...profile,height:5.5,adr:true}),
 feasible:findRoute('M',{...profile,height:5.5,adr:true}),
 forEachEdge:edges.map(e=>({name:e.name,truck:allowed(e,profile)}))
})`,context);
assert.ok(result.truck);assert.ok(result.car);
assert.notEqual(result.truck.seq.join(''),result.car.seq.join(''));
assert.equal(result.car.seq.join(''),'ABCDE');
assert.equal(result.noToll.seq.join(''),'ABJKLE');
assert.equal(result.blocked,null);
assert.ok(result.feasible);
assert.equal(result.forEachEdge.find(e=>e.name==='Eski Köprü').truck,false);
assert.equal(result.forEachEdge.find(e=>e.name==='Merkez Caddesi').truck,false);
assert.equal(result.forEachEdge.find(e=>e.name==='Kısa Bağlantı').truck,false);
console.log(JSON.stringify({truck:result.truck.seq,car:result.car.seq,tollFree:result.noToll.seq,restrictionCheck:'PASS'},null,2));
