/* Every Box: every sound is made here from numbers. A thing set down sounds of what it is, how big it is, and what it stands on. */
const SR=32000,TAU=Math.PI*2;
const Synth=(()=>{
const N=s=>new Float32Array(Math.ceil(s*SR));
const seed=s=>{let h=2166136261;for(const c of s)h=Math.imul(h^c.charCodeAt(0),16777619);return h>>>0};
const rng=s=>()=>{s|=0;s=s+0x6D2B79F5|0;let t=Math.imul(s^s>>>15,1|s);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296};
/** a ringing tone: f in Hz, a loudness, d seconds until a third is left, at time t */
function ring(b,f,a,d,t=0,o={}){if(f>SR*.45||a<.002)return b;const s=t*SR|0,n=Math.min(b.length-s,d*7*SR|0),k=Math.exp(-1/(d*SR)),at=(o.at||.0015)*SR;let e=a,p=o.ph||0;const df=o.to?Math.pow(o.to/f,1/(n||1)):1;let w=TAU*f/SR;for(let i=0;i<n;i++){const q=i<at?i/at:1;let v=Math.sin(p);if(o.h)v+=o.h*Math.sin(2*p)+o.h*.5*Math.sin(3*p);if(o.sq)v=Math.tanh(v*o.sq);b[s+i]+=v*e*q;p+=w*(o.vib?1+o.vib*Math.sin(TAU*5.5*i/SR):1);w*=df;e*=k}return b}
/** a breath of noise through a band: f, width q */
function hiss(b,f,a,d,t=0,q=1,R=rng(7),o={}){const s=t*SR|0,n=Math.min(b.length-s,(o.len||d*6)*SR|0),k=Math.exp(-1/(d*SR)),at=(o.at||.001)*SR;let e=a,lo=0,ba=0,F=f;const df=o.to?Math.pow(o.to/f,1/(n||1)):1;for(let i=0;i<n;i++){const g=2*Math.sin(Math.PI*Math.min(F,SR*.16)/SR);const x=R()*2-1;lo+=g*ba;const hi=x-lo-q*ba;ba+=g*hi;const v=(o.lp?lo:o.hp?hi:ba);b[s+i]+=v*e*(i<at?i/at:1);if(!o.flat||i>n-SR*.03)e*=o.flat?.996:k;F*=df}return b}
/** a plucked string */
function pluck(b,f,a,t=0,o={}){const s=t*SR|0,L=SR/f,n=Math.floor(L),fr=L-n,R=rng((f*97|0)+(o.seed||1)),d=new Float32Array(n+2);let l=0;const br=o.br??.5;for(let i=0;i<n+1;i++){l+=(R()*2-1-l)*br;d[i]=l}const pk=Math.max(2,n*(o.pos||.18)|0);for(let i=n;i>=pk;i--)d[i]-=d[i-pk]*.7;const dec=o.dec??.996,len=Math.min(b.length-s,(o.len||2.4)*SR|0);let p=0,y=0;for(let i=0;i<len;i++){const q=(p+1)%(n+1),v=d[p]*(1-fr*.5)+d[q]*fr*.5;y=y*(o.lp??.45)+v*(1-(o.lp??.45));d[p]=y*dec;b[s+i]+=v*a*(i>len-900?(len-i)/900:1);p=q}return b}
function norm(b,m){let k=0;for(const v of b)if(Math.abs(v)>k)k=Math.abs(v);if(k>0){k=m/k;for(let i=0;i<b.length;i++)b[i]*=k}return b}
const KIND={g:{f:2300,r:[[1,1,.2],[2.74,.5,.12],[5.1,.25,.06],[7.9,.12,.03]]},m:{f:820,r:[[1,1,.3],[1.51,.6,.24],[2.63,.6,.18],[3.92,.35,.12],[5.4,.2,.08]]},c:{f:1250,r:[[1,1,.085],[2.17,.55,.05],[3.6,.3,.03]],n:[3000,.15,.006]},w:{f:430,r:[[1,1,.045],[2.42,.55,.03],[4.2,.3,.018]],n:[1400,.4,.008]},p:{n:[2400,.9,.035],n2:[1100,.5,.05]},t:{n:[520,1.6,.07],n2:[1500,.25,.05]},l:{f:760,r:[[1,.9,.028],[1.83,.55,.022],[3.05,.3,.014]],n:[2600,.35,.006]},s:{f:980,r:[[1,.9,.03],[1.7,.7,.025],[2.9,.4,.012]],n:[2100,.5,.01]},a:{leaf:1,n:[3400,.4,.05]},e:{f:150,r:[[1,1.2,.05],[2.3,.5,.03]],n:[850,.7,.03]},k:{jing:1},h:{n:[340,2.4,.09],f:95,r:[[1,.6,.06]]},r:{f:210,r:[[1,.9,.09],[2.1,.5,.06],[3.4,.3,.04]],str:1}};
const ON={wood:{f:165,a:.55,d:.05,k:1},cloth:{f:82,a:.35,d:.05,k:.38,lp:.5},metal:{f:620,a:.3,d:.2,k:1.05,f2:1510},glass:{f:1900,a:.22,d:.1,k:1},tile:{f:330,a:.35,d:.022,k:1,n:2900},stone:{f:240,a:.45,d:.026,k:.95,n:1900},wall:{f:260,a:.5,d:.03,k:.7,n:2300}};
/** a thing of a kind and size comes down on something */
function land(id,kind,size,on){const K=KIND[kind]||KIND.w,S=ON[on]||ON.wood,h=seed(id),R=rng(h),z=Math.max(.45,Math.min(2.1,Math.pow(700/Math.max(30,size),.24)))*(.9+R()*.22),b=N(kind==='m'||kind==='g'||kind==='r'?.9:.45),dm=S.k;
  if(K.f)for(const[r,a,d]of K.r)ring(b,K.f*z*r*(1+(R()-.5)*.05),a*(S.lp?.55:1),d*dm*Math.min(1.5,1/Math.sqrt(z)));
  if(K.n)hiss(b,K.n[0]*Math.sqrt(z),K.n[1],K.n[2]*(S.lp?1.2:1),0,.8,R);if(K.n2)hiss(b,K.n2[0]*z,K.n2[1],K.n2[2],.02+R()*.03,.7,R);
  if(K.leaf)for(let i=0;i<7;i++)hiss(b,2600+R()*3200,.3+R()*.4,.008+R()*.014,i*.028+R()*.02,.5,R);
  if(K.jing)for(let i=0;i<6;i++)ring(b,2600+R()*3400,.35,.03+R()*.03,i*.03*R()+i*.012);
  if(K.str)for(const f of[146.8,220,293.7])pluck(b,f*(1+R()*.004),.13,.01,{len:.8,dec:.99});
  const heavy=Math.min(1.5,.55+size/1500);ring(b,S.f*(1.15-heavy*.2),S.a*heavy,S.d*(.7+heavy*.4),0,{to:S.f*.62});if(S.f2)ring(b,S.f2,S.a*.4,S.d*.7);if(S.n)hiss(b,S.n,.35,.005,0,.6,R);
  if(R()>.55)ring(b,(K.f||300)*z*1.03,.16,.03*dm,.055+R()*.03); // it settles
  return norm(b,.32+.2*Math.min(1,heavy-.4))}
const sq=(b,l)=>{for(const[f,t,d,a]of l)ring(b,f,a||.4,d,t,{sq:3});return b};
const LOWS=[146.83,195.99,220,261.63,293.66];
/** what things do when they are pressed */
const ACT={
 clink:R=>{const b=N(.7);const f=1900+R()*900;ring(b,f,.6,.16);ring(b,f*2.7,.25,.08);ring(b,f*1.04,.4,.14,.09);return b},
 boil:R=>{const b=N(1.3);for(let i=0;i<16;i++)ring(b,240+R()*420,.3,.018,i*.07+R()*.04,{to:700+R()*500});hiss(b,3000,.12,.4,0,.6,R,{at:.3});return b},
 gong:R=>{const b=N(2);const f=300+R()*60;for(const[r,a,d]of[[1,.7,.5],[1.48,.5,.4],[2.3,.5,.3],[3.7,.3,.2],[5.1,.2,.1]])ring(b,f*r,a,d);return b},
 knock:R=>{const b=N(.5);for(const t of[0,.13])ring(b,330+R()*40,.8,.03,t),hiss(b,1200,.4,.008,t,.8,R);return b},
 sizzle:R=>hiss(N(1),4200,.5,.5,0,.5,R,{at:.04,len:1}),whistle:R=>{const b=N(1.2);ring(b,1500,.4,.5,0,{at:.3,to:2100,vib:.02});return hiss(b,2600,.2,.3,0,.4,R,{at:.2})},
 pop:R=>{const b=N(.5);hiss(b,1800,.5,.01,0,.8,R);ring(b,300,.8,.03,.02,{to:640});return ring(b,900,.2,.08,.05)},
 whirr:R=>{const b=N(1.3);ring(b,120,.35,.45,0,{at:.25,h:.7,to:190});return hiss(b,900,.35,.35,0,.5,R,{at:.25})},
 steam:R=>hiss(N(1.1),5200,.5,.3,0,.6,R,{at:.12,to:3000}),grind:R=>{const b=N(1);for(let i=0;i<24;i++)hiss(b,1300+R()*900,.5,.012,i*.036,.6,R);return b},
 ring:()=>{const b=N(1.2);for(let i=0;i<14;i++)ring(b,i&1?2350:1980,.4,.05,i*.06);return b},rattle:R=>{const b=N(.7);for(let i=0;i<9;i++)ring(b,900+R()*2300,.4,.018,i*.05+R()*.03);return b},
 lid:R=>{const b=N(.8);for(let i=0;i<5;i++)ring(b,700+i*12,.6/(i+1),.07,.09*i*(1-i*.08));return hiss(b,2400,.3,.01,0,.7,R)},
 puff:R=>hiss(N(.6),800,.7,.09,0,.7,R,{at:.05}),squirt:R=>hiss(N(.35),2200,.6,.05,0,.4,R,{at:.03,to:900}),plop:()=>ring(N(.4),180,.9,.06,0,{to:620}),
 squeak:()=>{const b=N(.45);ring(b,720,.5,.06,0,{to:1250,h:.4});return ring(b,1100,.45,.07,.16,{to:640,h:.4})},jingle:R=>{const b=N(.9);for(let i=0;i<11;i++)ring(b,2700+R()*3000,.3,.06,i*.05+R()*.03);return b},
 tick:R=>{const b=N(1.8);for(let i=0;i<6;i++){hiss(b,i&1?2200:3100,.6,.004,i*.27,.5,R);ring(b,i&1?1500:1900,.3,.008,i*.27)}return b},
 vroom:R=>{const b=N(.9);ring(b,70,.7,.3,0,{at:.08,h:.8,to:150});return hiss(b,400,.4,.2,0,.6,R)},toot:()=>{const b=N(1);for(const t of[0,.28])for(const f of[466,587,698])ring(b,f,.25,.12,t,{at:.02,h:.3});return b},
 bounce:R=>{const b=N(1.1);let t=0,g=.3;for(let i=0;i<6;i++){ring(b,140,.8*Math.pow(.7,i),.035,t,{to:90});t+=g;g*=.72}return b},spin:R=>{const b=N(1.5);ring(b,420,.2,.5,0,{at:.05,to:260,vib:.03});return hiss(b,2100,.2,.4,0,.3,R)},
 shuffle:R=>{const b=N(.8);for(let i=0;i<18;i++)hiss(b,2600+R()*800,.4,.005,i*.03,.7,R);return b},dice:R=>{const b=N(.9);let t=0;for(let i=0;i<9;i++){ring(b,1500+R()*700,.55*Math.pow(.86,i),.009,t);hiss(b,2600,.3,.004,t,.7,R);t+=.035+R()*.06}return b},
 beep:()=>sq(N(.45),[[880,0,.03],[1174.7,.12,.05]]),harm:()=>{const b=N(1.1);for(const[f,t]of[[392,0],[494,.0],[587,.35],[494,.35]])ring(b,f,.25,.2,t,{at:.05,h:.6,vib:.006});return b},
 scale:()=>{const b=N(1.5);[784,880,988,1174.7,1318.5].forEach((f,i)=>{ring(b,f,.5,.1,i*.13);ring(b,f*3.9,.15,.03,i*.13)});return b},drum:R=>{const b=N(.8);for(const t of[0,.22,.33]){ring(b,150,.9,.06,t,{to:85});hiss(b,900,.3,.02,t,.6,R)}return b},
 music:()=>{const b=N(3.2);[1174.7,1396.9,1760,1568,1396.9,1318.5,1174.7].forEach((f,i)=>{ring(b,f,.4,.3,i*.3);ring(b,f*2.99,.1,.09,i*.3)});return b},snow:()=>{const b=N(1.6);[2093,2349,2637,3136,2794].forEach((f,i)=>ring(b,f,.2,.25,i*.12));return b},
 coins:R=>{const b=N(.8);for(let i=0;i<7;i++){const f=3100+R()*1500;ring(b,f,.35,.05,i*.07);ring(b,f*1.5,.2,.03,i*.07)}return b},sea:R=>{const b=N(2.4);hiss(b,700,.5,.7,0,.6,R,{at:.8,to:420});return hiss(b,2600,.18,.5,.5,.6,R,{at:.5})},
 roar:R=>{const b=N(.8);ring(b,190,.6,.2,0,{at:.05,to:90,h:.9,vib:.05});return hiss(b,600,.4,.15,0,.5,R)},creak:R=>{const b=N(1.1);for(let i=0;i<22;i++)ring(b,420+i*9+R()*30,.3,.012,i*.02);for(let i=0;i<18;i++)ring(b,560-i*9,.3,.012,.55+i*.022);return b},
 click:R=>{const b=N(.2);hiss(b,2600,.8,.004,0,.6,R);hiss(b,1900,.5,.005,.045,.6,R);return ring(b,1300,.3,.007)},tune:null,phone:()=>{const b=N(1.7);for(let i=0;i<20;i++)ring(b,i&1?1480:1250,.35,.05,i*.045+(i>9?.35:0));return b},
 shutter:R=>{const b=N(.4);hiss(b,3200,.8,.006,0,.6,R);hiss(b,1700,.6,.012,.09,.6,R);return ring(b,700,.2,.02,.09)},snip:R=>{const b=N(.4);for(const t of[0,.14]){hiss(b,4200,.5,.016,t,.4,R);ring(b,3300,.2,.02,t+.03)}return b},
 type:R=>{const b=N(1.1);for(let i=0;i<7;i++){hiss(b,1900+R()*600,.6,.006,i*.11+R()*.03,.6,R);ring(b,620,.3,.009,i*.11)}return ring(b,2350,.35,.16,.85)},tv:R=>{const b=N(.7);ring(b,90,.4,.1,0,{h:.6});return hiss(b,3300,.3,.15,.03,.4,R,{at:.02})},
 sew:R=>{const b=N(1.2);for(let i=0;i<17;i++){ring(b,240,.5,.01,i*.062);hiss(b,2300,.4,.005,i*.062+.02,.6,R)}return b},photo:()=>{const b=N(1.4);ring(b,1046,.2,.3);ring(b,1568,.14,.35,.12);return b},turn:R=>hiss(N(1.6),5200,.25,.6,0,.7,R,{at:.1}),
 leaves:R=>{const b=N(.7);for(let i=0;i<14;i++)hiss(b,2600+R()*3400,.35,.012,i*.035+R()*.02,.5,R);return b},
 saz:(R,n)=>{const b=N(2.4),S=[0,150,300,500,700,850,1000,1200],p=[[0,3,2,1,0],[4,3,4,5,4],[2,1,0,1,2],[7,5,4,3,4],[3,2,1,2,0]][n%5];p.forEach((d,i)=>{const f=220*Math.pow(2,S[d]/1200);pluck(b,f,.5,i*.19,{len:1.4,dec:.994,pos:.12,br:.7});pluck(b,f*1.003,.3,i*.19+.012,{len:1.2,dec:.993,pos:.1,br:.7,seed:3})});pluck(b,110,.4,0,{len:2.2});pluck(b,164.8,.25,.76,{len:1.5});return b},
 strum:()=>{const b=N(2.4);[98,146.8,196,246.9,293.7,392].forEach((f,i)=>pluck(b,f,.35,i*.028,{len:2.2,dec:.996}));return b},bow:()=>{const b=N(1.6);for(const[f,t]of[[440,0],[523,.3],[494,.55],[440,.8]])ring(b,f,.3,.22,t,{at:.05,h:.7,vib:.008,sq:1.4});return b},
 flute:R=>{const b=N(1.9);for(const[f,t]of[[587,0],[660,.4],[587,.75],[523,1]]){ring(b,f,.4,.26,t,{at:.07,vib:.006,h:.12});hiss(b,f*2,.12,.15,t,.2,R,{at:.05})}return b},fork:()=>ring(N(2),440,.5,.55),strings:()=>{const b=N(1.3);[293.7,440,587].forEach((f,i)=>pluck(b,f,.4,i*.16,{len:1}));return b},
 metro:R=>{const b=N(2.1);for(let i=0;i<4;i++){ring(b,i?900:1250,.6,.012,i*.5);hiss(b,2200,.4,.005,i*.5,.7,R)}return b},plane:R=>{const b=N(1.1);for(const t of[0,.5])hiss(b,1500,.6,.14,t,.5,R,{at:.09,to:3200});return b},saw:R=>{const b=N(1.1);for(let i=0;i<4;i++)hiss(b,i&1?1500:2100,.55,.07,i*.24,.4,R,{at:.06});return b},sand:R=>{const b=N(1);for(let i=0;i<4;i++)hiss(b,i&1?3100:3900,.4,.07,i*.22,.7,R,{at:.07});return b},
 purr:()=>{const b=N(1.8);for(let i=0;i<b.length;i++){const t=i/SR;b[i]=Math.sin(TAU*52*t)*.5*(.55+.45*Math.sin(TAU*24*t))*Math.min(1,t*5)*Math.min(1,(1.8-t)*3)*(.75+.25*Math.sin(TAU*.9*t))+Math.sin(TAU*104*t)*.2*(.5+.5*Math.sin(TAU*24*t))*Math.min(1,(1.8-t)*3)*Math.min(1,t*5)}return b},
 meow:()=>{const b=N(.9);ring(b,520,.4,.12,0,{at:.05,to:880,h:.5});return ring(b,860,.45,.18,.16,{at:.03,to:430,h:.6})}};
/** small sounds of the house and the hands */
const FX={
 pick:R=>{const b=N(.22);hiss(b,1500,.4,.025,0,.6,R);return ring(b,420,.25,.02,0,{to:700})},turn:R=>{const b=N(.2);hiss(b,2300,.3,.012,0,.7,R);return ring(b,600,.25,.015,.02)},no:()=>{const b=N(.3);ring(b,190,.5,.04);return ring(b,160,.4,.05,.09)},
 door:R=>{const b=N(.7);hiss(b,2200,.35,.006,0,.7,R);for(let i=0;i<12;i++)ring(b,300+i*7+R()*20,.12,.012,.05+i*.022);return ring(b,140,.3,.04,.33)},shut:R=>{const b=N(.4);ring(b,150,.8,.045,.02,{to:95});return hiss(b,900,.5,.02,.02,.7,R)},drawer:R=>{const b=N(.5);hiss(b,750,.6,.09,0,.6,R,{at:.06,to:1200});return ring(b,190,.5,.03,.22)},
 paper:R=>{const b=N(.45);for(let i=0;i<5;i++)hiss(b,2000+R()*2400,.4,.018,i*.05+R()*.03,.6,R);return b},tape:R=>{const b=N(.8);hiss(b,2600,.6,.3,0,.4,R,{at:.03,to:4600,len:.5});return hiss(b,800,.6,.03,.5,.7,R)},box:R=>{const b=N(.5);hiss(b,560,1,.05,0,.7,R);return ring(b,120,.6,.05,0,{to:80})},
 lamp:R=>{const b=N(.25);hiss(b,2300,.6,.004,0,.6,R);return ring(b,1700,.25,.012,.03)},stick:()=>{const b=N(1.2);[659,784,988,1318].forEach((f,i)=>{ring(b,f,.35,.18,i*.08);ring(b,f*2,.1,.1,i*.08)});return b},
 good:()=>{const b=N(1.5);[293.7,440,587.3].forEach((f,i)=>pluck(b,f,.5,i*.11,{len:1.3,dec:.995}));return b},hint:()=>{const b=N(1);ring(b,494,.35,.16);return ring(b,440,.3,.2,.16)},key:R=>{const b=N(.9);hiss(b,2400,.5,.01,0,.6,R);for(let i=0;i<4;i++)ring(b,2100+R()*900,.3,.03,i*.07);return ring(b,240,.7,.05,.36)},bell:()=>{const b=N(2);ring(b,659,.5,.5);ring(b,523,.5,.6,.38);return b},page:R=>hiss(N(.4),1700,.5,.06,0,.5,R,{at:.05,to:3000}),snap:null,tap:R=>{const b=N(.12);hiss(b,1700,.5,.007,0,.7,R);return ring(b,520,.3,.012)}};
ACT.tune=(R,n)=>{const b=N(3);const S=[0,2,3,5,7,8,10,12],m=[[4,3,2,0,2,3],[7,5,4,2,4,0],[0,2,4,5,4,2]][n%3];m.forEach((d,i)=>{const f=392*Math.pow(2,S[d]/12);ring(b,f,.28,.16,i*.34,{at:.02,h:.4,sq:1.6});ring(b,f/2,.12,.18,i*.34,{h:.2})});for(let i=0;i<8;i++)hiss(b,900,.16,.02,i*.34,.6,R);const o=N(3);let l=0,p=0;for(let i=0;i<b.length;i++){l+=(b[i]-l)*.35;p+=(l-p)*.05;o[i]=l-p}return o};
FX.snap=ACT.shutter;
const act=(k,n=0,id='')=>norm((ACT[k]||ACT.click)(rng(seed(id+k)+n),n),k==='purr'?.4:.42);const fx=k=>norm(FX[k](rng(seed(k))),{no:.25,pick:.22,turn:.2,tap:.18,paper:.28,hint:.3}[k]||.4);
return{land,act,fx,pluck,ring,hiss,norm,N,seed,rng,ACT,FX,KIND,ON}})();

