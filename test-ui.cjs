const assert=require('node:assert/strict'),fs=require('node:fs'),vm=require('node:vm');
const script=fs.readFileSync(__dirname+'/app/src/main/assets/index.html','utf8').match(/<script>([\s\S]+)<\/script>/)[1];
const html=fs.readFileSync(__dirname+'/app/src/main/assets/index.html','utf8');
const ids={};const make=(id)=>({id, hidden:false,disabled:false,value:'',checked:false,textContent:'',style:{},classList:{toggle(){}},setAttribute(){},append(el){if(!this.value)this.value=el.value},checkValidity(){return true},parentElement:{textContent:'Test'},getBoundingClientRect(){return{width:430,height:350}}});
for(const [,id] of html.matchAll(/id="([^"]+)"/g))ids[id]=make(id);
ids.map.getContext=()=>new Proxy({measureText:t=>({width:t.length*7})},{get:(target,key)=>target[key]||(()=>{}),set:(t,k,v)=>(t[k]=v,true)});
const modes=['truck','car'].map(mode=>({...make(mode),dataset:{mode}}));
const pages=['home','vehicle','gps','offline'].map(page=>({...make(page),dataset:{page}}));
const fakeStorage={};let scheduled=null;
const context=vm.createContext({document:{getElementById:id=>ids[id],querySelectorAll:s=>s.includes('data-mode')?modes:s.includes('data-page')?pages:[],querySelector:()=>({scrollTop:0}),createElement:()=>make('option')},
 window:{addEventListener(){}},localStorage:{getItem:k=>fakeStorage[k],setItem:(k,v)=>fakeStorage[k]=v},devicePixelRatio:1,
 setInterval:f=>(scheduled=f,1),clearInterval:()=>{scheduled=null},setTimeout:f=>f(),console});
vm.runInContext(script,context);
assert.notEqual(ids.distance.textContent,'—');
modes[1].onclick();assert.equal(ids.routeType.textContent,'Otomobil');
modes[0].onclick();ids.avoidToll.checked=true;ids.saveProfile.onclick();
assert.equal(vm.runInContext('route.seq.join("")',context),'ABJKLE');
ids.simulate.onclick();assert.equal(ids.simState.hidden,false);
scheduled();assert.ok(parseFloat(ids.progressBar.style.width)>0);
ids.simulate.onclick();assert.equal(ids.simState.hidden,true);
ids.theme.onclick();assert.equal(vm.runInContext('darkMap',context),true);
assert.equal(ids.startGps.disabled,true);
ids.destination.value='C';ids.height.value='5.5';ids.adr.checked=true;ids.saveProfile.onclick();assert.equal(ids.simulate.disabled,true);
assert.equal(JSON.parse(fakeStorage['rotavia-profile']).height,5.5);
console.log('PASS: simulated UI event flow, route state, simulation, map theme and profile persistence (mock DOM; not browser rendering).');
