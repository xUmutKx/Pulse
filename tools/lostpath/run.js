/* ---------- EVLERİN İÇİ: her ziyaret başka olaylar, üst katta anı, kovalamaca ---------- */
let inK=-1,inF=0,evs=[],chase=null,carry=null,chF=null,hevT=0;
const HN=[['The Long Table','Uzun Sofra'],['The Nursery House','Ninni Evi'],['The House with a Forest','Ormanlı Ev'],['The Portraits','Portreler'],['The Tailor\'s House','Terzinin Evi'],['The Quiet Ward','Sessiz Koğuş'],['The Clockmaker','Saatçinin Evi'],['The Last House','Son Ev']];
const MEMT=[['A memory: a warm table, and your name said kindly.','Bir anı: sıcak bir sofra, adını yumuşacık söyleyen biri.'],['A memory: someone humming until you fell asleep.','Bir anı: uyuyana kadar mırıldanan biri.'],['A memory: running between trees, not afraid at all.','Bir anı: ağaçların arasında koşuyorsun, hiç korkmadan.'],['A memory: a photograph, and you are smiling in it.','Bir anı: bir fotoğraf, içinde gülüyorsun.'],['A memory: a coat that still smelled of home.','Bir anı: hâlâ ev kokan bir palto.'],['A memory: a hand holding yours in a white room.','Bir anı: beyaz bir odada elini tutan bir el.'],['A memory: the clock stopped the day you left.','Bir anı: gittiğin gün saat durdu.'],['A memory: the path. You were walking home.','Bir anı: patika. Eve yürüyordun.']];
const GOAL=5,saveMem=()=>{try{localStorage.setItem('yitik_m',JSON.stringify([...MEM]))}catch(e){}memHud()};
function memHud(){const e=$('#mm');if(e){e.textContent='◆ '+M.min(MEM.size,GOAL)+' / '+GOAL;e.classList.toggle('done',MEM.size>=GOAL)}}
const ctr=(L,c)=>[4500+slotOf(x)*200-25.5+c[0]*3+1.5,FZ[L.f]-25.5+c[1]*3+1.5];
function spawnAt(d0,front){const s=front?-1:1;for(const d of[d0,d0*.7,d0*.45]){const px=x+M.sin(yaw)*d*s,pz=z+M.cos(yaw)*d*s;if(dop(px,pz))return[px,pz]}return null}
function behind(){if(inS)return;const p=spawnAt(6,0);if(p){inS={x:p[0],z:p[1],o:0,t:0,k:0};creak()}}
function inVisit(k){const pool=['flicker','above','knock','whisper','lull','creak','behind','dark','door'];for(let s=pool.length-1;s>0;s--){const q=M.random()*(s+1)|0;[pool[s],pool[q]]=[pool[q],pool[s]]}evs=pool.slice(0,3+SET.hor);hevT=0;
 for(const p of peek)if(p.k==k)p.on=1;setTimeout(()=>cap(HN[k][0]+(MEM.has(k)?' ◆':''),HN[k][1]+(MEM.has(k)?' ◆':''),3200),700)}
function inLeave(){if(chase){chase=null;if(chF)fade(chF,0)}if(carry!=null){const k=carry;carry=null;if(!MEM.has(k)){MEM.add(k);saveMem();setTimeout(()=>{cap(MEM.size>=GOAL?'You remember enough. Go back to where you woke.':'◆ '+MEM.size+' / '+GOAL,MEM.size>=GOAL?'Yeterince hatırlıyorsun. Uyandığın yere dön.':'◆ '+MEM.size+' / '+GOAL,5200);if(ac&&snd)[0,4,7,12].forEach((c,i)=>tone(262*M.pow(2,c/12),2.2,.05,'triangle',i*.18,1))},1400)}}inK=-1}
function inEvent(){const e=evs[M.random()*evs.length|0];
 if(e=='flicker'){H2.lt=0;heart(.8);setTimeout(()=>{H2.lt=1},1200+M.random()*1600)}
 else if(e=='above'){for(let i=0;i<5;i++)setTimeout(()=>step('wood',.45),i*560)}
 else if(e=='knock')knock(2+(M.random()*3|0));
 else if(e=='whisper')whisper();else if(e=='lull')lull();else if(e=='creak')creak();
 else if(e=='behind')behind();
 else if(e=='dark'){H2.lt=0;swell(.1,40);setTimeout(()=>{H2.lt=1;const p=spawnAt(7,1);if(p&&!inS)inS={x:p[0],z:p[1],o:.9,t:0,k:0}},1800)}
 else if(e=='door'){knock(1);setTimeout(creak,400)}}