/* music: ten small pieces, one for each home. Notes are steps of a scale in cents; the tune is written, the hand that plays it wanders a little. */
const SCALES={hus:[0,150,300,500,700,850,1000],min:[0,200,300,500,700,800,1000],dor:[0,200,300,500,700,900,1000],maj:[0,200,400,500,700,900,1100],hic:[0,100,400,500,700,800,1000],mix:[0,200,400,500,700,900,1000],pen:[0,300,500,700,1000,1200,1500]};
/* tune: degree or '.', a bar to a word; bass: degree for each bar */
const SONGS=[
 {k:220,s:'hus',b:76,v:'saz',tune:'4.3.2.1. 2.3.4... 4.5.4.3. 2.1.0... 0.2.3.4. 6.5.4.3. 2.3.2.1. 0.......',bass:[0,0,3,0,0,3,1,0]},
 {k:261.6,s:'maj',b:96,v:'nyl',tune:'4.2.4.7. 6.5.4... 3.1.3.5. 4.3.2... 4.2.4.7. 8.7.5... 4.3.1.6. 0.......',bass:[0,5,3,0,0,3,4,0]},
 {k:246.9,s:'mix',b:84,v:'nyl',tune:'0...4.5. 4...2... 1...3.4. 2....... 0...4.5. 7...6.5. 4.3.2.1. 0.......',bass:[0,0,4,0,0,3,4,0]},
 {k:220,s:'min',b:70,v:'pno',tune:'2...4... 3...1... 2.3.4... ....0... 5...4... 3...2... 1....... 1.......',bass:[0,4,5,0,3,0,4,4]},
 {k:196,s:'min',b:56,v:'pno',tune:'4....... 3.2..... 0....... ........ 2....... 1.0..... 4....... ........',bass:[0,3,5,4,0,3,0,0]},
 {k:293.7,s:'pen',b:88,v:'nyl',tune:'0.1.2.3. 4...3... 2.3.2.1. 0....... 4.5.4.3. 2...3... 1.2.1.0. 0.......',bass:[0,2,3,0,2,3,1,0]},
 {k:196,s:'hic',b:54,v:'ney',tune:'0...1... 2...... 3...2... 1....... 4...3... 2...1... 0....... ........',bass:[0,0,3,1,0,3,0,0]},
 {k:246.9,s:'dor',b:92,v:'saz',tune:'0.2.4.2. 5.4.2... 3.4.5.6. 4....... 7.6.4.5. 4.2.3... 1.2.3.1. 0.......',bass:[0,3,3,0,0,3,6,0]},
 {k:329.6,s:'maj',b:80,v:'bel',tune:'4.4.2... 3.2.0... 1.2.3.1. 2....... 4.4.2... 5.4.2... 3.2.1.1. 0.......',bass:[0,3,4,0,0,3,4,0]},
 {k:220,s:'hus',b:82,v:'all',tune:'4.3.2.1. 2.3.4.7. 7.6.5.4. 5.4.3... 0.2.3.4. 6.5.4.3. 2.3.2.1. 0.......',bass:[0,0,3,3,0,3,1,0]}];
