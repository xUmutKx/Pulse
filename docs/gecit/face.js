/* The Pass: heads. A head is a small landscape (skull, brow, nose, cheeks, chin) that is lit from the lamp on the left and cut into a few hard tones. */
const SKIN=[ramp('#2c1a17','#5b3527','#8a5a3f','#b58560','#d3a980','#e8c9a0'),ramp('#2a1815','#553125','#80523a','#a87a55','#c79c70','#dfbd8f'),ramp('#241512','#48291f','#6c4430','#8f6445','#ad835c','#c8a077'),ramp('#2b1d1c','#5e4038','#8f6a5a','#bb9580','#d8b8a0','#ecd6bf'),ramp('#1d1210','#3a221a','#583828','#77513a','#94694c','#b08562')];
const HAIRC={dark:ramp('#0f0c0d','#1c1716','#2c2320','#40332b','#5a4738'),red:ramp('#2a100b','#4d1d11','#74301a','#9a4a26','#bd6b38'),fair:ramp('#3a2a16','#614722','#8d6b35','#b69250','#d8bb7c'),grey:ramp('#26282a','#45484a','#696d6c','#90938e','#bbbcb0')};
const COATC=[['#1a1c1a','#2c302b','#41463c','#5a5f4e'],['#1c1613','#33271f','#4d3b2d','#6a543f'],['#14181d','#232b33','#36424c','#4e5d68'],['#241313','#421f1d','#63302b','#84483c'],['#1d1b15','#37331f','#54502f','#736d44'],['#191519','#302730','#483b48','#645464'],['#121c1b','#20322f','#334b46','#4b6861'],['#26211a','#4a4031','#6f624b','#968767'],['#17171a','#2a2a2f','#404047','#5b5b62']].map(l=>ramp(...l));
const SCARFC=[0,['#3a1512','#6a2a22','#94453a','#b9695a'],['#1b2230','#303e54','#4b5e78','#708499'],['#2b2a16','#504e2a','#77743f','#a19c5e'],['#33302c','#5f5a52','#8d877b','#b9b3a4'],['#1a2a22','#31493a','#4c6b55','#6f9076']].map(l=>l&&ramp(...l));
/** Paints a head: U pixels are half the width of a head, (cx,cy) is the point between the eyes. m = mood, o = {open mouth 0..2, blink, bare: no hat or coat, seed} */
function paintHead(p,f,U,cx,cy,m='calm',o={}){
  const skin=SKIN[f.skin],hc=HAIRC[f.hairc],kid=f.age<16,old=clamp((f.age-38)/34,0,1),fem=f.sex==='f';
  const W=(kid?.9:[.84,.9,.95,1,1.06][f.w])*(fem?.93:1),jaw=(kid?.72:[.6,.68,.76,.86,.95][f.jaw]*(fem?.92:1)),chin=kid?1.2:1.34+(f.jaw-2)*.02,top=-1.12;
  const eyY=.0,eyX=.4+(f.gap-1)*.035,eyS=(kid?1.2:1)*(fem?1.06:1),noseL=(kid?.42:[.52,.6,.66,.56,.72,.62][f.nose]),noseW=(kid?.13:[.15,.17,.14,.2,.18,.23][f.nose]),noseH=[.32,.4,.36,.3,.52,.38][f.nose],moY=kid?.8:.9+(noseL-.6)*.5;
  const half=y=>y<0?W*Math.sqrt(Math.max(0,1-Math.pow(-y/-top*1,2.3))):y<.55?W*lerp(1,.94,y/.55):y<chin?(()=>{const k=(y-.55)/(chin-.55);return W*lerp(.94,jaw,Math.pow(k,.8))*Math.sqrt(Math.max(0,1-Math.pow(k,4.6)))})():0;
  const bump=(x,y,a,b,s,t)=>Math.exp(-((x-a)*(x-a)/(s*s)+(y-b)*(y-b)/(t*t)));
  const sad=m==='sad',mad=m==='mad',fear=m==='fear',joy=m==='joy';
  const Z=(x,y)=>{const w=half(y);if(w<=0)return 0;const q=clamp(x/w,-1,1);let z=.95*Math.sqrt(1-q*q*.96)*(y>.5?lerp(1,.86,(y-.5)/.9):1)*(y<-.5?Math.sqrt(Math.max(.05,1-Math.pow((-.5-y)/.72,2)))*.98:1);
    const nx=Math.abs(x),k=clamp((y+.12)/(noseL+.12),0,1);if(y>-.2&&y<noseL+.06)z+=noseH*(.35+.65*k)*Math.exp(-(x*x)/((noseW*(.5+.6*k))**2*1.2));z+=.13*bump(nx,y,noseW*.95,noseL-.03,.085,.075);
    z+=(fem||kid?.07:.15)*bump(nx,y,.36,-.24,.26,.09);z-=.24*bump(nx,y,eyX,eyY+.01,.2,.15);z+=(.1+.05*f.cheek)*bump(nx,y,.6,.36,.2,.17);z-=(.05*f.cheek+.12*old)*bump(nx,y,.58,.74,.16,.24);
    z+=.1*bump(x,y,0,moY,.27,.13);z-=.08*bump(x,y,0,moY+.18,.24,.05);z+=.13*bump(x,y,0,chin-.16,.22,.12);if(old>.2){z-=.07*old*bump(nx,y,.3+(y-.5)*.35,.66,.04,.2);z-=.07*old*bump(nx,y,eyX,.22,.17,.035)}if(joy)z+=.08*bump(nx,y,.5,.5,.16,.12);return z};
  p.deep={Z,half,U,cx,cy,chin};const e=1/U*1.1,X0=Math.floor(cx-U*1.25),X1=Math.ceil(cx+U*1.25),Y0=Math.floor(cy+top*U)-1,Y1=Math.ceil(cy+chin*U)+1;
  /* hair behind */
  const strand=(x,y)=>vn(x*.55,y*.1,f.hair*7+3),hairT=(x,y,k)=>p.tone(x,y,hc,clamp(.46+k*.5+(strand(x,y)-.5)*.62,0,.99),.35);
  const longH=!f.bald&&(fem?[0,1,2,3,5,6].includes(f.hair):f.hair===6);
  if(longH&&!f.scarf){const L=[1.5,.95,1.75,1.15,0,1.3,1.6][f.hair]||1;for(let y=Math.floor(cy-1.1*U);y<cy+L*U;y++){const v=(y-cy)/U,w=(W+.13+(f.hair===3?.09*Math.sin(v*7):0)+.05*smooth(v))*(v<.1?Math.sqrt(Math.max(0,1-Math.pow((.1-v)/1.36,2.6))):1)*(v>L-.35?Math.sqrt(Math.max(0,1-Math.pow((v-L+.35)/.36,2))):1);for(let x=Math.ceil(cx-w*U);x<=cx+w*U;x++)hairT(x,y,-.38-(x-cx)/U*.3)}}
  if(fem&&f.hair===4&&!f.scarf)p.ell(cx+.1*U,cy-1.28*U,.44*U,.36*U,(x,y,a,b)=>hairT(x,y,.25-a*.45-b*.35));
  /* neck */
  const nkW=(kid?.34:fem?.4:.52)*U;for(let y=Math.round(cy+.75*U);y<cy+2.1*U;y++)for(let x=Math.ceil(cx-nkW);x<=cx+nkW;x++){const q=(x-cx)/nkW;p.tone(x,y,skin,.3-.24*q-Math.max(0,1-(y-cy-1.1*U)/(.5*U))*.16-.1*(q*q),.5)}
  paintCoat(p,f,U,cx,cy);
  /* ears */
  if(!f.scarf&&!(longH&&fem))for(const s of[-1,1]){const er=(.13+.03*f.ear)*U;p.ell(cx+s*(W+.05)*U,cy+.16*U,er,er*1.75,(x,y,a,b)=>p.tone(x,y,skin,(s<0?.66:.3)-Math.max(0,1-Math.hypot(a,b)*1.7)*.32,.3))}
  /* the head itself */
  const lx=-.56,ly=-.5,lz=.66;
  for(let y=Y0;y<=Y1;y++)for(let x=X0;x<=X1;x++){const u=(x+.5-cx)/U,v=(y+.5-cy)/U,w=half(v);if(Math.abs(u)>w||w<=0)continue;const z=Z(u,v),dx=(Z(u+e,v)-Z(u-e,v))/(2*e),dy=(Z(u,v+e)-Z(u,v-e))/(2*e),n=1/Math.hypot(dx,dy,1);let l=(-dx*lx-dy*ly+lz)*n;l=.2+.72*Math.max(0,l);l-=.1*bump(Math.abs(u),v,eyX,-.02,.2,.12);l-=.18*bump(u,v,noseW*.7,noseL+.07,.18,.05);if(v>chin-.12)l-=.12;
    if(fem&&!kid)l+=.03;const beardy=!fem&&!kid&&!f.beard&&f.hairc==='dark'&&v>.52?.07*smooth((v-.5)/.25):0;p.tone(x,y,skin,clamp(l-beardy,.02,.99),.42);if(!fem&&fear&&h2(x,y,5)>.985)p.set(x,y,skin[5])}
  const at=(x,y)=>[cx+x*U,cy+y*U],R=Math.round,big=U>17;
  /* blush, freckles */
  if((fem||kid)&&big)p.ell(cx-.56*U,cy+.44*U,.15*U,.09*U,(x,y)=>{if((x+y)&1)p.set(x,y,num(mixC('#a04a3a','#c98a68',.55)))});
  /* eyes */
  const white=num('#e4dcc4'),whiteS=num('#b3a78f'),iris=[num('#3a2a1c'),num('#3f5a68'),num('#4d5b34'),num('#5a4a3a')][f.eyec],blk=num('#0d0a0a'),lid=skin[1],lidL=skin[2];
  for(const s of[-1,1]){const[ex,ey]=at(s*eyX,eyY),w=.185*U*eyS,h=(fear?.125:joy?.07:mad?.075:sad?.085:[.1,.085,.115,.075,.1][f.eye])*U*eyS,look=(o.look||0)*.05*U;
    if(f.patch&&s===1){p.ell(ex,ey,w*1.35,w*1.2,blk);p.line(cx+W*U*.98,cy-.35*U,ex-w,ey-w*.6,blk,big?2:1);p.line(ex-w,ey-w*.6,cx-W*U*.6,cy-.62*U,blk,big?2:1);continue}
    if(o.blink){p.line(R(ex-w),R(ey+1),R(ex+w),R(ey+1),lid);if(big){p.line(R(ex-w),R(ey),R(ex+w),R(ey),lidL);p.line(R(ex-w+1),R(ey+2),R(ex+w-1),R(ey+2),lidL)}}
    else{p.ell(ex,ey,w,Math.max(h,.9),(x,y,a,b)=>p.set(x,y,b<-.35||a*s>.7?whiteS:white));const ir=Math.max(.8,(kid?.095:.08)*U);p.ell(ex+look-(fear?0:s*.02*U),ey+(sad?h*.2:0),ir,Math.min(ir,h+.3),iris);if(big)p.ell(ex+look,ey,ir*.5,Math.min(ir*.55,h),blk),p.set(ex+look-1,ey-1,white);
      const up=R(ey-h-.4);p.line(R(ex-w-.5),R(ey-(mad&&s>0?h:0)),R(ex-w*.4),up,blk);p.line(R(ex-w*.4),up,R(ex+w*.4),up,blk);p.line(R(ex+w*.4),up,R(ex+w+.5),R(ey-(mad&&s<0?h:0)),blk);if(fem&&big){p.set(ex+s*(w+1.5),ey-h,blk);p.set(ex+s*(w+2.2),ey-h-1,blk)}
      if(big){p.line(R(ex-w*.7),R(ey+h+1),R(ex+w*.7),R(ey+h+1),lid);if(old>.35||sad){p.line(R(ex-w*.8),R(ey+h+3),R(ex+w*.6),R(ey+h+4),lidL)}}}
    /* brow */
    const by=-.27-(fear?.09:joy?.05:0)+(f.brow===3?.03:0),bh=Math.max(1,R((fem||kid?.05:[.075,.11,.09,.14][f.brow])*U)),inn=mad?.12:sad||fear?-.09:0,bc=f.hairc==='grey'?hc[2]:hc[1];
    for(let i=0;i<=1;i+=.5/U){const bx=s*(eyX-.2+i*.44),yy=by+inn*(1-i)-(i<.65?.05*Math.sin(i/.65*1.57):.05-(i-.65)*.22);const q=at(bx,yy);p.rect(R(q[0]),R(q[1]),1,bh,bc);if(big&&bh>2)p.set(R(q[0]),R(q[1]),hc[2])}}
  /* wrinkles of the brow */
  if(old>.3&&big&&!f.scarf)for(const y of[-.52,-.64].slice(0,old>.6?2:1))p.line(R(cx-.34*U),R(cy+y*U),R(cx+.3*U),R(cy+(y+.02)*U),lidL);
  if((mad||sad)&&big){p.line(R(cx-2),R(cy-.3*U),R(cx-2),R(cy-.16*U),lid);p.line(R(cx+1),R(cy-.3*U),R(cx+1),R(cy-.18*U),lid)}
  /* nostrils */
  for(const s of[-1,1]){const q=at(s*noseW*.62,noseL+.015);p.rect(R(q[0]),R(q[1]),big?2:1,1,skin[0])}
  /* mouth */
  const mw=(kid?.2:[.27,.33,.3,.37][f.mouth])*U,[mx,my]=at(0,moY),curve=(joy?-.09:sad?.07:mad?.04:fear?.02:[0,.02,-.02,.01][f.mouth])*U,lip=fem?num(mixC('#8a3a34','#b5614f',.35)):skin[2],lipL=fem?num('#b5695a'):skin[3];
  const mo=o.open||0;for(let x=-mw;x<=mw;x++){const q=x/mw,y=my+curve*q*q-(joy?0:0);const gap=mo*.085*U*Math.sqrt(1-q*q);p.rect(R(mx+x),R(y-1-(1-q*q)*(.035*U)),1,R(1+(1-q*q)*.035*U),lip);if(gap>.5){p.rect(R(mx+x),R(y),1,Math.max(1,R(gap)),blk);if(Math.abs(q)<.7&&mo>1)p.set(R(mx+x),R(y),white)}else p.set(R(mx+x),R(y),blk);if(1-q*q>.2)p.rect(R(mx+x),R(y+1+gap),1,Math.max(1,R((1-q*q)*.07*U)),lipL)}
  /* scar and mole */
  if(f.scar){const a=at(.42,.26),b=at(.66,.72),c1=num('#d9a08a'),c2=skin[1];p.line(R(a[0]),R(a[1]),R(b[0]),R(b[1]),c2,big?2:1);p.line(R(a[0])-1,R(a[1]),R(b[0])-1,R(b[1]),c1);if(big)for(const k of[.2,.5,.8]){const q=[lerp(a[0],b[0],k),lerp(a[1],b[1],k)];p.line(R(q[0]-3),R(q[1]+1),R(q[0]+2),R(q[1]-1),c2)}}
  if(f.mole){const a=at(-.5,.56);p.rect(R(a[0]),R(a[1]),big?3:2,big?3:2,num('#24120f'))}
  /* beard and moustache */
  const jb=(x,y,k)=>hairT(x,y,k-.05);
  if(f.beard){const L=[0,.1,.34,.72][f.beard];for(let y=Math.floor(cy+.42*U);y<cy+(chin+L)*U;y++){const v=(y-cy)/U,w=v<chin-.1?half(v)+.05:(half(chin-.1)+.05)*Math.sqrt(Math.max(0,1-Math.pow((v-chin+.1)/(L+.14),2)));for(let x=Math.ceil(cx-w*U);x<=cx+w*U;x++){const u=(x-cx)/U,a=Math.abs(u);const line=v>moY-.18?0:lerp(.98,.62,clamp((v-.42)/(moY-.6),0,1))*w;if(a<line)continue;if(Math.abs(v-moY-.03)<.09&&a<mw/U*.95&&(o.open||v<moY+.09))continue;if(v<moY-.18&&a<.5&&a<line)continue;if((h2(x,y,9)<.2)&&(a>w-.09||v>chin+L-.1))continue;jb(x,y,-.05-u*.34-(v-moY)*.18)}}}
  if(f.moustache||f.beard>1){const q=f.moustache||1,ln=q===2?.5:.36;for(let i=-1;i<=1;i+=.4/U){const x=mx+i*ln*U,y=my-.15*U+Math.abs(i)*(q===2?.1:.08)*U-(q===2&&Math.abs(i)>.75?(Math.abs(i)-.75)*.5*U:0),h=(1-Math.abs(i)*.7)*.13*U+1;for(let j=0;j<h;j++)jb(R(x),R(y+j-h*.3),.05-i*.25-j/h*.35)}}
  /* hair in front */
  if(f.scarf){const sc=SCARFC[f.scarf];for(let y=Math.floor(cy-1.32*U);y<cy+1.95*U;y++){const v=(y-cy)/U,ow=v<0?(W+.2)*Math.sqrt(Math.max(0,1-Math.pow(-v/1.32,2.4))):v<1.2?W+.2-v*.1:W+.08+(v-1.2)*.55,iw=v<-.62?0:v<.3?W*.93*Math.sqrt(Math.max(0,1-Math.pow(Math.min(0,v-.2)/.84,2))):v<1.18?lerp(W*.93,.3,Math.pow((v-.3)/.88,2.2)):0;for(let x=Math.ceil(cx-ow*U);x<=cx+ow*U;x++){const u=(x-cx)/U;if(Math.abs(u)<iw)continue;const fold=Math.sin(u*9+v*5+Math.abs(u)*6)*.1;p.tone(x,y,sc,clamp(.55-u*.38-(v+.2)*.14+fold-(Math.abs(u)<iw+.08?.22:0),0,.99),.5)}}if(big&&f.scarf>2)for(let i=0;i<26;i++){const a=(h2(i,1)*2-1)*1.05,b=-1.25+h2(i,2)*2.6,x=R(cx+a*U),y=R(cy+b*U);if(p.get(x,y)&&sc.includes(p.get(x,y))&&sc.includes(p.get(x+1,y+1)))p.rect(x,y,2,2,sc[f.scarf===4?0:3])}}
  else if(!f.bald){const ST=fem?[[.5,.1,1],[.42,-.3,1],[.62,.45,0],[.45,0,1],[.6,0,0],[.36,.3,1],[.7,-.2,0]][f.hair]:[[.62,.3,0],[.5,.5,0],[.74,0,0],[.56,-.4,1],[.46,.15,1],[.8,.2,0],[.55,-.1,1]][f.hair];const[lo,part,fr]=ST,vol=(fem?.15:.09)+(f.hair===3?.05:0);
    for(let y=Math.ceil(cy-(1.12+vol-.03)*U);y<cy+.5*U;y++){const v=(y-cy)/U,ow=v<0?(W+vol*.8)*Math.sqrt(Math.max(0,1-Math.pow(-v/(1.12+vol),2.6))):W+vol*.7-(v)*.25;for(let x=Math.ceil(cx-ow*U);x<=cx+ow*U;x++){const u=(x-cx)/U,a=Math.abs(u);const wave=(vn(x*.35,3,f.hair)-.5)*.14,edge=-lo+wave+(fr?.2*Math.pow(clamp(Math.abs(u-part)/.8,0,1),1.4)*2.2:.16*(u*part>0?1:-.4)*a*2);const side=a>W*(fem?.86:.9)&&v<(fem?.5:.22+(f.hair%3)*.07);if(!(v<edge||side))continue;if(v>-.1&&!fem&&h2(x,y,4)<.25)continue;const hl=Math.exp(-Math.pow((v+.86+u*u*.35)/.11,2))*.4;hairT(x,y,.06-u*.42+hl-(v>edge-.07&&!side?.32:0)-(side?.2:0))}}}
  else{for(const s of[-1,1])for(let y=Math.floor(cy-.42*U);y<cy+.22*U;y++){const v=(y-cy)/U,w=half(v);for(let x=0;x<.11*U;x++){const X=R(cx+s*(w*U-x+.5));if(h2(X,y,3)>.2)hairT(X,y,-.1-s*.25)}}if(big)p.ell(cx-.34*U,cy-.78*U,.15*U,.07*U,skin[5])}
  /* glasses */
  if(f.glasses){const g=num('#17130f'),gl=num('#8b9a94'),r=(f.glasses===2?.24:.21)*U;for(const s of[-1,1]){const[ex,ey]=at(s*eyX,.02);if(f.patch&&s===1)continue;for(let a=0;a<6.3;a+=.6/r){let X=Math.cos(a),Y=Math.sin(a);if(f.glasses===2){const q=Math.max(Math.abs(X),Math.abs(Y));X/=q;Y/=q*1.25}p.set(R(ex+X*r),R(ey+Y*r),g);if(big)p.set(R(ex+X*(r-.9)),R(ey+Y*(r-.9)),g)}if(big){p.line(R(ex-r*.5),R(ey-r*.1),R(ex-r*.1),R(ey-r*.55),gl);p.line(R(ex-r*.5)+1,R(ey-r*.1)+1,R(ex-r*.1)+2,R(ey-r*.55)+1,gl)}p.line(R(ex+s*r),R(ey-1),R(cx+s*W*U),R(ey-.06*U),g,1)}p.line(R(cx-eyX*U+r),R(cy),R(cx+eyX*U-r),R(cy),g);if(big)p.line(R(cx-eyX*U+r),R(cy)-1,R(cx+eyX*U-r),R(cy)-1,g)}
  if(m==='fear'&&big)for(const q of[[-.7,-.45],[.62,-.55],[.74,.1]]){const a=at(...q);p.rect(a[0],a[1],1,2,num('#d8e4e0'));p.set(a[0],a[1]+2,num('#8fa6a6'))}
  if(m==='sad'&&o.tear&&big){const a=at(-eyX-.03,.3);p.rect(a[0],a[1],1,4,num('#cfe0e0'));p.set(a[0]-1,a[1]+3,num('#a9c2c4'))}}
