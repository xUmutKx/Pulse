'use strict';
/* Bakes the campaign: node --max-old-space-size=4000 _test/bake.js <chapter|all> [a|b|h]
   For each place many seeds are built; the rooms the solver can finish (and whose note it can take and still get out) compete for it. Writes _test/baked/<c>.json with the rooms and the solver's keys. */
const fs=require('fs'),path=require('path'),G=require('../gen.js'),P=require('../phys.js'),{solve}=require('./solve.js'),{CHAP,specOf}=require('../data.js');const {I,V,key:K}=P;
const out=path.join(__dirname,'baked');fs.mkdirSync(out,{recursive:true});
const rle=f=>{let o=[],p=-1,n=0;for(const k of f){if(k===p)n++;else{if(n)o.push(p,n);p=k;n=1}}if(n)o.push(p,n);return o};
const CORE={hop:1,leap:1,dash1:1,wall:1,kick:1,drop:1,fastdrop:1,kickdash:1,long:1,runup:1};
function mirror(room){const w=room.w,c=new Uint8Array(room.cells.length);for(let y=0;y<room.h;y++)for(let x=0;x<w;x++){let k=room.cells[y*w+x];k=k===6?7:k===7?6:k;c[y*w+w-1-x]=k}const W=w*8;
  return P.link({...room,cells:c,e:room.e.map(o=>{const z={...o};for(const k of['i','s','cx','cy'])delete z[k];z.x=W-o.x-o.w;if('dx'in z)z.dx=-z.dx;if(z.k==='s')z.d=-z.d;return z}),x:room.x.map(q=>q.s==='U'?{s:'U',a:w-q.b,b:w-q.a}:{...q,s:q.s==='R'?'L':'R'}),sx:W-room.sx-8,sf:-room.sf,wind:room.wind?{...room.wind,v:-room.wind.v,v2:-(room.wind.v2||0)}:null,chase:room.chase?{...room.chase,d:room.chase.d==='R'?'L':room.chase.d}:null})}
const flip=f=>f.map(k=>(k&~3)|((k&1)<<1)|((k&2)>>1));
function check(b,spec,strict){const r=b.room,q=solve(r,{max:strict?120000:60000});if(!q)return null;const ratio=q.keys.length/b.fr.length;if(ratio<(strict||.42))return null;
  // the road that the solver found has to use what the room is about
  let ev=0;{const s=P.fresh(r);for(const k of q.keys){P.step(r,s,k);ev|=s[I.EV]}if(!s[I.WON])return null}
  const need={crumbs:V.crumb,drum:V.spring,sidedrum:V.spring,bells:V.bell,curl:V.refill,rings:V.ring,dream:V.dream,cloud:V.cloud,basket:V.basket};const about=b.seq.filter(m=>!CORE[m]),kinds=[...new Set(about)].filter(m=>need[m]);if(kinds.length&&!kinds.some(m=>ev&need[m]))return null;
  let note=null;if(r.notes.length){const n1=solve(r,{goal:'note',max:60000});if(!n1)return null;const n2=solve(r,{from:n1.end,max:80000});if(!n2)return null;note=n1.keys.concat(n2.keys);const s=P.fresh(r);for(const k of note)P.step(r,s,k);if(!s[I.WON]||!s[I.NOTE]||s[I.DEAD])return null}
  return{q,ratio,note,ev}}
