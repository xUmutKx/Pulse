'use strict';
// all sound is made here: blows, voices of iron, and a slow drum and kopuz under it
const Snd={ac:null,out:null,sfx:null,mus:null,nb:null,on:true,music:true,key:0,step:0,next:0,heat:0,last:{},
 wake(){try{if(!this.ac){const A=window.AudioContext||window.webkitAudioContext;if(!A)return;const a=this.ac=new A();this.out=a.createDynamicsCompressor();this.out.connect(a.destination);this.sfx=a.createGain();this.sfx.gain.value=.55;this.sfx.connect(this.out);this.mus=a.createGain();this.mus.gain.value=.3;this.mus.connect(this.out);
   const b=this.nb=a.createBuffer(1,a.sampleRate,a.sampleRate),d=b.getChannelData(0);for(let i=0;i<d.length;i++)d[i]=Math.random()*2-1;this.next=a.currentTime+.1;setInterval(()=>this.tick(),90)}
  if(this.ac.state==='suspended'&&!document.hidden)this.ac.resume()}catch(e){}},
 tone(f,d,type='sine',vol=.3,f2,at=0,bus){const a=this.ac;if(!a)return;const t0=at||a.currentTime,o=a.createOscillator(),g=a.createGain();o.type=type;o.frequency.setValueAtTime(f,t0);if(f2)o.frequency.exponentialRampToValueAtTime(max(20,f2),t0+d);g.gain.setValueAtTime(.0001,t0);g.gain.exponentialRampToValueAtTime(vol,t0+.008);g.gain.exponentialRampToValueAtTime(.0001,t0+d);o.connect(g);g.connect(bus||this.sfx);o.start(t0);o.stop(t0+d+.02)},
 noise(d,f,vol=.3,type='bandpass',f2,at=0,bus,q=1){const a=this.ac;if(!a)return;const t0=at||a.currentTime,s=a.createBufferSource(),fl=a.createBiquadFilter(),g=a.createGain();s.buffer=this.nb;fl.type=type;fl.Q.value=q;fl.frequency.setValueAtTime(f,t0);if(f2)fl.frequency.exponentialRampToValueAtTime(max(30,f2),t0+d);g.gain.setValueAtTime(vol,t0);g.gain.exponentialRampToValueAtTime(.0001,t0+d);s.connect(fl);fl.connect(g);g.connect(bus||this.sfx);s.start(t0,Math.random()*.4,d+.02)},
 play(n){if(!this.on||!this.ac||this.ac.state!=='running')return;const now=this.ac.currentTime;if(now-(this.last[n]||0)<.035)return;this.last[n]=now;
  switch(n){
   case'swing':this.noise(.13,900,.22,'bandpass',2600);break;
   case'heavy':this.noise(.22,300,.3,'bandpass',1400);break;
   case'hit':this.noise(.09,1800,.35,'bandpass',500);this.tone(150,.09,'square',.12,60);break;
   case'crit':this.noise(.14,3200,.4,'bandpass',600);this.tone(880,.16,'triangle',.18,220);break;
   case'hurt':this.tone(220,.25,'sawtooth',.25,70);this.noise(.2,500,.3,'lowpass',120);break;
   case'die':this.noise(.3,900,.3,'lowpass',90);this.tone(190,.3,'triangle',.2,45);break;
   case'dash':this.noise(.18,500,.3,'bandpass',3000);break;
   case'bow':this.tone(320,.12,'triangle',.2,120);this.noise(.1,4000,.15,'highpass');break;
   case'drum':this.tone(120,.35,'sine',.6,48);this.noise(.08,700,.2);break;
   case'slam':this.tone(90,.5,'sine',.7,30);this.noise(.4,400,.45,'lowpass',60);break;
   case'cast':this.tone(520,.22,'sine',.22,1250);break;
   case'zap':this.noise(.16,5000,.35,'highpass');this.tone(1600,.12,'square',.08,200);break;
   case'fire':this.noise(.35,600,.25,'lowpass',200);break;
   case'nara':this.tone(110,.9,'sawtooth',.3,330);this.noise(.8,300,.4,'bandpass',2200);this.tone(165,.9,'sawtooth',.2,495);break;
   case'coin':this.tone(988,.08,'square',.1);this.tone(1319,.14,'square',.1,0,now+.07);break;
   case'gift':[523,659,784,1047].forEach((f,i)=>this.tone(f,.5,'triangle',.18,0,now+i*.09));break;
   case'heal':[440,554,659].forEach((f,i)=>this.tone(f,.4,'sine',.2,0,now+i*.07));break;
   case'door':this.noise(.6,200,.4,'lowpass',80);this.tone(70,.6,'sine',.4,45);break;
   case'warn':this.tone(660,.1,'triangle',.08,520);break;
   case'ui':this.tone(740,.05,'triangle',.12);break;
   case'talk':this.tone(rnd(300,420),.05,'triangle',.07);break;
   case'no':this.tone(180,.15,'square',.1,120);break;
   case'roar':this.tone(80,.9,'sawtooth',.35,40);this.noise(.9,250,.4,'lowpass',80);break;
  }},
 // eight step bars in a low hijaz-like mode; heat brings the drum in for fights
 tick(){const a=this.ac;if(!a||a.state!=='running')return;if(!this.music){this.next=a.currentTime+.1;return}const SC=[0,1,4,5,7,8,11,12],base=[98,87.3,110,82.4,98,110][this.key]||98,dt=this.heat?.21:.33;
  while(this.next<a.currentTime+.3){const s=this.step++,t0=this.next,b=s%16,bar=flr(s/16)%4;
   if(b===0){this.tone(base/2,dt*16,'sawtooth',.035,0,t0,this.mus);this.tone(base/2*1.5,dt*16,'sine',.06,0,t0,this.mus)}
   const R=rng(this.key*97+bar*13+b);if(b%2===0?R()<.62:R()<.2){const n=SC[flr(R()*SC.length)],f=base*2*Math.pow(2,n/12);this.tone(f,dt*2.4,'triangle',.11,f*.995,t0,this.mus);this.tone(f*2.003,dt*.9,'sine',.04,0,t0,this.mus)}
   if(this.heat){if(b===0||b===6||b===8)this.tone(100,.22,'sine',.5,45,t0,this.mus);if(b===4||b===12||b===14)this.noise(.07,1800,.16,'bandpass',0,t0,this.mus);if(b%2)this.noise(.03,6000,.05,'highpass',0,t0,this.mus)}
   else if(b===0||b===10)this.tone(75,.3,'sine',.18,40,t0,this.mus);
   this.next+=dt}}};
document.addEventListener('visibilitychange',()=>{const a=Snd.ac;if(!a)return;document.hidden?a.suspend():a.resume()});
