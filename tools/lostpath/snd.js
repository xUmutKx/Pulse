/* ---------- SESLER: Pulse'un White Noise ortam sesleri + oyunun içinde üretilenler ---------- */
/* ambience loops come from Pulse's White Noise sounds (served by the app under amb/); when one is not on the phone, a made one stands in.
   everything else (birds, frogs, owl, wolf, crows, music, footsteps) is made here, so the page carries no sound files at all */
const AMBF={'wind-in-trees':['wind',1],'howling-wind':['wind',.7],'river':['selale',1.22],'waterfall':['selale',1],'waves':['waves',1],'campfire':['fire',1],'crickets':['crickets',1],'droplets':['damlama',1]};
const SY=(()=>{const SR=22050,rnd=M.random,mk=(s,c=1)=>ac.createBuffer(c,M.max(1,M.ceil(s*SR)),SR);
 /* a loop with no click: the tail is faded into the head */
 const loop=(sec,ch,fill)=>{const n=M.floor(SR*.6),L=M.ceil(sec*SR),b=mk(sec,ch);for(let c=0;c<ch;c++){const a=new Float32Array(L+n);fill(a,c);const d=b.getChannelData(c);for(let i=0;i<L;i++)d[i]=i<n?a[i]*(i/n)+a[L+i]*(1-i/n):a[i]}return b};
 const brown=a=>{let b=0;for(let i=0;i<a.length;i++){b=(b+(rnd()*2-1)*.02)/1.02;a[i]=b*3.5}return a};
 const lp=(a,k)=>{let y=0;for(let i=0;i<a.length;i++){y+=k*(a[i]-y);a[i]=y}return a};
 const white=n=>{const a=new Float32Array(n);for(let i=0;i<n;i++)a[i]=rnd()*2-1;return a};
 const add=(a,o,f,len,g)=>{const s=o*SR|0,n=len*SR|0;for(let i=0;i<n&&s+i<a.length;i++)if(s+i>=0)a[s+i]+=f(i/SR,i/n)*g};
 const env=(t,at,dec)=>t<at?t/at:M.exp(-(t-at)*dec);
 const R={
  'wind-in-trees':()=>loop(14,1,a=>{const b=brown(new Float32Array(a.length)),h=lp(white(a.length),.08);for(let i=0;i<a.length;i++){const t=i/SR,g=.55+.45*M.sin(t*.45+M.sin(t*.13)*2.2);a[i]=(b[i]*.75+h[i]*.9)*g*.7}}),
  'howling-wind':()=>loop(16,1,a=>{const b=brown(new Float32Array(a.length));let ph=0;for(let i=0;i<a.length;i++){const t=i/SR,f=430+120*M.sin(t*.23)+60*M.sin(t*.71);ph+=f/SR;const w=M.pow(M.max(0,M.sin(t*.4)),2);a[i]=b[i]*.6*(.6+.4*M.sin(t*.3))+M.sin(ph*6.283)*.1*w}}),
  'waterfall':()=>loop(10,1,a=>{const w=lp(white(a.length),.32),b=brown(new Float32Array(a.length));for(let i=0;i<a.length;i++)a[i]=w[i]*.55+b[i]*.45}),
  'river':()=>loop(10,1,a=>{const w=lp(white(a.length),.12);for(let i=0;i<a.length;i++)a[i]=w[i]*.5;for(let t=0;t<10.5;t+=.03+rnd()*.15){const f=380+rnd()*700;add(a,t,(u,q)=>M.sin(6.283*f*(1+q*.6)*u)*M.sin(M.PI*q),.035,.12)}}),
  'waves':()=>loop(14,1,a=>{const w=lp(white(a.length),.2),b=brown(new Float32Array(a.length));for(let i=0;i<a.length;i++){const t=i/SR,e=M.pow(.5+.5*M.sin(6.283*t/7+1.4),2.2)*.9+.1;a[i]=(w[i]*.6+b[i]*.5)*e}}),
  'campfire':()=>loop(8,1,a=>{brown(a);for(let i=0;i<a.length;i++)a[i]*=.4;for(let t=0;t<8.6;t+=.02+rnd()*.25){const g=.15+rnd()*.5,d=.003+rnd()*.012;add(a,t,(u,q)=>(rnd()*2-1)*(1-q),d,g)}}),
  'crickets':()=>loop(9,1,a=>{for(let c=0;c<3;c++){const f=4300+rnd()*900,per=.55+rnd()*.3,g=.05+rnd()*.04;for(let t=rnd()*per;t<9.6;t+=per*(.9+rnd()*.2))for(let p=0;p<3;p++)add(a,t+p*.032,(u,q)=>M.sin(6.283*f*u)*M.sin(M.PI*q),.018,g)}}),
  'droplets':()=>loop(9,1,a=>{for(let t=0;t<9.6;t+=.15+rnd()*.5){const f=900+rnd()*800,g=.12+rnd()*.15;add(a,t,(u,q)=>M.sin(6.283*f*(1+u*14)*u)*M.exp(-u*55),.08,g)}}),
  'birds':()=>loop(11,1,a=>{for(let t=.3;t<11.6;t+=.8+rnd()*1.8){const n=2+rnd()*5|0,f0=2400+rnd()*2200,sp=.7+rnd()*.7,g=.06+rnd()*.07;for(let s=0;s<n;s++){const d=.05+rnd()*.07,o=t+s*(d+.03),f=f0*(1+(rnd()-.5)*.25);add(a,o,(u,q)=>M.sin(6.283*f*(1+(sp-1)*q)*u)*M.sin(M.PI*q),d,g)}}}),
  'frog':()=>loop(8,1,a=>{for(let t=.2;t<8.6;t+=.5+rnd()*1){const f=130+rnd()*60,g=.18+rnd()*.1,n=1+rnd()*2|0;for(let k=0;k<n;k++)add(a,t+k*.22,(u,q)=>{let s=0;for(let h=1;h<6;h++)s+=M.sin(6.283*f*h*u)/h;return s*M.pow(M.abs(M.sin(6.283*28*u)),3)*M.sin(M.PI*q)},.17,g)}}),
  'm0':()=>pad(16,[110,164.81,220,261.63,329.63,493.88],.055),
  'm1':()=>pad(16,[146.83,220,293.66,349.23,440],.06),
  'm2':()=>pad(16,[98,138.59,196,207.65,293.66],.06,1),
  'owl':()=>{const b=mk(2.4),d=b.getChannelData(0);for(const[o,l]of[[0,.38],[.62,.22],[.95,.55]])add(d,o,(u,q)=>{const f=380-40*q;return(M.sin(6.283*f*u)+.18*M.sin(12.566*f*u))*M.sin(M.PI*M.min(1,q*1.2))},l,.5);return b},
  'wolf':()=>{const b=mk(4.2),d=b.getChannelData(0);let ph=0;for(let i=0;i<d.length;i++){const t=i/SR,q=t/4.2,f=(q<.35?420+340*(q/.35):760-260*(q-.35)/.65)+8*M.sin(6.283*5*t);ph+=f/SR;const e=M.min(1,t/.4)*M.min(1,(4.2-t)/.9);d[i]=(M.sin(ph*6.283)+.25*M.sin(ph*12.566)+.1*M.sin(ph*18.85))*e*.38+(rnd()*2-1)*.015*e}return b},
  'crows':()=>{const b=mk(1.6),d=b.getChannelData(0);for(const o of[0,.45,.92])add(d,o,(u,q)=>{const f=640-130*q,s=((u*f)%1)*2-1;return(s*.6+(rnd()*2-1)*.5)*M.sin(M.PI*q)*(1-q*.4)},.28,.33);return b},
  'steps':()=>{let L=0;for(const k in AU.i)for(const[o,dd]of AU.i[k])L=M.max(L,o+dd);const b=mk(L+.2),d=b.getChannelData(0);
   const burst=(o,len,g,k)=>{let y=0;add(d,o,(u,q)=>{const w=rnd()*2-1;y+=k*(w-y);return y*env(u,.004,9/len)},len,g)},grains=(o,len,n,g,k)=>{for(let i=0;i<n;i++)burst(o+rnd()*len,.004+rnd()*.008,g*(.4+rnd()*.6),k)};
   const S={grass:o=>{burst(o,.12,.55,.6);burst(o+.09,.1,.4,.6);grains(o,.2,8,.25,.8)},leaf:o=>{grains(o,.25,26,.35,.85);burst(o,.06,.25,.5)},dirt:o=>{burst(o,.12,.8,.18);burst(o+.08,.1,.55,.2);grains(o,.15,5,.3,.4)},
    gravel:o=>{grains(o,.28,40,.4,.6);burst(o,.08,.4,.25)},stone:o=>{add(d,o,(u)=>M.sin(6.283*1700*u)*M.exp(-u*400),.02,.4);burst(o,.03,.5,.7);add(d,o+.07,(u)=>M.sin(6.283*1500*u)*M.exp(-u*450),.02,.3);burst(o+.07,.025,.4,.7)},
    sand:o=>{let y=0;add(d,o,(u,q)=>{y+=.12*((rnd()*2-1)-y);return y*M.sin(M.PI*q)},.26,.7)},water:o=>{let y=0;add(d,o,(u,q)=>{y+=.25*((rnd()*2-1)-y);return y*env(u,.01,7)},.6,.8);for(let i=0;i<6;i++){const f=500+rnd()*700,t0=o+.05+rnd()*.4;add(d,t0,(u,q)=>M.sin(6.283*f*(1+q*.8)*u)*M.sin(M.PI*q),.03,.12)}},
    wood:o=>{add(d,o,(u)=>M.sin(6.283*105*u)*M.exp(-u*30),.14,.8);burst(o,.02,.35,.5)},snow:o=>{let y=0;add(d,o,(u,q)=>{y+=.3*((rnd()*2-1)-y);return y*(rnd()<.4?1:.2)*M.sin(M.PI*q)},.36,.65)}};
   for(const k in AU.i)for(const[o]of AU.i[k])(S[k]||S.grass)(o);return b}};
 /* a slow pad: each voice a sine with its octave, a little apart left and right, swelling on its own */
 function pad(sec,fs,g,eerie){return loop(sec,2,(a,c)=>{fs.forEach((f,j)=>{const df=(c?.35:-.35)*(1+j*.3),lf=6.283/(sec/(1+j%3)),ph=j*1.7;for(let i=0;i<a.length;i++){const t=i/SR,e=.5+.5*M.sin(lf*t+ph);a[i]+=(M.sin(6.283*(f+df)*t)+.3*M.sin(6.283*(2*f+df)*t)+(eerie?.15*M.sin(6.283*(f*1.06)*t):0))*e*g}})})}
 return R})();
async function ambLoad(k){if(AMBF[k])try{const r=await fetch('amb/'+AMBF[k][0]+'.ogg');if(r.ok){const u=await r.arrayBuffer();const b=await new Promise((f,j)=>{const p=ac.decodeAudioData(u,f,j);if(p&&p.catch)p.catch(j)});if(b)return b}}catch(e){}
 return SY[k]?SY[k]():null}
