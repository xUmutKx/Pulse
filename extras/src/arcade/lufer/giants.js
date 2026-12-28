/* Lüfer: the seven great ones. None of them is killed: each wants something, and each asks for it in its own way. */
const gcell=(key,make)=>G.cell('g'+key,make);
function makeGiant(id,o){
  const w=o.w,me=o.me,floor=w.floor,W=w.W;
  const g={id,cx:W-13,cy:0,on:false,done:false,T:0,n:0};g.cy=Math.min(-6,floor(g.cx)+6.5);
  const R={x:g.cx-11,y:g.cy};
  const near=(x,y,r)=>Math.hypot(me.x-x,me.y-y)<r;
  
  const calm=()=>{if(!g.done){g.done=true;A.bell(196,.45,5)}};
  const low=y=>Math.max(y,floor(clamp(me.x,0,W))+1);
  const banner=name=>{toast(name,3600);A.play('roar');A.music('giant');o.air=o.airMax;o.shake=1};
  let spec;
  /* 1: the carpet on the chest wants its picture taken */
  if(id==='hali'){let x=g.cx,y=g.cy,f=false,state='swim',st=0,ph=0,tx=0,ty=0;
    spec={name:t('The Carpet','Halı'),hint:()=>state==='pose'?t('She shows her face: PHOTO!','Yüzünü gösteriyor: FOTOĞRAF!'):t('Wait until she poses. ','Poz vermesini bekle. ')+g.n+'/3',
      target:()=>[x,y],
      update(dt){st+=dt;ph+=dt;if(state==='swim'){const nx=g.cx+Math.sin(ph*.55)*7,ny=g.cy+Math.sin(ph*1.1)*2.6;f=nx<x;x=lerp(x,nx,dt*2);y=lerp(y,ny,dt*2);if(st>5){state=Math.random()<.45&&g.n>0?'warn':'pose';st=0;A.play('strain')}}
        else if(state==='pose'){f=me.x<x;y=lerp(y,g.cy+1+Math.sin(T2()*3)*.3,dt*2);x=lerp(x,clamp(me.x+(me.x<g.cx?4:-4),g.cx-7,g.cx+7),dt*.8);if(st>3.4){state='swim';st=0}}
        else if(state==='warn'){tx=me.x;ty=me.y;f=me.x<x;if(st>1){state='dash';st=0;A.play('roar')}}
        else if(state==='dash'){const dx=tx-x,dy=ty-y,d=Math.hypot(dx,dy)||1;x+=dx/d*9*dt;y+=dy/d*9*dt;if(d<.6||st>1.4){state='swim';st=0}}
        if(state!=='pose'&&Math.abs(me.x-x)<2.6&&Math.abs(me.y-y)<1.2)o.hurt(state==='dash'?10:5)},
      snap(){if(state!=='pose'||Math.hypot(me.x-x,me.y-y)>9||(x-me.x)*me.dir<0){toast(state!=='pose'?t('Blurred: she was not posing','Bulanık: poz vermiyordu'):t('Out of the frame','Kare dışında'));return true}g.n++;state='swim';st=0;toast(t('Lovely! ','Harika! ')+g.n+'/3');A.play('got');if(g.n>=3)calm();return true},
      shot(sx,sy){if(Math.abs(sx-x)<3&&Math.abs(sy-y)<1.4){toast(t('The harpoon slides off the weave','Zıpkın dokumadan kayıyor'));state='warn';st=0;return true}return false},
      draw(T){const k=Math.floor(T*(state==='dash'?14:6))%8;G.sprite({c:gcell('hali'+k,()=>GIANT.hali(k)),x,y:y+(state==='warn'?Math.sin(T*40)*.12:0),z:-.4,f,s:.62,t:state==='warn'?[1.5,.8,.8,1]:state==='pose'?[1.25,1.25,1.1,1]:[1,1,1,1]})},
      glows(T){if(state==='pose')G.glow(x,y,.2,4,[1,.9,.5],.2+.1*Math.sin(T*8))}};
  }
  /* 2: the tax collector: tap every arm and it lets go of the gate */
  else if(id==='octo'){const hx=g.cx+3,hy=g.cy+.5,done=[0,0,0,0,0,0,0,0];let cur=1,st=0,ink=0;const base=i=>{const a=Math.PI*.62+i*Math.PI*.108;return[Math.cos(a),Math.sin(a)*.95]};
    const arm=(i,T)=>{const[dx,dy]=base(i),pts=[];const L=done[i]?4.2:i===cur?8:6.6;let x=hx+dx*1.6,y=hy-.6+dy*1.6-.4;for(let j=0;j<11;j++){const k=j/10,wv=Math.sin(T*(done[i]?.8:1.8)+i*1.7+j*.55)*(done[i]?.12:.7)*k;const px=x-dy*wv;pts.push([px,Math.max(y+dx*wv,floor(clamp(px,0,W))+.7)]);x+=dx*L/11;y+=dy*L/11-(done[i]?k*.18:0)}return pts};
    const tip=()=>arm(cur,g.T)[10];
    const touched=()=>{if(cur<0)return;done[cur]=1;g.n++;A.play('got');A.play('coin');o.shake=.25;const left=done.map((v,i)=>v?-1:i).filter(i=>i>=0);if(!left.length){cur=-1;calm()}else{cur=pick(left);st=0}};
    spec={name:t('The Collector','Tahsildar'),hint:()=>t('Touch the glowing arm ','Parlayan kola dokun ')+g.n+'/8',target:()=>tip(),
      update(dt){st+=dt;ink=Math.max(0,ink-dt);if(st>7){const left=done.map((v,i)=>v?-1:i).filter(i=>i>=0&&i!==cur);if(left.length)cur=pick(left);st=0;if(Math.random()<.55){ink=2.2;A.play('net')}}
        if(cur>=0){const p=tip();if(near(p[0],p[1],1.15))touched()}
        for(let i=0;i<8;i++){if(done[i]||i===cur)continue;const pts=arm(i,g.T);for(let j=3;j<11;j+=2)if(near(pts[j][0],pts[j][1],.62)){o.hurt(5);break}}
        if(near(hx,hy,2.6)){me.x-=dt*6}},
      shot(sx,sy){if(cur>=0){const p=tip();if(Math.hypot(sx-p[0],sy-p[1])<.9){touched();return true}}return Math.hypot(sx-hx,sy-hy)<2.4},
      draw(T){const mood=ink>0?1:0,k=Math.floor(T*4)%6;for(let i=0;i<8;i++){const pts=arm(i,T);for(let j=0;j<11;j++)G.sprite({c:gcell('seg'+(done[i]?1:0),()=>GIANT.seg(done[i]?0xc88a70:0xa8503f)),x:pts[j][0],y:pts[j][1],z:-.6+j*.02,s:.95-j*.062,t:i===cur?[1.35,1.15,.9,1]:[1,1,1,1]})}G.sprite({c:gcell('oct'+k+mood,()=>GIANT.octHead(k,mood)),x:hx,y:hy+.4,z:-.3,s:.85})},
      glows(T){if(cur>=0){const p=tip();G.glow(p[0],p[1],.3,1.3,[1,.85,.35],.5+.25*Math.sin(T*9))}if(ink>0)for(let i=0;i<9;i++)G.mist(hx-3-i*.8+Math.sin(i*3+T),hy+Math.cos(i*2)*2,.6,1.4,[.05,.04,.1],.55*Math.min(1,ink))}};
  }
  /* 3: the engineer in the boiler: three steam valves */
  else if(id==='eel'){const V=[[g.cx-7,Math.max(floor(g.cx-7)+1.4,g.cy-3)],[g.cx+1,g.cy+3.4],[g.cx+7,Math.max(floor(g.cx+7)+2,g.cy-1.5)]],used=[0,0,0];let hx=g.cx+4,hy=g.cy,vx=-3,vy=0,stun=0,lunge=0,warn=0,next=4,steam=null;const trail=[];for(let i=0;i<80;i++)trail.push([hx+i*.15,hy]);
    spec={name:t('The Chief Engineer','Başçarkçı'),hint:()=>t('Open a valve when he is near it ','O vananın yanındayken aç ')+g.n+'/3',target:()=>[hx,hy],
      update(dt){stun=Math.max(0,stun-dt);if(steam&&(steam.t-=dt)<=0)steam=null;next-=dt;
        if(stun<=0){if(warn>0){warn-=dt;if(warn<=0){lunge=1.1;const d=Math.hypot(me.x-hx,me.y-hy)||1;vx=(me.x-hx)/d*9;vy=(me.y-hy)/d*9;A.play('roar')}}
          else if(lunge>0)lunge-=dt;else{const a=g.T*.5,tx=g.cx+Math.cos(a)*7.5,ty=g.cy+Math.sin(a*2)*3.2;const d=Math.hypot(tx-hx,ty-hy)||1;vx=lerp(vx,(tx-hx)/d*3.6,dt*2);vy=lerp(vy,(ty-hy)/d*3.6,dt*2);if(next<=0){warn=.9;next=rnd(4,6)}}
          if(warn<=0){hx+=vx*dt;hy+=vy*dt;hy=Math.max(hy,floor(clamp(hx,0,W))+1)}trail.unshift([hx,hy]);trail.length=90;if(near(hx,hy,1.4))o.hurt(10)}
        V.forEach((v,i)=>{if(used[i]||!near(v[0],v[1],1.3))return;const close=trail.some((p,j)=>j<70&&Math.hypot(p[0]-v[0],p[1]-v[1])<3.4);if(close){used[i]=1;g.n++;stun=2.6;steam={x:v[0],y:v[1],t:2};A.play('sizzle');A.play('water');o.shake=.8;if(g.n>=3)calm()}else if(Math.floor(g.T*2)!==Math.floor((g.T-dt)*2))toast(t('Not yet: he is too far','Henüz değil: uzakta'))})},
      shot(sx,sy){if(Math.hypot(sx-hx,sy-hy)<1.6){stun=Math.max(stun,.6);A.play('hit');return true}return false},
      draw(T){for(let j=62;j>2;j-=4){const p=trail[j],q=trail[j-3];if(!p||!q)continue;G.sprite({c:gcell('eseg',()=>GIANT.seg(0x4a5a54,0)),x:p[0],y:p[1],z:-.7-j*.003,s:1.25-j*.012,t:stun>0?[1.3,1.3,1.3,1]:[1,1,1,1]})}
        const k=Math.floor(T*(warn>0||lunge>0?12:4))%4,d=warn>0?me.x<hx:vx<0;G.sprite({c:gcell('eel'+k,()=>GIANT.eelHead(k)),x:hx+(warn>0?Math.sin(T*40)*.15:0),y:hy,z:-.2,f:d,s:.85,r:clamp(vy*(d?-1:1)*.09,-.5,.5),t:warn>0?[1.5,.8,.8,1]:[1,1,1,1]});
        V.forEach((v,i)=>G.sprite({c:gcell('brass',()=>THING.brass()),x:v[0],y:v[1],z:-.1,s:1.9,r:used[i]?T*3:0,t:used[i]?[.6,.6,.6,1]:[1.2,1.15,.9,1]}))},
      glows(T){V.forEach((v,i)=>{if(!used[i])G.glow(v[0],v[1],.2,1.3,[1,.6,.3],.3+.15*Math.sin(T*4+i))});if(steam)for(let i=0;i<14;i++){const k=(T*2+i/14)%1;G.glow(steam.x+Math.sin(i*4)*k*2,steam.y+k*5,.4,.5+k*1.6,[.85,.95,1],.35*(1-k))}},
      marks:()=>V.filter((v,i)=>!used[i]).map(v=>[v[0],v[1],'#ffb060','valve'])};
  }
  /* 4: three hooks in the swordfish's back */
  else if(id==='sword'){let x=g.cx+6,y=g.cy,dir=-1,state='aim',st=0;const L=g.cx-9,Rr=g.cx+9;
    spec={name:t('The Swordfish','Kılıç'),hint:()=>state==='stuck'?t('He is stuck: pull the hook!','Saplandı: iğneyi çek!'):t('Get out of his line ','Yolundan çekil ')+g.n+'/3',target:()=>[x,y],
      update(dt){st+=dt;if(state==='aim'){y=lerp(y,low(clamp(me.y,g.cy-5,g.cy+5)),dt*(st<1.1?3:0));dir=me.x<x?-1:1;if(st>1.7){state='dash';st=0;A.play('roar')}}
        else if(state==='dash'){x+=dir*(12.5+g.n*1.5)*dt;if(Math.abs(me.x-(x+dir*1.5))<3.6&&Math.abs(me.y-y)<.85)o.hurt(10);if((dir<0&&x<L)||(dir>0&&x>Rr)){x=dir<0?L:Rr;state='stuck';st=0;o.shake=1;A.play('hit')}}
        else if(state==='stuck'){const hx=x-dir*1.2,hy=y+.9;if(near(hx,hy,1.6)){g.n++;A.play('got');state='free';st=0;if(g.n>=3)calm()}else if(st>4){state='free';st=0}}
        else if(state==='free'){x=lerp(x,dir<0?L+4:Rr-4,dt);if(st>1.3){state='aim';st=0}}},
      shot(sx,sy){if(Math.abs(sx-x)<4&&Math.abs(sy-y)<1){toast(t('Do not shoot him: help him','Onu vurma: yardım et'));return true}return false},
      draw(T){const k=state==='stuck'?Math.floor(T*16)%8:Math.floor(T*(state==='dash'?18:6))%8;G.sprite({c:gcell('sw'+k,()=>GIANT.sword(k)),x,y:y+(state==='stuck'?Math.sin(T*30)*.06:0),z:-.2,f:dir<0,s:.75,t:state==='aim'&&st>1.1?[1.5,.85,.85,1]:[1,1,1,1]});
        for(let i=0;i<3-g.n;i++)G.sprite({c:gcell('hook',()=>THING.harpoon()),x:x-dir*(1.2-i*.8),y:y+.75,z:0,r:dir*1.2+Math.PI/2,s:.9})},
      glows(T){if(state==='stuck')G.glow(x-dir*1.2,y+.9,.3,1.5,[1,.85,.35],.5+.2*Math.sin(T*9));if(state==='aim'&&st>1.1)G.beam(x+dir*9,y,0,.12,9,[1,.3,.2],.35,Math.PI/2)}};
  }
  /* 5: the lamplighter of the stairs: give him his lamps back */
  else if(id==='angler'){const Ls=[0,1,2,3,4,5].map(i=>{const x=g.cx-9+i*3.6,y=Math.max(floor(clamp(x,0,W))+1.3,g.cy-3+(i%2)*4.5+i*.3);return{x,y,on:0}});let x=g.cx+3,y=g.cy+1,vx=-1,vy=0,charge=0,warn=0,cd=2;
    spec={name:t('The Night Watch','Gece Bekçisi'),hint:()=>t('Light the lamps, keep out of his light ','Lambaları yak, ışığına yakalanma ')+g.n+'/6',target:()=>[x,y],
      update(dt){cd-=dt;const face=vx<0?-1:1;if(warn>0){warn-=dt;vx=(me.x<x?-.01:.01);if(warn<=0){charge=.9;const d=Math.hypot(me.x-x,me.y-y)||1;vx=(me.x-x)/d*10;vy=(me.y-y)/d*10;A.play('roar')}}
        else if(charge>0){charge-=dt;x+=vx*dt;y+=vy*dt}
        else{const a=g.T*.34,tx=g.cx+Math.cos(a)*8,ty=g.cy+Math.sin(a*1.7)*3;const d=Math.hypot(tx-x,ty-y)||1;vx=lerp(vx,(tx-x)/d*2.6,dt*1.5);vy=lerp(vy,(ty-y)/d*2.6,dt*1.5);x+=vx*dt;y+=vy*dt;const ahead=(me.x-x)*face;if(cd<=0&&ahead>0&&ahead<7&&Math.abs(me.y-y)<1+ahead*.35){warn=.75;cd=4.5;A.play('strain')}}
        y=Math.max(y,floor(clamp(x,0,W))+2);if(near(x,y,1.9))o.hurt(10);
        for(const l of Ls)if(!l.on&&near(l.x,l.y,1.25)){l.on=1;g.n++;A.bell(330+g.n*44,.18,2);if(g.n>=6)calm()}},
      shot(sx,sy){if(Math.hypot(sx-x,sy-y)<2.2){charge=0;warn=.75;return true}return false},
      lights:()=>Ls.filter(l=>l.on).slice(0,3).map(l=>[l.x,l.y,.8,6,1,.8,.4]).concat([[x+(vx<0?-3:3),y+1.6,.8,6,.6,1,.85]]),
      draw(T){const k=Math.floor(T*(charge>0?14:4))%6,f=warn>0?me.x<x:vx<0;G.sprite({c:gcell('ang'+k,()=>GIANT.angler(k)),x:x+(warn>0?Math.sin(T*40)*.12:0),y,z:-.3,f,s:.62,t:warn>0?[1.5,.85,.85,1]:[1.1,1.1,1.1,1]});
        for(const l of Ls){G.sprite({c:G.cell('fl_al'+(l.on?1:0),()=>FLORA.lamp(rng(5),l.on?[0xffd47a,0x9a7a3a]:[0x4a4a5a,0x34343f])),x:l.x,y:l.y,z:-.2,s:.8})}},
      glows(T){for(const l of Ls)G.glow(l.x,l.y+.4,.1,l.on?2:.5,l.on?[1,.8,.4]:[.4,.6,.8],l.on?.5:.25+.1*Math.sin(T*3+l.x));const f=vx<0?-1:1;G.glow(x+f*3.6,y+1.7,.3,1.4,[.7,1,.9],.55);G.beam(x+f*5,y,0,.3+1.6*.6,4,[.55,1,.85],warn>0?.22:.09,Math.PI/2*f)},
      marks:()=>Ls.filter(l=>!l.on).map(l=>[l.x,l.y,'#ffd56a','flare'])};
  }
  /* 6: the librarian: ring the three bells in her order */
  else if(id==='squid'){const B=[[-5,-2.4,0xc8923a,262],[0,-3.4,0xb8c4d0,330],[5,-2.4,0xc8603a,392]].map(b=>({x:g.cx+b[0],y:Math.max(floor(clamp(g.cx+b[0],0,W))+1.2,g.cy+b[1]),c:b[2],hz:b[3],lit:0}));let seq=[],state='wait',st=0,at=0,round=0,touching=-1,x=g.cx+1,y=g.cy+2.6,ink=0;
    const newRound=()=>{seq=[];for(let i=0;i<3+round;i++)seq.push(Math.random()*3|0);state='show';st=-1;at=0};
    const ring=i=>{B[i].lit=.6;A.bell(B[i].hz,.3,1.6)};
    const play=i=>{if(state!=='you')return;ring(i);if(seq[at]!==i){toast(t('Shh! Again.','Şşt! Baştan.'));ink=1.6;o.hurt(4);state='show';st=-1;at=0;return}at++;if(at>=seq.length){round++;g.n=round;A.play('got');if(round>=3)calm();else newRound()}};
    spec={name:t('The Librarian','Kütüphaneci'),hint:()=>(state==='you'?t('Now you: ring them ','Sıra sende: çal ')+at+'/'+seq.length:t('Listen…','Dinle…'))+' · '+g.n+'/3',
      update(dt){st+=dt;ink=Math.max(0,ink-dt);B.forEach(b=>b.lit=Math.max(0,b.lit-dt));x=g.cx+Math.sin(g.T*.4)*3;y=g.cy+2.6+Math.sin(g.T*.9)*.5;
        if(state==='wait'){if(st>1.5)newRound()}else if(state==='show'){if(st>.75){st=0;if(at<seq.length)ring(seq[at++]);else{state='you';at=0}}}
        let on=-1;B.forEach((b,i)=>{if(near(b.x,b.y,1.15))on=i});if(on>=0&&on!==touching)play(on);touching=on},
      tap(tx,ty){for(let i=0;i<3;i++)if(Math.hypot(tx-B[i].x,ty-B[i].y)<1.3){play(i);return true}return false},
      shot(sx,sy){return Math.hypot(sx-x,sy-y)<2},
      draw(T){const k=Math.floor(T*4)%6;G.sprite({c:gcell('squid'+k,()=>GIANT.squid(k)),x,y,z:-1.2,s:.9,f:false});B.forEach((b,i)=>G.sprite({c:gcell('bell'+i,()=>THING.bell(b.c)),x:b.x,y:b.y+(b.lit>0?Math.sin(T*26)*.1:0),z:-.1,s:1.7,r:b.lit>0?Math.sin(T*22)*.25:0,t:b.lit>0?[1.7,1.6,1.3,1]:[1,1,1,1]}))},
      glows(T){B.forEach(b=>{if(b.lit>0)G.glow(b.x,b.y,.3,2.4,[1,.85,.45],b.lit)});if(ink>0)for(let i=0;i<10;i++)G.mist(g.cx+Math.sin(i*5+T)*6,g.cy+Math.cos(i*3)*3,.8,1.8,[.05,.02,.1],.6*Math.min(1,ink))}};
  }
  /* 7: the Muhtar has waited nine hundred years for his supper */
  else if(id==='muhtar'){const mx=g.cx-1,my=g.cy;const basket={x:g.cx-13,y:Math.max(floor(clamp(g.cx-13,0,W))+1.1,g.cy-3)};let carry=null,yawn=0,next=6,chew=0;const M=['soup','soup','stew','bread','whole','soup','rice','bread'];
    spec={name:t('The Muhtar','Muhtar'),hint:()=>(yawn>0?t('He yawns: swim against it!','Esniyor: ters yöne yüz! '):carry?t('Carry it to his mouth ','Ağzına götür '):t('Take a plate from the boat basket ','Sepetten bir tabak al '))+g.n+'/8',
      update(dt){chew=Math.max(0,chew-dt);next-=dt;if(yawn>0){yawn-=dt;const dx=mx-me.x,dy=my-me.y,d=Math.hypot(dx,dy)||1;if(d<14){me.x+=dx/d*3.4*dt;me.y+=dy/d*3.4*dt}}else if(next<=0){yawn=2.4;next=rnd(6,9);A.play('roar')}
        if(!carry&&near(basket.x,basket.y,1.4)){carry=M[g.n];A.play('plate')}
        if(near(mx,my-.6,1.5)){if(carry){carry=null;g.n++;chew=1.4;A.bell(262+g.n*20,.22,2);A.play('got');yawn=0;if(g.n>=8)calm()}else{o.hurt(8,t('He spat you out','Seni tükürdü'));me.x=mx-5}}},
      shot(sx,sy){if(sx>mx&&Math.abs(sy-my)<3){toast(t('Not the harpoon. The supper.','Zıpkın değil. Yemek.'));return true}return false},
      lights:()=>[[mx-1,my+1,2,9,1,.8,.45],[basket.x,basket.y+1,1,4,1,.75,.4]],
      draw(T){const k=Math.floor(T*(chew>0?10:3))%8;G.sprite({c:gcell('muh'+k,()=>GIANT.muhtar(k)),x:mx+9.6,y:my+(chew>0?Math.sin(T*14)*.12:Math.sin(T*.7)*.2),z:-1.4,f:true,s:1.15,t:yawn>0?[1.2,1,.95,1]:[1.05,1.05,1.05,1]});
        G.sprite({c:G.cell('crate',()=>THING.crate()),x:basket.x,y:basket.y,z:-.3,s:1.4});
        if(!carry&&g.n<8)G.sprite({c:gcell('mp'+M[g.n],()=>dishPix(M[g.n])),x:basket.x,y:basket.y+.9,z:-.1,s:1.3});
        if(carry)G.sprite({c:gcell('mp'+carry,()=>dishPix(carry)),x:me.x+me.dir*1,y:me.y-.7,z:.3,s:1.2})},
      glows(T){G.glow(basket.x,basket.y+.6,.2,1.6,[1,.8,.4],.3);if(carry)G.glow(mx-.4,my-.6,.4,1.7,[1,.8,.4],.35+.2*Math.sin(T*7));if(yawn>0)for(let i=0;i<16;i++){const k=(T*.9+i/16)%1;G.glow(lerp(mx-10,mx,k),my+Math.sin(i*7)*(1-k)*4,.4,.12,[.85,.95,1],.7)}},
      marks:()=>carry?[[mx,my-.6,'#ffd56a','ring']]:g.n<8?[[basket.x,basket.y,'#ffd56a','basket']]:[]};
  }
  let T0=0;const T2=()=>T0;
  Object.assign(g,spec);const up=spec.update;
  g.update=dt=>{g.T+=dt;T0=g.T;if(!g.on){if(Math.hypot(me.x-g.cx,me.y-g.cy)<12.5){g.on=true;banner(spec.name)}return}up.call(spec,dt)};
  const dr=spec.draw;g.draw=T=>{if(g.on||Math.abs(me.x-g.cx)<34)dr.call(spec,T)};
  g.shot=(x,y)=>g.on&&spec.shot?spec.shot(x,y):false;
  g.marks=spec.marks?()=>spec.marks():null;
  return g}
