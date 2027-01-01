/* Crumbs: its sounds, all made on the spot; a few soft plucked notes now and then, never a loop. */
'use strict';
const Snd=(()=>{let A=null,out=null,hush=null,next=0,run=0,last=0;const N=[0,3,5,7,10,12,15];
  const wake=()=>{if(A){if(A.state==='suspended')A.resume();return}const C=window.AudioContext||window.webkitAudioContext;if(!C)return;try{A=new C();out=A.createGain();out.gain.value=.5;out.connect(A.destination);hush=A.createBuffer(1,A.sampleRate*.5,A.sampleRate);const d=hush.getChannelData(0);for(let i=0;i<d.length;i++)d[i]=Math.random()*2-1}catch(e){A=null}};
  const ok=()=>A&&A.state==='running'&&S&&S.sound;
  const tone=(f,l,v=.2,w='triangle',to=f,at=0)=>{if(!ok())return;const T=A.currentTime+at,o=A.createOscillator(),g=A.createGain();o.type=w;o.frequency.setValueAtTime(f,T);o.frequency.exponentialRampToValueAtTime(Math.max(20,to),T+l);g.gain.setValueAtTime(0,T);g.gain.linearRampToValueAtTime(v,T+.006);g.gain.exponentialRampToValueAtTime(.0008,T+l);o.connect(g).connect(out);o.start(T);o.stop(T+l+.02)};
  const noise=(f,l,v=.2,q=1,kind='bandpass')=>{if(!ok())return;const T=A.currentTime,o=A.createBufferSource(),b=A.createBiquadFilter(),g=A.createGain();o.buffer=hush;b.type=kind;b.frequency.value=f*(.9+Math.random()*.2);b.Q.value=q;g.gain.setValueAtTime(v,T);g.gain.exponentialRampToValueAtTime(.0008,T+l);o.connect(b).connect(g).connect(out);o.start(T,Math.random()*.2);o.stop(T+l)};
  const P=()=>.93+Math.random()*.14;
  return{wake,rest(){if(A&&A.state==='running')A.suspend()},
    hit(k){const p=P();if(k==='wood'){noise(700,.07,.5,1.5);tone(190*p,.09,.35,'triangle',90)}else if(k==='rock'){noise(2600,.05,.35,2);tone(520*p,.06,.18,'square',300)}else if(k==='ice'){noise(5200,.06,.25,3);tone(1500*p,.12,.14,'sine',1100)}else if(k==='sand')noise(1400,.11,.4,.6);else noise(3000,.09,.3,.7)},
    crack(k){const p=P();noise(k==='rock'?900:k==='ice'?3800:500,.22,.6,.7);tone((k==='ice'?900:150)*p,.22,.35,'triangle',60)},
    pick(){const n=A?A.currentTime:0;run=n-last<.5?Math.min(run+1,13):0;last=n;const s=N[run%7]+12*(run/7|0);tone(520*2**(s/12),.1,.13,'sine');tone(1040*2**(s/12),.07,.05,'sine')},
    step(){noise(900,.03,.06,.8)},tap(){tone(420,.05,.14,'square',520)},no(){tone(170,.13,.2,'square',110)},eat(){noise(1200,.06,.3);tone(300,.14,.2,'triangle',520,.05)},
    made(){tone(660,.1,.16,'triangle');tone(990,.16,.14,'triangle',990,.08)},coin(){tone(1180,.06,.1,'square');tone(1570,.18,.09,'square',1570,.05)},
    build(){noise(400,.16,.6,.7);for(let i=0;i<3;i++)tone(300+i*110,.14,.18,'triangle',300+i*110,i*.07)},level(){[0,4,7,12].forEach((n,i)=>tone(392*2**(n/12),.28,.17,'triangle',392*2**(n/12),i*.09))},aim(){[0,7].forEach((n,i)=>tone(587*2**(n/12),.25,.15,'triangle',587*2**(n/12),i*.1))},
    rise(){noise(220,1.800,.7,.5,'lowpass');tone(60,1.600,.5,'sine',130);[0,5,9,12,17].forEach((n,i)=>tone(262*2**(n/12),.6,.13,'triangle',262*2**(n/12),1+i*.12))},
    drift(now){if(!ok()||!S.music||now<next)return;next=now+1.800+Math.random()*3.500;const b=N[Math.random()*7|0],f=220*2**(b/12);tone(f,2.400,.07,'sine');if(Math.random()<.5)tone(f*1.500,2.200,.045,'sine',f*1.500,.28);if(Math.random()<.3)tone(f*2,1.800,.035,'triangle',f*2,.56)}}})();
