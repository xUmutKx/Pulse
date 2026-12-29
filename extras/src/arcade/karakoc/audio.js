/* Sound: everything is made here. A plucked string, a skin drum, a reed, and a bell without a tongue. */
const SND=(()=>{
  let mv=1,A=null,out,mus,fxg,rev,on=true,mode='',step=0,next=0,noise,tm=null,inten=0;const pl={};
  const HZ=n=>146.83*Math.pow(2,n/12);
  // scales in half steps over D: hicaz, huzzam-like, kurdi, nikriz
  const SC={camp:[0,2,3,5,7,9,10],night:[0,2,3,5,7,8,10],l0:[0,1,4,5,7,8,10],l1:[0,1,3,5,6,8,10],l2:[0,2,3,6,7,9,10],l3:[0,1,3,5,7,8,11],title:[0,1,4,5,7,8,10],boss:[0,1,4,5,6,8,11]};
  const TP={camp:.27,night:.36,l0:.21,l1:.25,l2:.2,l3:.19,title:.33,boss:.165};
  // eight bars of melody as scale steps, null rests
  const _=null,ML={camp:[4,_,5,4,2,_,3,2,0,_,2,3,4,_,_,_,6,_,5,4,5,_,3,2,1,_,2,1,0,_,_,_,7,_,6,5,4,_,5,6,4,_,3,2,3,_,_,_,2,3,4,_,3,2,1,_,2,_,1,_,0,_,_,_],
   night:[7,_,_,_,6,_,5,_,4,_,_,_,_,_,_,_,5,_,_,_,4,_,3,_,2,_,_,_,_,_,_,_,3,_,4,_,2,_,_,_,1,_,2,_,0,_,_,_],
   title:[0,_,_,2,3,_,2,1,0,_,_,_,4,_,_,_,5,_,4,_,3,2,1,_,2,_,_,_,_,_,_,_,7,_,_,6,5,_,4,_,5,_,3,_,2,_,1,_,0,_,_,_,_,_,_,_],
   l0:[0,2,3,_,2,_,0,_,4,_,3,2,3,_,_,_,5,_,4,3,2,_,3,_,1,_,0,_,_,_,_,_,7,_,5,_,4,5,4,_,3,_,2,3,2,_,1,_,0,_,_,2,1,_,0,_],
   l1:[2,_,_,_,1,_,_,3,_,_,2,_,0,_,_,_,5,_,_,4,_,_,3,_,4,_,_,_,_,_,1,_,2,_,_,_,0,_,_,_],
   l2:[0,_,0,3,_,0,4,_,0,_,3,_,2,_,1,_,0,_,0,3,_,0,5,_,4,_,3,_,1,_,2,_,7,_,6,_,4,_,3,4,_,3,1,_,0,_,_,_],
   l3:[0,1,0,_,4,_,3,_,0,1,0,_,5,_,4,3,7,_,6,_,4,_,3,1,0,_,_,_,0,_,1,_],
   boss:[0,_,1,0,3,_,1,_,0,_,1,3,4,_,3,1,5,_,4,3,4,_,3,1,0,1,3,1,0,_,_,_]};
  const DR={camp:'D..t..t.D.t.t.t.',night:'D.......t.......',title:'D.......D...t...',l0:'D.t.D.tt',l1:'D..t....D.t..t..',l2:'D.tD.tD.t.',l3:'D.tDt.D.tt',boss:'D.tDD.tt'};
  function init(){if(A)return;try{A=new(window.AudioContext||window.webkitAudioContext)()}catch(e){return}out=A.createGain();out.gain.value=on?.8:0;const c=A.createDynamicsCompressor();c.threshold.value=-16;c.ratio.value=5;out.connect(c);c.connect(A.destination);mus=A.createGain();mus.gain.value=mv?.5:0;mus.connect(out);fxg=A.createGain();fxg.gain.value=.9;fxg.connect(out);
    noise=A.createBuffer(1,A.sampleRate,A.sampleRate);const d=noise.getChannelData(0);for(let i=0;i<d.length;i++)d[i]=Math.random()*2-1;
    rev=A.createConvolver();const L=A.sampleRate*1.6|0,b=A.createBuffer(2,L,A.sampleRate);for(let q=0;q<2;q++){const e=b.getChannelData(q);for(let i=0;i<L;i++)e[i]=(Math.random()*2-1)*Math.pow(1-i/L,3.2)}rev.buffer=b;const g=A.createGain();g.gain.value=.28;rev.connect(g);g.connect(out);mus.connect(rev);next=A.currentTime+.1;if(!tm)tm=setInterval(tick,60)}
  /** A plucked string, kept once made. */
  function pluck(n){if(pl[n])return pl[n];const f=HZ(n),sr=A.sampleRate,N=Math.round(sr/f),L=sr*1.5|0,b=A.createBuffer(1,L,sr),d=b.getChannelData(0),r=new Float32Array(N);let p=0;for(let i=0;i<N;i++){p+=(Math.random()*2-1-p)*.62;r[i]=p}let k=0,l=0;for(let i=0;i<L;i++){const v=r[k],w=r[(k+1)%N];d[i]=v*Math.min(1,(L-i)/2000);r[k]=(v*.52+w*.48)*.9965;k=(k+1)%N;l=v}return pl[n]=b}
  const string=(n,t0,v)=>{const s=A.createBufferSource(),g=A.createGain();s.buffer=pluck(n);g.gain.value=v;s.connect(g);g.connect(mus);s.start(t0)};
  function env(g,t0,a,d,v){g.gain.setValueAtTime(.0001,t0);g.gain.linearRampToValueAtTime(v,t0+a);g.gain.exponentialRampToValueAtTime(.0001,t0+a+d)}
  function osc(ty,f0,f1,t0,d,v,to,a){const o=A.createOscillator(),g=A.createGain();o.type=ty;o.frequency.setValueAtTime(f0,t0);if(f1!==f0)o.frequency.exponentialRampToValueAtTime(Math.max(20,f1),t0+d);env(g,t0,a||.004,d,v);o.connect(g);g.connect(to||fxg);o.start(t0);o.stop(t0+d+.1)}
  function nz(t0,d,v,f,q,ty,to,f1){const s=A.createBufferSource(),b=A.createBiquadFilter(),g=A.createGain();s.buffer=noise;s.loop=true;b.type=ty||'bandpass';b.frequency.setValueAtTime(f,t0);if(f1)b.frequency.exponentialRampToValueAtTime(f1,t0+d);b.Q.value=q||1;env(g,t0,.003,d,v);s.connect(b);b.connect(g);g.connect(to||fxg);s.start(t0,Math.random()*.8);s.stop(t0+d+.1)}
  const bell=(t0,f,v,to)=>{for(const[m,k,d]of[[1,1,1.8],[2.02,.6,1.2],[2.74,.45,.9],[4.1,.25,.5],[5.4,.16,.3]])osc('sine',f*m,f*m,t0,d,v*k,to,.002)};
  function reed(n,t0,d,v){const o=A.createOscillator(),g=A.createGain(),l=A.createOscillator(),lg=A.createGain();o.type='triangle';o.frequency.value=HZ(n);l.frequency.value=5;lg.gain.value=HZ(n)*.012;l.connect(lg);lg.connect(o.frequency);g.gain.setValueAtTime(.0001,t0);g.gain.linearRampToValueAtTime(v,t0+.07);g.gain.setValueAtTime(v,t0+d*.7);g.gain.linearRampToValueAtTime(.0001,t0+d);o.connect(g);g.connect(mus);o.start(t0);l.start(t0);o.stop(t0+d+.05);l.stop(t0+d+.05);nz(t0,d*.8,v*.18,HZ(n)*2,6,'bandpass',mus)}
  const deg=(sc,k)=>sc[(k%7+7)%7]+12*Math.floor(k/7);
  function tick(){if(!A||!mode||document.hidden||A.state!=='running'||!on){if(A)next=Math.max(next,A.currentTime+.05);return}const M=ML[mode],sc=SC[mode],tp=TP[mode],dr=DR[mode];while(next<A.currentTime+.18){const n=M[step%M.length],rep=Math.floor(step/M.length),q=mode==='night'||mode==='title';
      if(n!==null&&(rep%4!==3||step%3)){const k=deg(sc,n);if((rep&1)&&!q&&mode!=='l2')reed(k+12,next,tp*1.8,.05);else string(k+(mode==='l1'?0:12),next,q?.32:.3);if(inten>.5&&step%4===0)string(k,next,.22)}
      if(step%8===0)string(deg(sc,[0,0,3,4][(step>>3)%4])-(step%16?0:12),next,.34);else if(mode!=='night'&&step%8===4)string(deg(sc,4)-12,next,.14);
      const c=dr[step%dr.length];if(c==='D'){osc('sine',mode==='boss'?105:88,38,next,.24,q?.3:.55,mus);nz(next,.05,.1,300,1,'lowpass',mus)}else if(c==='t')nz(next,.045,(q?.05:.1)+inten*.05,mode==='l2'?3200:1900,2.2,'bandpass',mus);
      if(step%32===0&&(mode==='title'||mode==='l3'||mode==='night'))bell(next,HZ(-12),.05,mus);step++;next+=tp*(step&1?1.04:.96)}}
  const J=()=>A&&on&&A.state==='running';const r=(a,b)=>a+Math.random()*(b-a);
  const fx={
    step(){nz(A.currentTime,.05,.035,r(500,900),1)},swing(){nz(A.currentTime,.13,.24,r(1500,2300),.9,'bandpass',0,500)},snip(){const n=A.currentTime;nz(n,.05,.2,5200,3);nz(n+.045,.05,.24,3800,3)},heavy(){nz(A.currentTime,.26,.3,900,.8,'bandpass',0,160)},
    hit(){const n=A.currentTime;nz(n,.07,.42,r(1700,2600),.8);osc('triangle',r(190,240),70,n,.11,.34)},hurt(){const n=A.currentTime;osc('sawtooth',300,90,n,.24,.24);nz(n,.12,.4,700,.7)},rip(){const n=A.currentTime;nz(n,.26,.34,3400,.9,'bandpass',0,900);nz(n+.04,.18,.2,5600,1)},
    dodge(){nz(A.currentTime,.2,.2,700,.8,'bandpass',0,2600)},pick(){const n=A.currentTime;osc('triangle',r(620,700),940,n,.08,.12)},heart(){const n=A.currentTime;osc('sine',520,520,n,.12,.18);osc('sine',780,780,n+.08,.2,.18)},
    card(){const n=A.currentTime;nz(n,.09,.24,2600,1.4);nz(n+.07,.1,.16,1800,1.2);osc('sine',392,392,n+.09,.5,.12);osc('sine',587,587,n+.17,.6,.1)},curse(){const n=A.currentTime;osc('sawtooth',110,330,n,.24,.13);nz(n,.28,.22,600,2,'bandpass',0,2600)},
    boom(){const n=A.currentTime;osc('sine',130,32,n,.46,.6);nz(n,.32,.4,420,.6,'lowpass')},shot(){osc('square',r(420,520),190,A.currentTime,.1,.06)},warn(){osc('triangle',660,640,A.currentTime,.12,.09)},
    bell(v){bell(A.currentTime,196,v||.2)},bigbell(){bell(A.currentTime,98,.3);osc('sine',49,49,A.currentTime,2.2,.24)},tap(){nz(A.currentTime,.03,.14,2100,2)},page(){nz(A.currentTime,.14,.14,1900,.8,'bandpass',0,3400)},bad(){osc('triangle',190,140,A.currentTime,.22,.18)},
    chop(){const n=A.currentTime;nz(n,.05,.4,900,1.4);osc('triangle',170,90,n,.08,.3)},mine(){const n=A.currentTime;osc('square',r(1500,1700),1300,n,.05,.07);nz(n,.05,.26,3200,3)},build(){const n=A.currentTime;for(let i=0;i<3;i++){nz(n+i*.1,.05,.3,800+i*250,1.4)}bell(n+.32,392,.08)},eat(){nz(A.currentTime,.05,.12,1100,2)},pop(){osc('sine',r(300,380),620,A.currentTime,.09,.16)},
    win(){const n=A.currentTime;[0,4,7,12].forEach((k,i)=>osc('triangle',HZ(k+12),HZ(k+12),n+i*.11,.5,.14));bell(n+.4,294,.12)},lose(){const n=A.currentTime;[7,5,1,0].forEach((k,i)=>osc('triangle',HZ(k),HZ(k),n+i*.2,.5,.16))},
    say(id){const n=A.currentTime,b=170+((id*53)%11)*24,c=3+(id%3);for(let i=0;i<c;i++){const f=b*r(.9,1.25);osc('sawtooth',f,f*r(.8,1.2),n+i*.085,.07,.05);osc('sine',f*r(3,5),f*3,n+i*.085,.06,.05)}},boss(){const n=A.currentTime;osc('sawtooth',70,48,n,.9,.2);osc('sawtooth',73,46,n,.9,.18);nz(n,.8,.18,300,.8)}};
  const last={};
  return{init,play(n,v){if(!J())return;const w=A.currentTime;if(last[n]&&w-last[n]<.035)return;last[n]=w;try{fx[n](v)}catch(e){}},music(m,i){if(m!==mode){mode=m;step=0;if(A)next=A.currentTime+.15}inten=i||0},setMusic(v){mv=v;if(A)mus.gain.setTargetAtTime(v?.5:0,A.currentTime,.05)},set(v){on=v;if(A)out.gain.setTargetAtTime(v?.8:0,A.currentTime,.03)},get on(){return on},hush(h){if(!A)return;h?A.suspend():A.resume()},get mode(){return mode}}
})();