/** Shoulders and what is worn. */
function paintCoat(p,f,U,cx,cy){const c=COATC[f.coatc],kid=f.age<16,sw=(kid?1.35:f.sex==='f'?1.7:2.05)*U*(.94+f.w*.03),y0=cy+(kid?1.28:1.4)*U,R=Math.round;
  for(let y=Math.floor(y0-.28*U);y<p.h;y++){const v=(y-y0)/U,w=v<0?sw*lerp(.36,.6,smooth(v/.28+1)):sw*Math.min(1,.6+.4*Math.sqrt(Math.min(1,v/.62)));for(let x=Math.ceil(cx-w);x<=cx+w;x++){const u=(x-cx)/sw;if(v<.1&&Math.abs(u)<.2-(v+.28)*.26)continue;const fold=(fbm(x*.09,y*.05,f.coat)-.5)*.55;p.tone(x,y,c,clamp(.56-u*.4+fold-(v>1?.1:0),0,.99),.6)}}
  const dk=c[0],lt=c[3],L=(a,b,q,d,k,w)=>p.line(R(cx+a*U),R(y0+b*U),R(cx+q*U),R(y0+d*U),k,w);
  switch(f.coat){case 0:L(-.42,-.2,-.1,.75,dk,2);L(.42,-.2,.1,.75,dk,2);L(0,.75,0,3,dk);for(let i=0;i<3;i++)p.ell(cx+.14*U,y0+(1+i*.4)*U,1.6,1.6,lt);break;
    case 1:/* fur collar */for(let a=-1;a<=1;a+=.03)p.ell(cx+a*.78*U,y0+(.02-Math.abs(a)*.02+(1-Math.abs(a))*.42)*U,.2*U,.2*U,(x,y,i,j)=>p.tone(x,y,HAIRC[f.coatc%2?'grey':'fair'],clamp(.55-i*.25-j*.3+(h2(x,y,2)-.5)*.7,0,.99),.4));break;
    case 2:/* scarf */for(let a=-1;a<=1;a+=.03)p.ell(cx+a*.62*U,y0+(-.12+(1-a*a)*.24)*U,.17*U,.18*U,(x,y,i,j)=>p.tone(x,y,SCARFC[1+f.coatc%5],clamp(.55-j*.35-a*.25+((x+y)%5<1?-.25:0),0,.99),.3));p.rect(cx+.2*U,y0+.2*U,.3*U,1.1*U,SCARFC[1+f.coatc%5][1]);for(let i=0;i<.3*U;i+=2)p.rect(cx+.2*U+i,y0+1.3*U,1,3,SCARFC[1+f.coatc%5][2]);break;
    case 3:/* shirt and tie */p.poly([[cx-.36*U,y0-.2*U],[cx+.36*U,y0-.2*U],[cx,y0+1.1*U]],num('#b8ae94'));p.poly([[cx-.36*U,y0-.2*U],[cx-.02*U,y0+.18*U],[cx-.3*U,y0+.36*U]],num('#d3c9ac'));p.poly([[cx+.36*U,y0-.2*U],[cx+.02*U,y0+.18*U],[cx+.3*U,y0+.36*U]],num('#8e856f'));p.poly([[cx-.08*U,y0+.1*U],[cx+.09*U,y0+.1*U],[cx+.13*U,y0+.8*U],[cx,y0+1*U],[cx-.12*U,y0+.8*U]],SCARFC[1+f.coatc%5][1]);L(-.44,-.2,0,1.15,dk,2);L(.44,-.2,0,1.15,dk,2);break;
    case 4:/* knit */for(let y=R(y0-.2*U);y<p.h;y+=3)for(let x=R(cx-sw*.9);x<cx+sw*.9;x+=4)if(p.get(x,y))p.line(x,y,x+1,y+1,c[1]);for(let a=-1;a<=1;a+=.04)p.ell(cx+a*.46*U,y0+(-.1+(1-a*a)*.2)*U,.12*U,.13*U,(x,y)=>p.tone(x,y,c,.75-a*.3-((x&1)?.2:0),.2));break;
    case 5:/* uniform */L(0,.1,0,3,dk,2);for(let i=0;i<4;i++)p.ell(cx-.16*U,y0+(.4+i*.4)*U,1.5,1.5,num('#b99a50'));p.rect(cx-.42*U,y0-.12*U,.84*U,.24*U,c[1]);p.rect(cx-.42*U,y0-.12*U,.84*U,1,lt);for(const s of[-1,1])p.rect(cx+s*.3*U-2,y0-.04*U,4,3,num('#9c3b2c'));break;
    default:/* shawl */for(const s of[-1,1])for(let i=0;i<1;i+=.02)p.ell(cx+s*(.9-i*.85)*U,y0+(-.05+i*1.2)*U,.24*U,.16*U,(x,y,a,b)=>p.tone(x,y,SCARFC[1+f.coatc%5],clamp(.55-s*.18-b*.3+(((x*2+y)%7)<2?-.2:0),0,.99),.4))}}