function noteOf(S,d,o=0){const l=SCALES[S.s];return S.k*Math.pow(2,o+Math.floor(d/l.length)*(S.s==='pen'?0:1)+(l[((d%l.length)+l.length)%l.length]+(S.s==='pen'&&d>=l.length?1200*Math.floor(d/l.length):0))/1200)}
function noteBuf(v,f){const S=Synth,b=S.N(v==='bel'?1.8:v==='bas'?2.6:2.4);if(v==='saz'){S.pluck(b,f,.6,0,{dec:.9945,pos:.11,br:.75,len:2});S.pluck(b,f*1.0035,.35,.009,{dec:.994,pos:.1,br:.7,len:1.8,seed:5})}else if(v==='nyl')S.pluck(b,f,.8,0,{dec:.996,pos:.3,br:.35,len:2.3});else if(v==='pno'){for(const[r,a,d]of[[1,.7,.62],[2.001,.28,.4],[3.004,.14,.25],[4.01,.07,.16],[.5,.12,.7]])S.ring(b,f*r,a,d,0,{at:.006});S.hiss(b,900,.1,.02,0,.7)}
  else if(v==='bel'){for(const[r,a,d]of[[1,.6,.4],[3.01,.18,.16],[5.4,.06,.06]])S.ring(b,f*r,a,d)}else if(v==='ney'){S.ring(b,f,.5,.6,0,{at:.12,vib:.006,h:.1});S.hiss(b,f*2,.12,.4,0,.18,undefined,{at:.1})}else if(v==='bas'){S.pluck(b,f,.8,0,{dec:.997,pos:.35,br:.22,len:2.5});S.ring(b,f,.3,.4,0,{at:.01})}return S.norm(b,v==='bas'?.34:.3)}

