/* A secret: carry people past the edge of the world so they see what holds it. They cannot stop talking of it. Past fifteen,
   every people puts its quarrels by, learns one tongue and builds up toward the hand. */
BLD.babel={n:['The tower','Kule'],w:4,h:4,hp:2600,cost:{}};
(()=>{
  const TOP_=24,STEP=.5;
  /* the tower at every fourth floor, drawn whole: a tapering ring of stone floors with arches, scaffolding on the unfinished top */
  for(let n=4;n<=TOP_;n+=4){const F=15,h=n*F+20,p=new P(128,h),stone=C('#c8a06c');
    for(let f=0;f<n;f++){const w=124-f*3.4,x0=64-w/2,y1=h-1-f*F,y0=y1-F;
      for(let y=y0;y<y1;y++)for(let x=x0|0;x<x0+w;x++){const row=y/5|0,o=row%2*5,u=(x-64)/(w/2),s=1.06-Math.max(0,u)*.42-Math.abs(u)*.14;p.px(x,y,mul(stone,(y%5===4||(x+o)%11===0?.72:.94+h2((x+o)/11|0,row)*.14)*s))}
      p.r(x0-2,y0,w+4,3,mul(stone,f%4===3?1.35:1.18));p.r(x0,y0+3,w,1,mul(stone,.55));
      for(let x=x0+7+(f%2)*6;x<x0+w-8;x+=14){p.r(x,y0+7,5,8,'#4a2e20');p.e(x+2.5,y0+7,2.5,2.5,'#4a2e20',255,0);if(h2(x|0,f)>.72)p.r(x+1,y0+8,3,5,'#ffc860',EM)}}
    const tw=124-n*3.4,ty=h-1-n*F;if(n<TOP_){for(let x=64-tw/2;x<=64+tw/2;x+=12){p.r(x,ty-13,2,14,'#8a5a30');p.l(x,ty-11,x+12,ty-2,'#6a4222')}p.r(64-tw/2-2,ty-12,tw+4,2,'#a87440')}else{p.r(63,ty-18,3,19,'#5a3a24');p.tri(66,ty-18,84,ty-13,66,ty-8,'#c8382e')}
    p.o();put('tw_'+n,p)}
  const tower=()=>WD.tow&&WD.tow.id&&BL[WD.tow.id]&&BL[WD.tow.id].k==='babel'?BL[WD.tow.id]:null;
  const news=(en,tr,x,y)=>{logE('sun',t(en,tr),x,y,3);if(UI.say)UI.say(t(en,tr),5200)};
  function begin(){const c=live(CT).filter(c=>c.pop).sort((a,b)=>b.pop-a.pop)[0];if(!c)return;let spot=null;
    for(let r=3;r<30&&!spot;r++)for(let n=0;n<24&&!spot;n++){const a=(c.x+Math.cos(n/24*TAU)*r-2)|0,b=(c.y+Math.sin(n/24*TAU)*r-2)|0;if(inW(a,b)&&inW(a+3,b+3)&&fits('babel',a,b))spot=[a,b]}
    if(!spot)return;const b=place(null,'babel',spot[0],spot[1]);b.prog=1;b.hp=b.max;b.n=1;WD.tow={id:b.id,n:1,done:0};for(const w of WARS.slice())endWar(w,'tower');
    V.cx=b.x+2;V.cy=b.y+2;news('Every people now speaks one tongue. They are building up to your hand.','Bütün halklar artık tek bir dil konuşuyor. Eline doğru bir kule kuruyorlar.',b.x,b.y)}
  /** A person has been carried past the edge and set down again. */
  window.sawBeyond=u=>{if(!u||u.dead||u.seen||!isCiv(u))return;u.seen=1;WD.saw=(WD.saw||0)+1;u.say='dots';u.sayT=WD.tick+160;
    if(WD.saw===1)news(`${u.name} saw what is beyond the edge, and tells the others.`,`${u.name} kenarın ötesini gördü, ötekilere anlatıyor.`,u.x,u.y);
    else if(WD.saw===8)news('All over, people whisper of a hand under the world.','Her yerde dünyanın altındaki bir el fısıldanıyor.',u.x,u.y);
    if(WD.saw>15&&!WD.tow)begin()};
  const base=tickWorld;tickWorld=function(){base();const w=WD.tow;if(!w||WD.tick%20)return;const b=tower();
    if(!b){WD.tow=null;WD.saw=0;news('The tower has fallen and the one tongue with it. Nobody understands the other any more.','Kule yıkıldı, ortak dil de gitti. Artık kimse kimseyi anlamıyor.',W/2,H/2);return}
    if(w.done){if(WD.tick%160===0)fxAt2('flash',b.x+2,b.y+2,yAt(b.x,b.y)+TOP_*STEP);return}
    let i=0;for(const u of U)if(!u.dead&&isCiv(u)&&!u.held&&!u.ctrl&&!u.in&&(u.id+(WD.tick/200|0))%4===0){const d=Math.hypot(u.x-b.x-2,u.y-b.y-2);if(d>5){if(!u.path&&i++<12)goTo(u,b.x+2+rr(-4,4),b.y+5+rr(0,2))}else if(hit(.2)){u.say='dots';u.sayT=WD.tick+50;sfx3('hammer',u.x,u.y)}}
    if(WARS.length)for(const q of WARS.slice())endWar(q,'tower');
    if(WD.tick%100===0){b.n=++w.n;b.hp=Math.min(b.max,b.hp+120);propT(at(b.x,b.y));fxAt2('dust',b.x+2,b.y+3,yAt(b.x,b.y)+w.n*STEP);
      if(w.n===TOP_/2)news('The tower is halfway to your hand.','Kule eline giden yolun yarısında.',b.x,b.y);
      if(w.n>=TOP_){w.done=1;quake(1.2);fxAt2('flash',b.x+2,b.y+2,yAt(b.x,b.y)+TOP_*STEP);fxAt2('spark',b.x+2,b.y+2,yAt(b.x,b.y)+TOP_*STEP);for(const c of live(CT)){c.devo=0;c.fear=0;c.joy=100}
        news('The tower has pierced your hand. Nobody fears you now.','Kule elini deldi. Artık kimse senden korkmuyor.',b.x,b.y)}}};
  window.drawTower=b=>{const y=yOf(at(b.x+1,b.y+1)),n=b.n||1,done=WD.tow&&WD.tow.done,s=SP['tw_'+clamp(Math.ceil(n/4)*4,4,TOP_)],w=4.4;
    inst(b.x+2,y,b.y+3.7,0,s,w,s.h*w/s.w,0,0,WHITE,WHITE,255,0,0,0,0,false)};
})();