/** The traveller as the clerk sees them. */
const PW=104,PH=112;
const headPx=(f,m,o,k=1)=>{const w=Math.round(PW*k),h=Math.round(PH*k),p=new Px(w,h),U=(f.age<16?24:27)*k,cy=(f.age<16?56:47)*k;paintHead(p,f,U,w/2,cy,m,o);if(f.hat)paintHat(p,f,U,w/2,cy);p.outline(num('#0d0c0d'));p.d=dull(p.d);return p};
const headKey=(f,m,o,k)=>f.id+(f.old||'')+m+(o.open||0)+(o.blink||0)+(o.tear||0)+(o.look||0)+'x'+k;
function portrait(f,m='calm',o={},k=1){return kept('P'+headKey(f,m,o,k),()=>headPx(f,m,o,k).cv())}
/** The same head in the round: every point of the picture lies as deep as the skull, nose and coat of this one person, and is turned with them by [yaw] and [nod]. */
let TURN=null;
function portrait3(f,m,o,k,yaw,nod=0){const h=kept('H'+headKey(f,m,o,k),()=>{const p=headPx(f,m,o,k),{Z,half,U,cx,cy,chin}=p.deep,z=new Float32Array(p.w*p.h);for(let y=0;y<p.h;y++)for(let x=0;x<p.w;x++){const i=y*p.w+x;if(!p.d[i])continue;const u=(x+.5-cx)/U,v=(y+.5-cy)/U,e=1-(u/1.34)**2-((v+.08)/1.62)**2,hair=e>0?1.04*Math.sqrt(e):0,w=v<chin?half(v):0,in_=Math.abs(u)<w;let q=in_?v<-.35?Math.max(Z(u,v),hair):Z(u,v):hair*.8;if(v>chin-.2&&!in_){const c=1-(u/2.15)**2;q=Math.max(v<chin?q:0,(.25+.6*smooth((v-chin+.2)/.7))*Math.sqrt(Math.max(0,c)))}z[i]=(q-.3)*U}return{d:p.d,z,w:p.w,h:p.h,cx,cy,U}});
  const n=h.w*h.h;if(!TURN||TURN.c.width!==h.w||TURN.c.height!==h.h){const c=mk(h.w,h.h),im=new ImageData(h.w,h.h);TURN={c,im,o:new Uint32Array(im.data.buffer),b:new Float32Array(n)}}const{c,im,o:out,b}=TURN;out.fill(0);b.fill(-1e9);const ca=Math.cos(yaw),sa=Math.sin(yaw),sn=Math.sin(nod),W=h.w;
  for(let y=0,i=0;y<h.h;y++){const body=clamp(((y-h.cy)/h.U-1.25)/.5,0,1),a=1-body*.55,C=1+(ca-1)*a,S=sa*a;for(let x=0;x<W;x++,i++){const q=h.d[i];if(!q)continue;const X=x-h.cx,z=h.z[i],zr=z*C-X*S,X1=h.cx+X*C+z*S,Y1=Math.round(y-z*sn*a);if(Y1<0||Y1>=h.h)continue;const x0=Math.round(X1),x2=Math.round(X1+.55);for(let t=x0;t<=x2;t++){if(t<0||t>=W)continue;const j=Y1*W+t;if(zr>b[j]){b[j]=zr;out[j]=q}}}}
  // small gaps where the turned surface has been stretched
  for(let y=0;y<h.h;y++)for(let x=1;x<W-1;x++){const j=y*W+x;if(!out[j]){const r=out[j+1]?j+1:x<W-2&&out[j+2]?j+2:0;if(out[j-1]&&r)out[j]=out[b[j-1]<=b[r]?j-1:r];else if(y>0&&y<h.h-1&&out[j-W]&&out[j+W])out[j]=out[j-W]}}
  c.x.putImageData(im,0,0);return c}