const clean=r=>({w:r.w,h:r.h,g:G.pack(r),e:r.e.map(o=>{const z={...o};for(const k of['i','s','cx','cy'])delete z[k];if(z.k!=='b')delete z.N;return z}),x:r.x,sx:r.sx,sy:r.sy,sf:r.sf,wind:r.wind||undefined,chase:r.chase||undefined,dash:r.dash>1?r.dash:undefined,en:r.en,seq:r.seq.join(' ')});
let seed0=1;
function best(spec,mir,want,limit,tag){let list=[],t=Date.now(),tries=0;while(list.length<want&&Date.now()-t<limit||!list.length){tries++;if(tries>6000)throw Error('no room for '+tag+' '+JSON.stringify(spec));const b=G.build(seed0++,spec);if(!b)continue;if(spec.must&&!spec.must.some(m=>b.seq.includes(m)))continue;const c=check(b,spec);if(!c)continue;
    const kinds=new Set(b.seq).size,rep=b.seq.length-kinds,sc=kinds*1.1-rep*.8+Math.min(.75,c.ratio)*5+Math.min(b.fr.length,900)/200-Math.max(0,b.room.w*b.room.h-2600)/900+(b.room.x[0].s==='U'?-Math.max(0,b.room.h-46)*.05:0);list.push({b,c,sc})}
  list.sort((a,b)=>b.sc-a.sc);const{b,c}=list[0];let room=b.room,keys=c.q.keys,fr=b.fr,note=c.note;
  if(mir){const m=mirror(room);const ok=f=>{const s=P.fresh(m);for(const k of f){P.step(m,s,k);if(s[I.WON])return s}return null};const k2=flip(keys);let good=ok(k2);if(!good){const q=solve(m,{max:150000});if(!q)return best(spec,mir,want,limit,tag);keys=q.keys}else keys=k2;if(note){const n=flip(note),z=ok(n);if(!z||!z[I.NOTE]){const a=solve(m,{goal:'note'}),e=a&&solve(m,{from:a.end});if(!e)return best(spec,mir,want,limit,tag);note=a.keys.concat(e.keys)}else note=n}room=m;fr=flip(fr)}
  return{room,keys,note,fr,seq:b.seq,tries}}
/** A hiding place: a low passage behind false rock, at a ledge of the room. */
function burrow(room,keys,note,rnd){const{w,h,cells:c}=room,at=(x,y)=>x<0||y<0||x>=w||y>=h?1:c[y*w+x],occ=(x0,y0,x1,y1)=>room.e.some(o=>{const a=o.dx&&'MBx'.includes(o.k)?Math.min(0,o.dx):0,b=o.dx&&'MBx'.includes(o.k)?Math.max(0,o.dx):0,p=o.dy&&'MBx'.includes(o.k)?Math.min(0,o.dy):0,q=o.dy&&'MBx'.includes(o.k)?Math.max(0,o.dy):0;return o.x+a<x1*8&&o.x+o.w+b>x0*8&&o.y+p<y1*8&&o.y+o.h+q>y0*8});const L=[];
  // where the solver stood on the ground
  const s=P.fresh(room);const stood=new Set();for(const k of keys){P.step(room,s,k);if(s[I.GR])stood.add(Math.floor((s[0]+4)/8)+','+Math.round((s[1]+11)/8))}
  for(let y=4;y<h-1;y++)for(let x=2;x<w-2;x++)for(const d of[-1,1]){if(x+d*7<1||x+d*7>w-2||at(x,y)!==0||at(x,y-1)!==0||at(x,y+1)!==1)continue;let near=0;for(let i=0;i<=5;i++){if(at(x-d*i,y+1)!==1||at(x-d*i,y)!==0)break;if(stood.has((x-d*i)+','+(y+1))){near=1;break}}if(!near)continue;
      if(occ(x-1,y-1,x+2,y+1)||occ(Math.min(x,x+d*8),y-2,Math.max(x,x+d*8)+1,y+2))continue;let sc=0;for(let i=1;i<=7;i++)for(let j=-2;j<=1;j++)if(at(x+d*i,y+j)!==1)sc++;if(room.x.some(q=>q.s==='U'?y<7&&x+8>q.a&&x-8<q.b:false))continue;if(Math.abs(x*8-room.sx)<96)continue;L.push([x,y,d,sc*.5+rnd()*8])}
  L.sort((p,q)=>p[3]-q[3]);const was=c.slice(),ne=room.e.length;
  for(const[x,y,d]of L.slice(0,40)){for(let i=1;i<=7;i++)for(let j=-2;j<=1;j++){const k=(y+j)*w+x+d*i;if(c[k]!==2)c[k]=1}for(let i=1;i<=6;i++)for(let j=-1;j<=0;j++)c[(y+j)*w+x+d*i]=i<=3?8:0;for(const i of[0,-1])for(const j of[0,-1])if(c[(y+j)*w+x+d*i]>3)c[(y+j)*w+x+d*i]=0;
    room.e.push({k:'h',x:(d>0?x+5:x-6)*8,y:(y-1)*8,w:16,h:16});P.link(room);if(replay(room,keys)&&(!note||replay(room,note,1)))return true;room.e.length=ne;c.set(was)}
  P.link(room);return null}
