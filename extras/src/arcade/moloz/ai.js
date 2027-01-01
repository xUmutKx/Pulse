/* Load Bearing: sites written as text. Any talking machine can write one from a wish: the prompt below tells it the rules, and what it answers is built here block by block.
   Nothing in such a text is run as a programme; it is only a list of boxes, houses and things, and every number in it is checked. */
'use strict';
const AIMAP={
 max:900,
 /** Takes the map out of an answer that may have words or a fence round it. */
 read(text){let s=String(text||'').replace(/[\u201c\u201d]/g,'"').replace(/\u00a0/g,' ');const a=s.indexOf('{'),b=s.lastIndexOf('}');if(a<0||b<a)throw Error(t('There is no map in this text.','Bu metinde harita yok.'));s=s.slice(a,b+1);let o=null;try{o=JSON.parse(s)}catch(e){try{o=JSON.parse(s.replace(/^\s*\/\/.*$/gm,'').replace(/,(\s*[}\]])/g,'$1'))}catch(q){throw Error(t('The text is cut off or not written properly. Ask for the whole map again.','Metin yarım kalmış ya da bozuk. Haritanın tamamını yeniden iste.'))}}if(!o||!Array.isArray(o.build))throw Error(t('The list "build" is missing.','"build" listesi eksik.'));if(!o.build.length)throw Error(t('The map is empty.','Harita boş.'));return o},
 /** A map the game can open. Lines it cannot use are left out and counted. */
 map(o){const num=(v,d,a,b)=>{v=Number(v);return Number.isFinite(v)?clamp(v,a,b):d},size=Array.isArray(o.size)?o.size:[],up=(v,d,a,b)=>Math.ceil(num(v,d,a,b)/32)*32,W=up(size[0],352,128,480),H=up(size[1],160,96,256),D=up(size[2],352,128,480),name=String(o.name||t('Nameless site','Adsız saha')).slice(0,40),sky=ENVS[o.sky]||o.sky==='change'?o.sky:'noon',mat=(m,d)=>typeof m==='string'&&MAT[m]!==undefined&&MAT[m]!==MAT.bedrock?m:d;
  const M={n:[name,name],env:sky,own:1,skipped:0,why:[],make(seed){const B=new Build(W,H,D,seed+7);let vol=0;const Y=v=>GL+Math.round(num(v,0,-10,H-GL)),X=v=>Math.round(num(v,0,-60,W+60)),Z=v=>Math.round(num(v,0,-60,D+60)),n=(v,d,a,b)=>Math.round(num(v,d,a,b)),box6=q=>{const a=[X(q[0]),Y(q[1]),Z(q[2]),X(q[3]),Y(q[4]),Z(q[5])];for(let i=0;i<3;i++)if(a[i]>a[i+3]){const k=a[i];a[i]=a[i+3];a[i+3]=k}vol+=(a[3]-a[0])*(a[4]-a[1])*(a[5]-a[2]);if(vol>9e7)throw Error('too much');return a};B.ground(mat(o.ground,'grass'));if(Array.isArray(o.hills))for(const h of o.hills.slice(0,8)){const[x,z,r,k,m]=h,R=n(r,40,8,160),K=n(k,20,2,H-30);for(let a=-R;a<=R;a++)for(let c=-R;c<=R;c++){const q=1-(a*a+c*c)/(R*R);if(q>0){const y=GL+Math.round(K*q*q*(3-2*q)),u=X(x)+a,w=Z(z)+c;if(u<0||w<0||u>=W||w>=D)continue;B.box(u,GL-1,w,u+1,y-1,w+1,'dirt').set(u,Math.max(GL-1,y-1),w,mat(m,mat(o.ground,'grass')))}}}
    let c=0;for(const q of o.build){if(c++>AIMAP.max)break;if(!Array.isArray(q)){M.skipped++;continue}const[k,...v]=q;try{AIMAP.part(B,k,v,{X,Y,Z,n,num,mat,box6,W,H,D})}catch(e){M.skipped++;if(M.why.length<6)M.why.push(String(k).slice(0,20)+': '+String(e.message||e).slice(0,60))}}
    const s=Array.isArray(o.start)?o.start:[W/2,D-20,0],sx=clamp(X(s[0]),6,W-6),sz=clamp(Z(s[1]),6,D-6);let y=GL;while(y<H-20&&[0,4,8,12].some(b=>B.get(sx,y+b,sz)))y++;B.spots.start=[sx,y,sz,num(s[2],0,-360,360)/57.2958];for(const q of B.cars)if(Math.hypot(q[1]-sx,q[3]-sz)<30)q[1]+=sx>W/2?-44:44;return B}};
  if(o.water!==undefined&&o.water!==null&&o.water!==false)M.water=GL+num(o.water,-3,-11,40);
  const j=o.job;if(j&&typeof j==='object'&&['steal','break','raze','race','hunt'].includes(j.kind)){const ids=[];for(const q of o.build)if(Array.isArray(q)&&(q[0]==='loot'&&j.kind==='steal'||q[0]==='mark'&&j.kind==='break'))ids.push(String(q[1]));const ok=j.kind==='raze'?o.build.some(q=>Array.isArray(q)&&q[0]==='zone'):j.kind==='race'?o.build.filter(q=>Array.isArray(q)&&q[0]==='gate').length>1:j.kind==='hunt'||ids.length>0;if(ok){const tx=String(j.text||'').slice(0,240);M.job={id:'own',kind:j.kind,ids,zone:'zone',gates:'gates',goal:num(j.goal,.5,.2,.9),count:n1(j.count,8,1,30),n:[name,name],d:[tx,tx]};if(j.kind!=='steal')M.job.van=0;if(j.kind==='race'){M.job.time=num(j.time,60,15,300);M.job.add=3}else if(j.time)M.job.time=num(j.time,120,20,900)}}return M;function n1(v,d,a,b){return Math.round(num(v,d,a,b))}},
 part(B,k,v,{X,Y,Z,n,num,mat,box6,W,H,D}){const o=v[v.length-1]&&typeof v[v.length-1]==='object'&&!Array.isArray(v[v.length-1])?v.pop():{};switch(k){
  case'box':{const a=box6(v);B.box(...a,v[6]===0||v[6]==='air'?0:mat(v[6],'concrete'));break}
  case'hollow':{const a=box6(v);B.hollow(...a,mat(v[6],'concrete'),n(v[7],2,1,8));break}
  case'cyl':{const ax=['x','y','z'].includes(v[6])?v[6]:'y';B.cyl(X(v[0]),Y(v[1]),Z(v[2]),num(v[3],6,1,90),n(v[4],20,1,480),mat(v[5],'concrete'),n(o.thick,0,0,20),ax);break}
  case'ball':B.ball(X(v[0]),Y(v[1]),Z(v[2]),num(v[3],6,1,60),mat(v[4],'stone'),1,num(o.hole,0,0,58));break;
  case'line':B.line([X(v[0]),Y(v[1]),Z(v[2])],[X(v[3]),Y(v[4]),Z(v[5])],mat(v[6],'steel'),n(v[7],1,1,6));break;
  case'house':{const w=n(v[2],70,20,300),d=n(v[3],60,20,300),f=n(o.floors,1,1,Math.max(1,Math.floor((H-GL-30)/20))),sd={n:0,s:1,w:2,e:3},ds=(Array.isArray(o.doors)?o.doors:['s']).slice(0,8).map(e=>Array.isArray(e)?[sd[e[0]]??1,num(e[1],.5,.1,.9),n(e[2],8,6,60),n(e[3],17,12,40)]:[sd[e]??1,.5]);const fh=n(o.height,24,18,60);B.house(clamp(X(v[0]),1,W-w-1),clamp(Z(v[1]),1,D-d-1),w,d,{y:GL+n(o.y,0,0,H-60),floors:Math.min(f,Math.max(1,Math.floor((H-GL-12-n(o.y,0,0,H-60))/fh))),fh,wall:mat(o.wall,'brick'),inner:mat(o.inside,'plaster'),floor:mat(o.floor,'wood'),use:MORE[o.use]||o.use==='none'?o.use:'home',roof:['gable','flat','none'].includes(o.roof)?o.roof:'gable',roofm:mat(o.roofing,'roofred'),glass:mat(o.glass,'glass'),frame:mat(o.frame,'woodwhite'),winw:n(o.window,10,4,40),win:o.windows===0||o.windows===false?0:1,rooms:o.rooms===0||o.rooms===false?0:1,room:n(o.room,34,20,90),cols:f>4?28:0,doors:ds,leaf:ds.some(e=>e[2]>12)?0:undefined});break}
  case'road':B.road(...(a=>[a[0],a[2],a[3],a[5]])(box6([v[0],0,v[1],v[2],1,v[3]])),{m:mat(o.stuff,'asphalt'),side:n(o.pavement,10,0,20)});break;
  case'path':{const a=box6([v[0],0,v[1],v[2],1,v[3]]);B.path(a[0],a[2],a[3],a[5],mat(v[4],'gravel'));break}
  case'pond':{const a=box6([v[0],0,v[1],v[2],1,v[3]]);B.box(a[0],3,a[2],a[3],GL,a[5],0).box(a[0],2,a[2],a[3],4,a[5],'sand').box(a[0]-1,GL-1,a[2]-1,a[3]+1,GL,a[2],'stone').box(a[0]-1,GL-1,a[5],a[3]+1,GL,a[5]+1,'stone').box(a[0],4,a[2],a[3],GL-1,a[5],'glassblue');break}
  case'tree':B.tree(X(v[0]),Z(v[1]),{kind:['round','pine','palm','bare'].includes(v[2])?v[2]:'round',h:n(v[3],28,10,60),y:o.y!==undefined?Y(o.y):undefined,leaf:mat(o.leaf,undefined)});break;
  case'bush':B.bush(X(v[0]),Z(v[1]),n(v[2],4,2,14));break;
  case'hedge':{const a=box6([v[0],0,v[1],v[2],1,v[3]]);B.hedge(a[0],a[2],a[3],a[5],n(v[4],9,3,30));break}
  case'fence':{const a=box6([v[0],0,v[1],v[2],1,v[3]]);B.fence(a[0],a[2],Math.min(W-1,a[3]),Math.min(D-1,a[5]),{kind:['mesh','wall','wood'].includes(v[4])?v[4]:'wood',h:n(v[5],10,4,60),m:mat(o.stuff,undefined)});break}
  case'post':B.post(X(v[0]),Z(v[1]),{dir:n(v[2],0,0,3),h:n(o.height,34,10,80),c:mat(o.light,undefined),always:1});break;
  case'lamp':B.lamp(X(v[0]),Y(v[1]),Z(v[2]),/lamp|neon/.test(v[3])?mat(v[3],'lampwarm'):'lampwarm',n(o.reach,12,3,24),{wide:true});break;
  case'sign':B.sign(String(v[0]).toUpperCase().replace(/[^A-Z0-9 .!+&-]/g,'').slice(0,18),X(v[1]),Y(v[2]),Z(v[3]),{s:0,e:1,n:2,w:3}[v[4]]??0,/lamp|neon/.test(v[5])?mat(v[5],'neonpink'):'neonpink',n(v[6],1,1,4));break;
  case'stairs':B.stairs(X(v[0]),Y(v[1]),Z(v[2]),{e:0,s:1,w:2,n:3}[v[3]]??0,n(v[4],20,2,120),n(v[5],8,3,40),mat(v[6],'concrete'),{rail:o.rail?2:0});break;
  case'roof':{const a=box6([v[0],v[1],v[2],v[3],v[1]+1,v[4]]);B.gable(a[0],a[1],a[2],a[3],a[5],mat(v[5],'roofred'),{slope:num(o.slope,.75,.3,2)});break}
  case'window':B.win(...box6(v),mat(v[6],'glass'));break;
  case'put':case'thing':{const f=String(v[0]);if(!FUR[f])throw Error(f);const s=[mat(o.stuff,undefined),mat(o.stuff2,undefined)];if(k==='put')B.put(f,X(v[1]),Y(v[2]),Z(v[3]),{s:0,e:1,n:2,w:3}[v[4]]??0,...s);else if(B.things.length<160)B.thing(f,X(v[1]),Y(v[2])+.1,Z(v[3]),{stuff:s.filter(Boolean)});break}
  case'room':{const a=box6([v[0],v[1],v[2],v[3],v[1]+1,v[4]]);B.furnish({a:a[0],c:a[2],A:a[3],C:a[5],y:a[1],f:0},MORE[v[5]]?v[5]:'home',null,{});break}
  case'container':B.container(X(v[0]),Y(v[1]),Z(v[2]),v[3]==='ns'?1:0,mat(v[4],'sheetred'),{open:!!o.open});break;
  case'tank':B.tank(X(v[0]),Z(v[1]),n(v[2],14,5,60),n(v[3],30,6,150),mat(v[4],'sheetwhite'));break;
  case'tower':B.tower(X(v[0]),Z(v[1]),n(v[2],12,8,50),n(v[3],70,20,H-40),mat(v[4],'stone'),{cone:o.cone?mat(o.cone,'roofred'):0});break;
  case'pylon':B.pylon(X(v[0]),Z(v[1]),n(v[2],90,30,H-30));break;
  case'rails':{const a=box6([v[0],0,v[1],v[2],1,v[1]+22]);B.rails(a[0],a[2],a[3]);break}
  case'wagon':B.wagon(X(v[0]),Z(v[1]),n(v[2],96,50,200),mat(v[3],'paintblue'),{front:!!o.front});break;
  case'car':{const c=String(v[0]);if(!CARS[c])throw Error(c);if(B.cars.length<14)B.cars.push([c,X(v[1]),Y(o.y||0)+1,Z(v[2]),num(v[3],0,-360,360)/57.2958,mat(v[4],undefined),c==='van'&&!B.cars.some(q=>q[6]&&q[6].van)?{van:true}:undefined]);break}
  case'guard':{const c=String(v[0]);if(!BOTM[c])throw Error(c);if(B.bots.length<12)B.bots.push([c,X(v[1]),Y(v[2]||(c==='drone'?40:1)),Z(v[3]),0,o.path&&Array.isArray(o.path)?{path:o.path.slice(0,12).map(p=>[X(p[0]),Z(p[1])])}:{}]);break}
  case'cash':B.cash([X(v[0]),Y(v[1]),Z(v[2])]);break;
  case'loot':B.loot(FUR[v[4]]?v[4]:'caseT',String(v[0]).slice(0,20),X(v[1]),Y(v[2]),Z(v[3]),{wired:!!o.wired});break;
  case'mark':B.mark(FUR[v[4]]?v[4]:'drum',String(v[0]).slice(0,20),X(v[1]),Y(v[2]),Z(v[3]));break;
  case'zone':B.spots.zone=box6(v);break;
  case'gate':(B.spots.gates=B.spots.gates||[]).push([X(v[0]),GL,Z(v[1]),24]);break;
  default:throw Error('?')}},
 /** What is given to the machine, with the player's own wish in it. */
 prompt(wish){const mats=ML.slice(1).map(m=>m.n).filter(n=>n&&!['bedrock','dye','dyehard','painted','skin','target','frost','steelgrey'].includes(n)).join(' '),f=Object.keys(FUR).filter(n=>!['core','ledger','caseT','drum'].includes(n)).map(n=>n+FUR[n][0].join('x').replace(/^/,'(')+')').join(' ');return`You design maps for a voxel demolition game in which every block can be broken. Write ONE map for this wish:

"""${(wish||'A small harbour town at sunset with a lighthouse, a fish market and houses one can walk into').trim()}"""

Answer with ONE JSON object only. No explanation, no comments in it, no "..." and nothing left out. Write at least 60 and at most 400 lines in "build"; the richer and more varied, the better.

UNITS. 1 block = 12.5 cm. A person is 14 blocks tall, a storey 24, a door 8 wide and 17 high, a car 36 long and 16 wide, a road 28 wide. x goes east, z goes south, y goes up. y = 0 is the top of the ground; negative y digs (down to -10).

THE OBJECT
{"name":"...","size":[x,height,z],"sky":"noon","ground":"grass","water":null,"hills":[[x,z,radius,height]],"start":[x,z,degrees],"job":{...},"build":[ ... ]}
size: up to [480,256,480], multiples of 32. 384x160x384 is a good start.
sky: ${Object.keys(ENVS).join(' ')} change
water: null, or the height of the water, for example -2 (dig the basin with "box" and "air" first). start: where the player stands, 0 degrees looks north, 90 east.
job (may be left out): {"kind":"steal","text":"..."} needs "loot" lines and a "van" car | {"kind":"break","text":"..."} needs "mark" lines | {"kind":"raze","goal":0.5,"text":"..."} needs one "zone" round the building | {"kind":"race","time":60,"text":"..."} needs "gate" lines | {"kind":"hunt","count":8,"text":"..."}

LINES OF "build", carried out from top to bottom; later ones overwrite earlier ones
["house",x,z,width,depth,{"floors":2,"wall":"brick","inside":"plaster","floor":"wood","use":"home","roof":"gable","roofing":"roofred","doors":["s",["w",0.3,20,20]],"window":10,"glass":"glass","frame":"woodwhite","room":34,"y":0}]   a finished house with rooms, stairs, furniture, lamps and pictures. roof: gable flat none. use: ${Object.keys(MORE).join(' ')}. doors: side n s w e, or [side, place 0..1, width, height]
["box",x,y,z,X,Y,Z,"stuff"]  filled box from one corner to the other; stuff "air" cuts a hole     ["hollow",x,y,z,X,Y,Z,"stuff",thickness]
["cyl",x,y,z,radius,length,"stuff","y",{"thick":0}]  axis x, y or z; thick 0 is solid     ["ball",x,y,z,radius,"stuff"]     ["line",x,y,z,X,Y,Z,"stuff",thickness]
["roof",x,y,z,X,Z,"stuff"]  a pitched roof     ["window",x,y,z,X,Y,Z,"glass"]     ["stairs",x,y,z,"e",steps,width,"stuff"]  each step is 1 up and 1 on
["road",x,z,X,Z]  with pavement     ["path",x,z,X,Z,"stuff"]     ["pond",x,z,X,Z]     ["rails",x,z,X]
["tree",x,z,"round",height]  round pine palm bare     ["bush",x,z,radius]     ["hedge",x,z,X,Z,height]     ["fence",x,z,X,Z,"wood",height]  wood mesh wall
["post",x,z,direction]  street lamp, 0 e 1 s 2 w 3 n     ["lamp",x,y,z,"lampwarm"]     ["sign","TEXT",x,y,z,"s","neonpink",size]
["tower",x,z,radius,height,"stone",{"cone":"roofred"}]     ["tank",x,z,radius,height,"sheetwhite"]     ["container",x,y,z,"ew","sheetred"]  48x20x20     ["pylon",x,z,height]     ["wagon",x,z,length,"paintblue"]  stands on rails at the same x z
["room",x,y,z,X,Z,"use"]  fills an empty space with furniture     ["put","sofa",x,y,z,"s"]  one piece, fixed, its front looks that way     ["thing","fuel",x,y,z]  one piece that can be carried; fuel, gas and boom explode
["car","van",x,z,degrees,"paintred"]  ${Object.keys(CARS).join(' ')}     ["guard","drone",x,y,z,{"path":[[x,z],[x,z]]}]  drone rover sentry hunter
["cash",x,y,z]     ["loot","id",x,y,z,"caseT",{"wired":true}]     ["mark","id",x,y,z,"drum"]     ["zone",x,y,z,X,Y,Z]     ["gate",x,z]

STUFF: ${mats}

FURNITURE (width x height x depth): ${f}

RULES. Everything must stand on something: what touches nothing falls at once. Keep all inside the size. Houses may not overlap. Leave roads and doors free. Think of a real place first (streets, yards, what lies about), then write: 5 to 14 houses or big things, different walls, heights and uses; then the small things: benches, bins, lamps, hedges, fences, crates, cars, signs. Put loot and cash on a floor that exists (storey n of a house is at y = 24*n).`}
};
/* ---- the shelf of own sites ---- */
const OWN={list:()=>SAVE.own||(SAVE.own=[]),add(text){const o=AIMAP.read(text),m=AIMAP.map(o);/* built once, so that a bad one is found now */m.make(1);const all=o.build.length;if(m.skipped>all*.6)throw Error(t('Most lines of this map could not be read.','Haritanın çoğu satırı okunamadı.')+' '+m.why.join(' · '));const s=JSON.stringify(o);if(s.length>400000)throw Error(t('This map is too long.','Bu harita fazla uzun.'));const L=this.list();L.unshift(s);if(L.length>24)L.pop();keep();this.load();return m},load(){for(const k in MAPS)if(MAPS[k].own)delete MAPS[k];this.list().forEach((s,i)=>{try{MAPS['own'+i]=AIMAP.map(JSON.parse(s))}catch(e){}})},drop(i){this.list().splice(i,1);keep();this.load()}};
if(typeof module!=='undefined')module.exports=0;