const A_=(()=>{let ac=null,out,sg,mg,held=false;const C=new Map();const O={sound:.9,music:.55};
const toBuf=(k,f)=>{let b=C.get(k);if(!b){const d=f();b=ac.createBuffer(1,d.length,SR);b.getChannelData(0).set(d);C.set(k,b);if(C.size>420)C.delete(C.keys().next().value)}return b};
const play=(b,v=1,o={})=>{const s=ac.createBufferSource(),g=ac.createGain();s.buffer=b;s.playbackRate.value=o.rate||1;g.gain.value=v;let n=g;if(o.pan&&ac.createStereoPanner){const p=ac.createStereoPanner();p.pan.value=Math.max(-.8,Math.min(.8,o.pan));g.connect(p);n=p}s.connect(g);n.connect(o.to||sg);s.start(o.at||0);return s};
const ready=()=>ac&&!held&&ac.state==='running';
let song=-1,timer=0,next=0,step=0,rnd=Synth.rng(5);
const sched=()=>{if(!ready()||song<0||O.music<=0)return;const S=SONGS[song],e=60/S.b/2;if(next<ac.currentTime)next=ac.currentTime+.15;while(next<ac.currentTime+.7){const bars=S.tune.split(' '),B=bars.length,bar=Math.floor(step/8)%B,i=step%8,round=Math.floor(step/8/B),rest=round%4===3; // one round in four only the low strings
    const c=(bars[bar]+'........')[i],v=S.v==='all'?['saz','nyl','bel'][round%3]:S.v,h=()=>next+rnd()*.018;
    if(c!=='.'&&!rest){const d=parseInt(c,36),f=noteOf(S,d,round%4===2&&v!=='bel'?0:0);play(toBuf('n'+v+f.toFixed(1),()=>noteBuf(v,f)),.62+rnd()*.25,{to:mg,at:h(),pan:.12});if(round%2&&i===0&&v!=='ney'){const f2=noteOf(S,d+2);play(toBuf('n'+v+f2.toFixed(1),()=>noteBuf(v,f2)),.26,{to:mg,at:next+.03,pan:-.2})}}
    if(i===0||i===4&&(bar&1||rest)){const d=S.bass[bar]+(i?4:0),f=noteOf(S,d,-1);play(toBuf('nbas'+f.toFixed(1),()=>noteBuf('bas',f)),i?.4:.62,{to:mg,at:h()})}
    if(rest&&i%4===2){const d=S.bass[bar]+2,f=noteOf(S,d);play(toBuf('nnyl'+f.toFixed(1),()=>noteBuf('nyl',f)),.24,{to:mg,at:h(),pan:-.25})}
    next+=e;step++}};
return{O,get on(){return!!ac},init(){if(!ac){const K=window.AudioContext||window.webkitAudioContext;if(!K)return;try{ac=new K()}catch(e){return}out=ac.createDynamicsCompressor();out.threshold.value=-14;out.ratio.value=4;out.connect(ac.destination);sg=ac.createGain();mg=ac.createGain();sg.connect(out);mg.connect(out);
    // a small room round the music
    const d=ac.createDelay(.5),f=ac.createGain(),l=ac.createBiquadFilter();d.delayTime.value=.23;f.gain.value=.28;l.type='lowpass';l.frequency.value=1800;mg.connect(d);d.connect(l);l.connect(f);f.connect(d);f.connect(out);this.vol();timer=setInterval(sched,180)}if(ac.state==='suspended'&&!held)ac.resume()},
  vol(){if(!ac)return;sg.gain.value=O.sound;mg.gain.setTargetAtTime(O.music*.6,ac.currentTime,.1)},hold(v){held=v;if(ac)v?ac.suspend():ac.resume()},
  song(n){if(n===song)return;song=n;step=0;next=ac?ac.currentTime+.8:0},
  land(id,kind,size,on,pan){if(!ready()||!O.sound)return;play(toBuf('l'+id+on,()=>Synth.land(id,kind,size,on)),.9,{pan,rate:.97+Math.random()*.06})},
  act(k,n,id,pan){if(!ready()||!O.sound)return;play(toBuf('a'+k+(id||'')+(n||0),()=>Synth.act(k,n||0,id)),.85,{pan})},
  fx(k,v=1,pan){if(!ready()||!O.sound)return;play(toBuf('f'+k,()=>Synth.fx(k)),v,{pan,rate:.97+Math.random()*.06})}}})();
if(typeof module!=='undefined')module.exports={Synth,SONGS,noteBuf,noteOf,A_};
