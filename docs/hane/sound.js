/* Hane: small sounds, all made here: steps, a pan, water, a record, and a knock when something is done. */
'use strict';
const Snd=(()=>{let A=null,out,nz,loop=null,lk='',on=Store.get(KEY+'.snd',1),nt=0,ni=0;
  const wake=()=>{if(!on)return;if(!A){const C=window.AudioContext||window.webkitAudioContext;if(!C)return;A=new C;out=A.createGain();out.gain.value=.5;out.connect(A.destination);nz=A.createBuffer(1,A.sampleRate*2,A.sampleRate);const d=nz.getChannelData(0);for(let i=0;i<d.length;i++)d[i]=Math.random()*2-1}if(A.state==='suspended')A.resume()};
  const tone=(f,l=.14,v=.12,w='sine',at=0,to)=>{if(!A||!on)return;const o=A.createOscillator(),g=A.createGain(),q=A.currentTime+at;o.type=w;o.frequency.setValueAtTime(f,q);if(to)o.frequency.exponentialRampToValueAtTime(to,q+l);g.gain.setValueAtTime(0,q);g.gain.linearRampToValueAtTime(v,q+.008);g.gain.exponentialRampToValueAtTime(.0004,q+l);o.connect(g).connect(out);o.start(q);o.stop(q+l+.02)};
  const puff=(f,l,v,at=0)=>{if(!A||!on)return;const s=A.createBufferSource(),b=A.createBiquadFilter(),g=A.createGain(),q=A.currentTime+at;s.buffer=nz;b.type='bandpass';b.frequency.value=f;g.gain.setValueAtTime(v,q);g.gain.exponentialRampToValueAtTime(.0004,q+l);s.connect(b).connect(g).connect(out);s.start(q,Math.random());s.stop(q+l+.02)};
  const hush=()=>{if(loop){try{loop.g.gain.linearRampToValueAtTime(0,A.currentTime+.2);loop.s.stop(A.currentTime+.25)}catch(e){}loop=null}lk=''};
  /* a little waltz for the record player */
  const TUNE=[0,7,4,0,9,7,2,5,9,4,2,0,-3,0,4,7,5,4,2,7,11,12,7,4];
  return{wake,tone,puff,get on(){return!!on},flip(){on=on?0:1;Store.put(KEY+'.snd',on);if(!on){if(A)A.suspend()}else wake();return on},
    tap(){tone(620,.06,.06,'triangle')},ok(){tone(523,.16,.1,'triangle');tone(784,.24,.09,'triangle',.09)},wish(){[523,659,784,1047].forEach((f,i)=>tone(f,.34,.09,'triangle',i*.1))},coin(){tone(988,.1,.07,'square');tone(1319,.2,.06,'square',.07)},no(){tone(220,.18,.1,'triangle',0,160)},
    step(i){puff(i?900:760,.05,.1)},
    /** what goes on and on: rain, pan, record, or nothing */
    keep(k){if(!A||!on)k='';if(k==='note'){if(lk!=='note'){hush();lk='note';nt=0}if(A.currentTime>nt){const f=196*Math.pow(2,TUNE[ni%TUNE.length]/12);tone(f*2,.5,.06,'triangle');if(ni%3===0)tone(f/2,.55,.08,'sine');else puff(5200,.04,.02);ni++;nt=A.currentTime+.27}return}if(k===lk)return;hush();lk=k;if(!k||k==='talk')return;const s=A.createBufferSource(),b=A.createBiquadFilter(),g=A.createGain();s.buffer=nz;s.loop=true;b.type=k==='rain'?'lowpass':'highpass';b.frequency.value=k==='rain'?1900:4200;g.gain.value=k==='rain'?.07:k==='steam'?.028:.02;s.connect(b).connect(g).connect(out);s.start();loop={s,g}},
    sleep(v){if(A){v?A.suspend():on&&A.resume()}}}})();
