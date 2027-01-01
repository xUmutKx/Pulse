'use strict';
/* Left Burning: every sound is made here, nothing is recorded. Crickets are the thing to listen for: when they stop, it is near and it is not at a lamp. */
const Snd=(()=>{let A=null,out,noise,wind,hum,humP,wing,wingP,wingA,wingF,low,lowG,breath,brF,vol=.8,cr=1,nextC=0,nextH=0,nextB=0;
  const now=()=>A.currentTime,to=(p,v,t=.15)=>p.setTargetAtTime(v,now(),t);
  const osc=(type,f,g,to2)=>{const o=A.createOscillator(),k=A.createGain();o.type=type;o.frequency.value=f;k.gain.value=g;o.connect(k).connect(to2);o.start();return[o,k]};
  const nz=(type,f,q,g,to2)=>{const s=A.createBufferSource(),b=A.createBiquadFilter(),k=A.createGain();s.buffer=noise;s.loop=true;b.type=type;b.frequency.value=f;b.Q.value=q;k.gain.value=g;s.connect(b).connect(k).connect(to2);s.start(0,Math.random()*2);return[b,k]};
  const pan=to2=>{if(A.createStereoPanner){const p=A.createStereoPanner();p.connect(to2);return p}const g=A.createGain();g.pan={setTargetAtTime(){},value:0};g.connect(to2);return g};
  /* one short thing: noise or a tone that dies away */
  const hit=(f,q,g,len,type='bandpass',px=0,at=0)=>{if(!A)return;const s=A.createBufferSource(),b=A.createBiquadFilter(),k=A.createGain(),p=pan(out),t=now()+at;s.buffer=noise;b.type=type;b.frequency.value=f;b.Q.value=q;k.gain.setValueAtTime(0,t);k.gain.linearRampToValueAtTime(g,t+.006);k.gain.exponentialRampToValueAtTime(.0001,t+len);p.pan.value=px;s.connect(b).connect(k).connect(p);s.start(t,Math.random()*2);s.stop(t+len+.05)};
  const tone=(f,g,len,type='sine',px=0,at=0,f2=0)=>{if(!A)return;const o=A.createOscillator(),k=A.createGain(),p=pan(out),t=now()+at;o.type=type;o.frequency.setValueAtTime(f,t);if(f2)o.frequency.exponentialRampToValueAtTime(f2,t+len);k.gain.setValueAtTime(0,t);k.gain.linearRampToValueAtTime(g,t+Math.min(.02,len*.2));k.gain.exponentialRampToValueAtTime(.0001,t+len);p.pan.value=px;o.connect(k).connect(p);o.start(t);o.stop(t+len+.05)};
  return{get on(){return!!A},
    wake(){if(A){if(A.state==='suspended')A.resume();return}const C=window.AudioContext||window.webkitAudioContext;if(!C)return;try{A=new C()}catch(e){return}
      const cmp=A.createDynamicsCompressor();cmp.connect(A.destination);out=A.createGain();out.gain.value=vol;out.connect(cmp);noise=A.createBuffer(1,A.sampleRate*3,A.sampleRate);const d=noise.getChannelData(0);for(let i=0;i<d.length;i++)d[i]=Math.random()*2-1;
      wind=nz('lowpass',330,.4,.05,out);humP=pan(out);hum=A.createGain();hum.gain.value=0;const lp=A.createBiquadFilter();lp.type='lowpass';lp.frequency.value=900;lp.connect(hum);hum.connect(humP);osc('sawtooth',100,.3,lp);osc('square',200.7,.12,lp);osc('sine',50,.5,lp);
      wingP=pan(out);wing=A.createGain();wing.gain.value=0;wing.connect(wingP);wingA=A.createGain();wingA.gain.value=.5;wingA.connect(wing);nz('bandpass',210,.9,1.6,wingA);nz('highpass',2600,.5,.10,wingA);wingF=osc('sine',15,.5,wingA.gain)[0];
      lowG=A.createGain();lowG.gain.value=0;low=A.createBiquadFilter();low.type='lowpass';low.frequency.value=130;low.connect(lowG);lowG.connect(out);osc('sawtooth',41.2,.5,low);osc('sawtooth',43.7,.5,low);osc('sine',61.9,.5,low);
      [brF,breath]=nz('bandpass',900,1.2,0,out)},
    sleep(){if(A&&A.state==='running')A.suspend()},vol(v){vol=v;if(A)to(out.gain,v,.05)},
    /** S: {hum,humX,wing,wingX,beat,near 0..1,off 0..5,quiet,heart 0..1,tired 0..1,t} */
    frame(S){if(!A)return;const n=now();to(wind[1].gain,.035+.03*Math.sin(S.t*.21)**2+.02*Math.sin(S.t*.047)**2,.6);to(wind[0].frequency,250+190*Math.sin(S.t*.13)**2,.8);to(hum.gain,S.hum*.11);to(humP.pan,S.humX);to(wing.gain,S.wing*.6,.08);to(wingP.pan,S.wingX,.05);to(wingF.frequency,S.beat,.2);to(lowG.gain,.012+S.off*.011+S.near*.16,.5);to(low.frequency,90+S.near*240,.4);to(breath.gain,S.tired*.045*(.5+.5*Math.sin(S.t*7.5)),.05);to(brF.frequency,820+260*Math.sin(S.t*7.5),.05);
      cr+=((S.quiet?0:1)-cr)*(S.quiet?.12:.006);if(n>nextC&&cr>.12){nextC=n+.35+Math.random()*1.5;const px=Math.random()*1.7-.85,f=3900+Math.random()*700,g=.012*cr*(.4+Math.random());for(let k=0;k<4;k++)tone(f,g,.035,'triangle',px,k*.055)}
      if(S.heart>.05&&n>nextH){const e=1.05-.55*S.heart;nextH=n+e;tone(58,.5*S.heart,.16,'sine',0,0,38);tone(52,.32*S.heart,.17,'sine',0,.2*e+.06,34)}
      if(n>nextB){nextB=n+9+Math.random()*16;const px=Math.random()*1.6-.8;Math.random()<.5?hit(1400,5,.05,.05,'bandpass',px):tone(330+Math.random()*50,.018,.9,'sine',px,0,250)}},
    step(run,wood){if(!A)return;const g=run?.16:.07;if(wood){hit(260,2.5,g*1.5,.09);tone(95,g*.8,.08,'sine',0,0,60)}else{hit(900+Math.random()*700,.8,g,.1);hit(3400,.7,g*.5,.13,'bandpass',0,.03)}},
    click(){hit(2400,3,.25,.03);hit(900,4,.16,.04,'bandpass',0,.03)},
    zap(p){hit(3000+p*1800,6,.05+.05*p,.05);if(Math.random()<.3)tone(100,.06,.07,'square')},
    clunk(){hit(420,2,.7,.16);tone(72,.6,.5,'sine',0,0,36);tone(200,.1,1.1,'sawtooth',0,.05,46);hit(5200,2,.07,.5,'highpass',0,.06)},
    sting(){for(const[f,a]of[[233,0],[247,.02],[349,.05],[370,.05],[523,.09],[554,.1]])tone(f,.06,2.1,'sawtooth',(a*9)-.5,a,f*.93);hit(300,.6,.35,.7)},
    take(){for(let i=0;i<14;i++)hit(260+i*35,.8,.5,.13,'bandpass',Math.sin(i*2)*.6,i*.075);tone(880,.12,1.3,'sawtooth',0,0,110);tone(932,.1,1.4,'sawtooth',0,.05,98)},
    radio(){hit(1900,1.5,.07,.16);hit(1300,2,.05,.1,'bandpass',0,.14);tone(1180,.03,.07,'square',0,.02)},door(){hit(220,1.5,.6,.2);tone(64,.5,.25,'sine',0,0,40)}}})();