function inTick(dt){const f=floorAt(z),k=slotOf(x),L=LAY[k][f];inK=k;inF=f;
 /* stairs */
 if(cool<0&&!frozen){const c=f?L.dn:L.up,[sx,sz]=ctr(L,c);if(hy(x-(sx+c[2]*1),z-(sz+c[3]*1))<.95){const U=LAY[k][1-f],d=f?U.up:U.dn,[tx,tz]=ctr(U,d);if(f&&chase){chase=null;fade(chF,0);setTimeout(()=>knock(4),900)}for(let i=0;i<4;i++)setTimeout(()=>step('wood',.7),i*150);tele(tx-d[2]*.55,tz-d[3]*.55,M.atan2(d[2],d[3]));return}}
 /* the memory upstairs */
 const sh=__SH[k];if(f==1&&sh&&!MEM.has(k)&&carry!==k&&hy(x-sh.x,z-sh.z)<1.3){carry=k;cap(MEMT[k][0],MEMT[k][1],5000);swell(.1,52);H2.fl=.9;setTimeout(()=>{if(carry!==k||inK!=k)return;if(!chF)chF=figure(2.3,0x040404,0x5c5048,1);const[dx,dz]=ctr(L,L.dn),l=hy(sh.x-dx,sh.z-dz)||1;chase={x:sh.x+(sh.x-dx)/l*9,z:sh.z+(sh.z-dz)/l*9,t:0,o:0,hb:0};H2.lt=0;setTimeout(()=>H2.lt=1,700);knock(3)},1500)}
 sh&&(sh.m.visible=!MEM.has(k)&&carry!==k);
 if(chase){const q=chase;q.t+=dt;const dx=x-q.x,dz=z-q.z,d=hy(dx,dz)||1,sp=q.t<1.2?0:[3.1,3.6,4.2][SET.hor];q.x+=dx/d*M.min(d,sp*dt);q.z+=dz/d*M.min(d,sp*dt);q.o=mix(q.o,1,.05);chF.position.set(q.x,3,q.z);chF.rotation.set(0,M.atan2(dx,dz),M.sin(q.t*11)*.04);fade(chF,q.o);q.hb-=dt;if(q.hb<0){q.hb=d<8?.45:.9;heart(1)}
  if(d<1.1){chase=null;fade(chF,0);carry=null;frozen=true;swell(.14,38);H2.lt=0;$('#fd').style.opacity=1;setTimeout(()=>{H2.lt=1;leave();frozen=false;$('#fd').style.opacity=0;cap('It took it back.','Geri aldı.',4200)},900);return}}
 /* the house's own events */
 hevT+=dt;if(hevT>[15,9,5.5][SET.hor]*(.7+M.random()*.6)&&!chase){hevT=0;if(evs.length)inEvent()}
 for(const p of peek){if(p.k!=k||p.f!=f){if(p.o>.01){p.o=0;fade(p.m,0)}continue}const d=hy(p.x-x,p.z-z);if(d>40){p.on=1;p.o=0;fade(p.m,0);continue}if(p.on&&d<p.lim){p.on=0;swell(.07,55);H2.fl=.9;if(SET.hor)behind()}p.o=mix(p.o||0,p.on?1:0,p.on?.05:.13);fade(p.m,p.o);p.m.rotation.y=p.face!=null?p.face:M.atan2(x-p.x,z-p.z)}}
