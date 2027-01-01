'use strict';
/* The house band: a plucked bass, a soft reed and a music box. One written tune (A A B A) per country, each in its own scale, pace and swing, with the box changing its figure every time round. */
let tune=1;try{tune=+(localStorage.getItem('buyurun.tune')??1)}catch(e){}
const BAND={at:0,i:0,bus:null,
  // [beats a minute, key, scale, melody A, melody B, chords A, chords B]; melodies: degree or -, eight to a bar
  set:{town:[104,60,[0,2,4,5,7,9,11],'4-5-42-1 2-3-1--- 4-5-42-5 7-6-4---','7-7-6-4- 5-5-4-2- 3-4-5-6- 5---4---',[0,3,0,4],[5,3,1,4]],
    port:[92,57,[0,2,3,5,7,9,10],'0-2-4--- 5-4-2--- 0-2-4-7- 6-5-4---','7--6-4-- 5--4-2-- 3-4-5-3- 4-------',[0,3,0,6],[3,0,1,4]],
    snow:[80,62,[0,2,4,6,7,9,11],'2---4--- 6---4--- 5--4-2-- 1-------','7---6--- 4---2--- 3-4-5-6- 4-------',[0,1,0,4],[5,1,3,4]],
    film:[120,58,[0,2,4,5,7,9,10],'0-44-5-4 2-44---- 0-44-5-7 6-5-4---','7-6-75-- 6-5-64-- 5-4-53-- 2-3-4---',[0,0,3,4],[5,1,3,4]],
    mine:[96,55,[0,2,3,5,7,8,10],'0-0-4-3- 2-2-4--- 0-0-4-5- 4-3-2---','7-7-5-4- 5-5-4-2- 3-3-4-5- 4---0---',[0,0,5,4],[3,0,5,4]],
    fest:[126,59,[0,2,4,5,7,9,10],'0-2-4-7- 7-6-4--- 0-2-4-7- 9-7-6---','7-77-6-4 5-55-4-2 3-4-5-6- 7---7---',[0,6,3,0],[3,0,6,4]],
    isle:[88,64,[0,2,4,5,7,9,11],'4--5-4-2 1--2-1-- 4--5-7-5 4---2---','7--9-7-5 4--5-4-- 2-3-4-5- 4---1---',[0,4,3,0],[3,0,1,4]],
    sand:[98,62,[0,1,4,5,7,8,10],'4-54-3-2 3---2-1- 4-54-3-2 1-2-0---','7--65-4- 5--43-2- 3-4-5-4- 3-2-1---',[0,1,0,0],[3,0,1,0]]}};
const play=(f,at,d,v,ty,a=.006)=>{const o=ac.createOscillator(),g=ac.createGain();o.type=ty;o.frequency.value=f;g.gain.setValueAtTime(0,at);g.gain.linearRampToValueAtTime(v,at+a);g.gain.exponentialRampToValueAtTime(.0006,at+d);o.connect(g).connect(BAND.bus);o.start(at);o.stop(at+d+.02)};
/** Writes the next notes a little ahead of time; called by the loop. */
function band(){if(!tune||!sound||mode!=='play'||!ac||ac.state!=='running'||document.hidden){BAND.at=0;return}const b=BAND;if(!b.bus){b.bus=ac.createGain();b.bus.gain.value=.5;const f=ac.createBiquadFilter();f.type='lowpass';f.frequency.value=3400;b.bus.connect(f).connect(ac.destination)}
  const[bpm,key,sc,A,B_,ca,cb]=b.set[reg]||b.set.town,e=30/bpm,hz=(d,o=0)=>440*2**((key+o+sc[((d%7)+7)%7]+12*Math.floor(d/7)-69)/12);if(!b.at||b.at<ac.currentTime-.3){b.at=ac.currentTime+.1}
  while(b.at<ac.currentTime+.35){const n=b.i%128,part=n>>5,bar=(n>>3)&3,s=n&7,mid=part===2,ch=(mid?cb:ca)[bar],round=b.i>>7,sw=s&1?e*.12:0,at=b.at+sw,m=(mid?B_:A).split(' ')[bar][s];
    if(s===0||s===4)play(hz(ch+(s?4:0),-24),at,.42,.16,'triangle');if(s===2||s===6)for(const k of[0,2,4])play(hz(ch+k,-12),at,.11,.028,'triangle');
    if(m!=='-'&&(round%3!==2||mid)){const d=+m;play(hz(d),at,e*2.6,.05,'sine',.03);play(hz(d)*2,at,e*1.4,.012,'sine',.03)}
    const fig=[[0,2,4,7,4,2,4,2],[7,4,2,4,7,4,9,4],[0,4,2,4,7,4,2,4]][round%3];if(round%3===2||mid||(s+bar)%3===0)play(hz(ch+fig[s],12),at,.5,.016,'sine',.002);b.at+=e;b.i++}}