const replay=(r,f,n)=>{const s=P.fresh(r);for(const k of f){P.step(r,s,k);if(s[I.DEAD])return false;if(s[I.WON])return !n||!!s[I.NOTE]}return false};
const SECN=9; // rooms in a stretch
function chapter(c){seed0=1+c*100000;const rnd=G.rng(c+5);const A=[];let en='L',dir=1;const upish=[.45,.35,.5,.35,.75,.3,.3,.7][c];
  for(let s=0;s<4;s++)for(let i=0;i<SECN;i++){const u=i/(SECN-1),S=CHAP[c].sec[s],last=s===3&&i===SECN-1;let ex=last?'R':(rnd()<(S.up?1:upish)&&!(S.chase&&!S.up)?'U':'R');if(S.up&&last)ex='U';if(i===SECN-1&&s<3)ex='R'; // a rest place follows a stretch
      if(en==='D'&&ex==='R'&&dir<0&&0)dir=1;const q=specOf(c,s,u);const spec={...q,enter:en,exit:ex,way:ex==='U'?(rnd()<.4?'U':'Z'):en==='D'?'Z':'R',wide:44+Math.floor(rnd()*18)};
      if(ex==='R'&&en==='L')spec.way='R';if(en==='D'&&ex==='R')spec.way=rnd()<.5?'R':'Z';
      spec.n=i<2?[3,5]:[5+Math.floor(c*.45),7+Math.floor(c*.65)+(u>.6?1:0)];if(i<2){spec.beats=Object.fromEntries([...S.lead.map(k=>[k,3]),['hop',1.2],['wall',.6],['dash1',.8]]);spec.must=S.lead;spec.diff*=.6;spec.near=2.4;spec.spikes*=.7}else if(i<4)spec.must=S.lead;
      spec.chase=S.chase&&i>1?{...S.chase}:null;spec.note=rnd()<.7&&!(spec.chase&&s===3);if(spec.chase){spec.n=[7,10];spec.maxW=170}
      if(en==='D'&&dir<0&&rnd()<.5)dir=1;else if(en==='D'&&rnd()<.35&&!last)dir=-dir;if(last)0;
      const mir=dir<0;const z=best(spec,mir,3,14000,c+'.'+s+'.'+i);A.push({...z,s});console.log('ch'+(c+1),s,i,(mir?'<':'>')+en+ex,z.room.w+'x'+z.room.h,z.seq.join(' '),'script',z.fr.length,'solver',z.keys.length,z.note?'note':'',z.tries);
      if(ex==='U')en='D';else en='L';if(en==='L'&&i===SECN-1&&s<3)dir=1}
  // three hidden rooms, their doors in rooms where one fits
  const H=[];const spots=[];for(let i=2;i<A.length-1;i++)spots.push(i);const doors=[];for(let i=spots.length-1;i>0;i--){const j=Math.floor(rnd()*(i+1));[spots[i],spots[j]]=[spots[j],spots[i]]}
  for(const i of spots){if(H.length>=4)break;if(CHAP[c].sec[A[i].s].chase&&A[i].room.chase)continue;if(doors.some(d=>Math.abs(d-i)<5))continue;const copy={...A[i].room,cells:A[i].room.cells.slice(),e:A[i].room.e.slice()};P.link(copy);if(!burrow(copy,A[i].keys,A[i].note,rnd))continue;if(!replay(copy,A[i].keys)||A[i].note&&!replay(copy,A[i].note,1)){continue}
    copy.e[copy.e.length-1].to=H.length;A[i].room=copy;doors.push(i);const m={};for(const b of CHAP[c].mix)m[b]=2;const sp={...specOf(c,Math.min(3,H.length),1),beats:{...m,hop:.8,dash1:1.4,wall:1},shape:['ruin','cave','isle','ruin'][H.length],wind:null,chase:null,enter:'L',exit:'R',way:'R',n:[5,7],diff:Math.min(1,.4+c*.075),note:false};const z=best(sp,false,2,9000,'hidden');
    // the prize lies on the last steps of the way
    const st=P.fresh(z.room);const T=[];for(const k of z.keys){P.step(z.room,st,k);T.push([st[0],st[1],st[I.GR]])}const put=(f,o)=>{const q=T[Math.max(0,Math.min(T.length-1,Math.floor(f)))];z.room.e.push({k:'n',x:Math.round(q[0]-2),y:Math.round(q[1]),w:12,h:12,...o})};if(H.length===0){put(T.length-26,{jo:1})}else{put(T.length*.4,{});put(T.length-26,{})}P.link(z.room);if(!replay(z.room,z.keys,1))throw Error('prize');H.push(z)}
  if(H.length<3)console.log('!! hidden rooms',H.length);
  // the other side
  const B=[];en='L';dir=1;for(let i=0;i<12;i++){const s=i%4,S=CHAP[c].sec[s],m={};for(const b of CHAP[c].mix)m[b]=1.6;const u=i/11;const ex=i===11?'R':rnd()<.45?'U':'R';const beats={dash1:1.4,wall:.8,kickdash:1.2,super:.8,curl:.8,...m};for(const b of S.lead)beats[b]=(beats[b]||0)+1.4;delete beats.hop;if((S.dash||1)>1||c===7){beats.twice=2;beats.long=2}else delete beats.twice;
    const spec={...specOf(c,s,1),beats,diff:Math.min(1.15,.72+c*.03+u*.2),near:1.5,spikes:.9,dash:c===7?2:1,wind:S.wind&&i%8<4?S.wind:null,chase:i===10?{k:.74,wait:60}:null,enter:en,exit:ex,way:ex==='U'?(rnd()<.4?'U':'Z'):en==='D'?'Z':'R',wide:46+Math.floor(rnd()*16),n:[7,10],note:false};if(en==='D'&&rnd()<.4)dir=-dir;const z=best(spec,dir<0,2,14000,'b'+c+'.'+i);B.push({...z,s});console.log('B'+(c+1),i,en+ex,z.room.w+'x'+z.room.h,z.seq.join(' '),'solver',z.keys.length);en=ex==='U'?'D':'L'}
  const j=l=>l.map(z=>({r:clean(z.room),s:z.s,k:rle(z.keys),n:z.note?rle(z.note):undefined,f:z.fr.length,q:z.keys.length}));
  fs.writeFileSync(path.join(out,c+'.json'),JSON.stringify({A:j(A),H:j(H),B:j(B)}));console.log('== chapter',c+1,'rooms',A.length,'hidden',H.length,'B',B.length,'notes',A.filter(z=>z.note).length)}
module.exports={mirror,replay,rle,clean,burrow};
if(require.main===module){const a=process.argv[2];for(const c of a==='all'?[0,1,2,3,4,5,6,7]:a.split(',').map(Number)){const t=Date.now();chapter(c);console.log('took',(Date.now()-t)/1000|0,'s')}}