/** the air of the pass: a little grey in every colour */
function dull(d,k=.26){const m={};for(let i=0;i<d.length;i++){const c=d[i];if(!c)continue;d[i]=m[c]??(m[c]=(()=>{const r=c&255,g=c>>8&255,b=c>>16&255,l=r*.34+g*.5+b*.16;return(255<<24|lerp(b,l*1.0+4,k)<<16|lerp(g,l*1.02,k)<<8|lerp(r,l,k))>>>0})())}return d}
/** Hats belong to people of the story. */
function paintHat(p,f,U,cx,cy){const k=f.hat;if(k==='cap'||k==='officer'){const c=k==='cap'?COATC[f.coatc]:[ramp('#141a16','#232c24','#36432f','#4f5e42'),ramp('#10131c','#1c2232','#2c3550','#45507a'),ramp('#18181a','#2a2a2e','#3e3e44','#5a5a62'),ramp('#1c150f','#33261a','#4c3a27','#6a5338'),ramp('#0d0e0e','#181a1a','#262928','#3a3e3c')][hash(f.id)%5];p.poly([[cx-1.12*U,cy-.62*U],[cx-1.3*U,cy-1.18*U],[cx-.6*U,cy-1.5*U],[cx+.6*U,cy-1.5*U],[cx+1.3*U,cy-1.18*U],[cx+1.12*U,cy-.62*U]],(x,y)=>p.tone(x,y,c,clamp(.55-(x-cx)/U*.35+(cy-1.1*U-y)/U*.5,0,.99),.5));p.poly([[cx-1.02*U,cy-.62*U],[cx+1.02*U,cy-.62*U],[cx+.8*U,cy-.42*U],[cx,cy-.34*U],[cx-.8*U,cy-.42*U]],num('#0f0d0d'));p.line(cx-.7*U,cy-.52*U,cx-.1*U,cy-.46*U,num('#4a463e'));const v=hash(f.id)%5;p.rect(cx-1.06*U,cy-.78*U,2.12*U,.16*U,k==='officer'?num(['#7a2a22','#24406a','#2f5a33','#6a5320','#55245a'][v]):c[0]);if(k==='officer'){const g=num(v===3?'#d8d0b8':'#c39a45');if(v%2){p.poly([[cx,cy-1.2*U],[cx+.2*U,cy-.98*U],[cx,cy-.76*U],[cx-.2*U,cy-.98*U]],g)}else{p.ell(cx,cy-.98*U,.2*U,.18*U,g);p.ell(cx,cy-.98*U,.1*U,.09*U,num('#6d251d'))}if(v>=2)p.rect(cx-.9*U,cy-.55*U,1.8*U,.05*U+1,g)}}
  if(k==='fur'){for(let y=cy-1.5*U;y<cy-.42*U;y++)for(let x=cx-1.2*U;x<cx+1.2*U;x++){const a=(x-cx)/U/1.2,b=(y-cy+.95*U)/U/.56;if(Math.pow(Math.abs(a),4)+Math.pow(Math.abs(b),4)<1-h2(x,y,1)*.16)p.tone(x,y,HAIRC.grey,clamp(.34-a*.25-b*.18+(h2(x>>1,y>>1,3)-.5)*.5,0,.99),.4)}}
  if(k==='brim'){p.ell(cx,cy-.66*U,1.6*U,.2*U,(x,y,a,b)=>p.tone(x,y,COATC[f.coatc],.5-a*.35-b*.3,.4));p.poly([[cx-.98*U,cy-.72*U],[cx-.86*U,cy-1.5*U],[cx-.2*U,cy-1.42*U],[cx+.5*U,cy-1.54*U],[cx+.9*U,cy-1.36*U],[cx+.98*U,cy-.72*U]],(x,y)=>p.tone(x,y,COATC[f.coatc],clamp(.6-(x-cx)/U*.4,0,.99),.5));p.rect(cx-.97*U,cy-.88*U,1.95*U,.14*U,num('#17120f'))}
  if(k==='hood'){const c=COATC[f.coatc];for(let y=Math.floor(cy-1.45*U);y<cy+1.7*U;y++){const v=(y-cy)/U,ow=v<0?1.3*Math.sqrt(Math.max(0,1-Math.pow(-v/1.45,2))):1.3+v*.1,iw=v<-.8?0:v<1.2?.92*Math.sqrt(Math.max(0,1-Math.pow((v-.25)/1.1,2))):0;for(let x=Math.ceil(cx-ow*U);x<=cx+ow*U;x++){const u=(x-cx)/U;if(Math.abs(u)<iw){if(v<-.15&&((x+y)&1||v<-.4))p.set(x,y,num('#120d0d'));continue}p.tone(x,y,c,clamp(.5-u*.36-(Math.abs(u)<iw+.12?.3:0)+Math.sin(u*7+v*3)*.07,0,.99),.5)}}}
  if(k==='beret'){const c=COATC[(f.coatc+3)%9];p.ell(cx+.22*U,cy-1.02*U,1.28*U,.46*U,(x,y,a,b)=>p.tone(x,y,c,clamp(.58-a*.4-b*.35,0,.99),.4));p.rect(cx+.16*U,cy-1.56*U,2,3,c[1])}
  if(k==='knit'){const c=SCARFC[1+f.coatc%5];for(let y=Math.floor(cy-1.55*U);y<cy-.5*U;y++){const v=(y-cy+.5*U)/U,hw=1.1*Math.sqrt(Math.max(0,1-Math.pow(v/1.05,2)));for(let x=Math.ceil(cx-hw*U);x<=cx+hw*U;x++){const u=(x-cx)/U;p.tone(x,y,c,clamp(.55-u*.35+(y>cy-.82*U?-.18:((x>>1)+(y>>1))%3===0?-.12:0),0,.99),.5)}}p.ell(cx,cy-1.62*U,.28*U,.24*U,(x,y,a,b)=>p.tone(x,y,SCARFC[4],clamp(.6-a*.3-b*.3+(h2(x,y,5)-.5)*.4,0,.99),.4))}
  if(k==='kalpak'){const hc=f.coatc%2?HAIRC.dark:HAIRC.grey;for(let y=Math.floor(cy-2.05*U);y<cy-.5*U;y++)for(let x=Math.floor(cx-1.06*U);x<cx+1.06*U;x++){const a=(x-cx)/U/1.06,b=(y-cy+1.28*U)/U/.78;if(Math.pow(Math.abs(a),6)+Math.pow(Math.abs(b),6)<1-h2(x,y,2)*.14)p.tone(x,y,hc,clamp(.4-a*.3-b*.12+(h2(x>>1,y>>1,4)-.5)*.5,0,.99),.4)}}
  if(k==='veil'){for(let i=0;i<14;i++){const a=-1.2+i*.185;p.ell(cx+Math.sin(a)*1.1*U,cy-Math.cos(a)*1.12*U,2.6,2.6,num(i&1?'#e8e0cc':'#c4707a'))}for(const s of[-1,1])for(let y=cy-.6*U;y<cy+2*U;y++)for(let x=0;x<.4*U;x++)if((x+R0(y))&1)p.set(cx+s*(1.02*U+x+Math.sin(y*.2)),y,num('#d8d2c4'))}}
const R0=Math.round;
/** The photograph on a paper: the same head, small, bare and brown. */
function photo(f,w=30,h=36){return kept('F'+f.id+(f.old||'')+w,()=>{const p=new Px(w,h),U=w*.335;for(let i=0;i<w*h;i++)p.d[i]=num(((i%w)+(i/w|0))%2?'#a39a80':'#ada488');const cy=f.age<16?h*.46:h*.42;paintHead(p,f,U,w/2,cy,'calm');
    // brown and faded, tone by tone
    for(let i=0;i<p.d.length;i++){const c=p.d[i],r=c&255,g=c>>8&255,b=c>>16&255,l=(r*.35+g*.5+b*.15)/255,q=Math.round(l*9)/9,s=.42;p.d[i]=(255<<24|(Math.min(255,lerp(q*225+16,b,s))|0)<<16|(Math.min(255,lerp(q*236+16,g,s))|0)<<8|(Math.min(255,lerp(q*245+18,r,s))|0))>>>0}return p.cv()})}
