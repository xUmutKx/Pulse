'use strict';
/* How the quilt and the dolls look. The engine's own stuffs for ground, skin, sand and lava are swapped for quilt, cloth, yarn and sleeve before its shader is made. */
const CLOTH=8,YARN=9,SLEEVE=12;
{const old=G3.prog,mark='if(K==1)gl=1.;';G3.prog=function(v,f){if(f.includes(mark)&&f.includes('sampler2DShadow'))f=f.replace(mark,`float fw=length(fwidth(W.xz));
if(K==3){vec2 p=W.xz/3.1;vec2 id=floor(p),f=fract(p);float a=h2(id+.5),b=h2(id+17.3);vec3 A,B;
if(W.x<0.){A=a<.2?vec3(.62,.07,.05):a<.38?vec3(.82,.30,.09):a<.56?vec3(.88,.68,.42):a<.72?vec3(.45,.07,.11):a<.86?vec3(.80,.42,.34):vec3(.85,.52,.10);B=a<.56&&a>.38?vec3(.66,.12,.08):vec3(.90,.78,.58);}
else{A=a<.2?vec3(.03,.17,.25):a<.38?vec3(.10,.34,.36):a<.56?vec3(.66,.72,.62):a<.72?vec3(.05,.09,.25):a<.86?vec3(.24,.44,.56):vec3(.19,.36,.14);B=a<.56&&a>.38?vec3(.05,.20,.34):vec3(.70,.80,.78);}
float q=.5,far=smoothstep(.10,.34,fw);vec2 g=f*7.;if(b<.22)q=0.;else if(b<.42){vec2 r=fract(g+vec2(.5*mod(floor(g.y),2.),0.))-.5;q=smoothstep(.30,.22,length(r));}else if(b<.60)q=smoothstep(.42,.5,abs(fract((f.x+f.y)*5.)-.5)*2.);else if(b<.80)q=(step(.5,fract(f.x*5.))+step(.5,fract(f.y*5.)))*.5;else{vec2 r=fract(f*4.)-.5;float an=atan(r.y,r.x),l=length(r);q=smoothstep(.03,.0,l-.20-.13*cos(an*5.));q*=smoothstep(.05,.09,l);}
q=mix(q,b<.22?0.:.3,far);vec3 k=mix(A,B,q*.85);vec2 e=min(f,1.-f);float d=min(e.x,e.y),al=e.x<e.y?f.y:f.x;
float w=sin(W.x*58.)*sin(W.z*58.);k*=1.+.10*w*(1.-smoothstep(.006,.03,fw));k*=.86+.26*fb(W.xz*.5);
k*=mix(.45,1.,smoothstep(.0,.05,d));float st=smoothstep(.050,.058,d)*smoothstep(.082,.074,d)*step(fract(al*8.),.58);k=mix(k,vec3(.93,.88,.76),st*(1.-far*.7));
vec2 t=e.x<e.y?vec2(f.x<.5?-1.:1.,0.):vec2(0.,f.y<.5?-1.:1.);n=normalize(n+vec3(t.x,0.,t.y)*smoothstep(.2,.0,d)*.75*(1.-far*.5)+vec3(fb(W.xz*1.1)-.5,0.,fb(W.zx*1.1+5.)-.5)*.35);c*=k;wrap=.25;}
else if(K==8||K==12){vec2 u=K==8?vec2(O.x+O.z*.6,O.y)*95.:vec2(atan(O.z,O.x)*7.,O.y*26.);float nr=clamp(1.7-dist*.075,0.,1.);float w=sin(u.x)*sin(u.y);c*=1.+(.15*w+.16*(vn(u*.33)-.5))*nr;n=normalize(n+vec3(cos(u.x),0.,cos(u.y))*.10*nr);wrap=.32;}
else if(K==9){vec2 u=vec2(O.x*40.+O.z*30.+O.y*22.,O.y*12.);float nr=clamp(1.8-dist*.075,0.,1.),w=sin(u.x);c*=.92+.24*w*nr;n=normalize(n+vec3(w,0.,-w)*.22*nr);wrap=.4;}
else `+mark);return old.call(this,v,f)}}

/* a colour laid over a whole part is multiplied in light, not in paint: this turns the one into the other */const LT=c=>[16,8,0].reduce((o,k)=>o|Math.round(Math.pow((c>>k&255)/255,2.2)*255)<<k,0);
const TEAM=[0xe2402f,0x3b82cf].map(LT),STEEL=[0xf0a890,0x9cc4ec].map(LT),PANTS=[0x8a3a34,0x34557e].map(LT),MUSLIN=[0xf6e4c4,0xe6bb8c,0xb07c58,0xefd2bc].map(LT),HAIR=[0xe8a030,0x6a4030,0xd0523e,0x4a4a5c,0xf0e4c8].map(LT),View={M:{},H:{},W:{},on:0};
View.build=function(){const M=this.M,f=()=>new Fig(),cream=0xf4e8cc,thr=0xfff4da;
  // a sleeve or a trouser leg, one long, one round its middle
  M.sleeve=f().L(0xffffff,[[.55,0],[1,.12],[1.06,.5],[.98,.86],[.6,1]],{k:SLEEVE,n:9}).done();
  M.skin=f().L(0xffffff,[[.55,0],[1,.14],[.94,.8],[.6,1]],{k:SLEEVE,n:8}).done();
  M.hand=f().B(0xffffff,0,0,0,.115,.125,.1,CLOTH,8,6).B(0xffffff,.09,.03,.02,.045,.06,.05,CLOTH,6,4).done();
  M.mitt=f().B(0xfff2d8,0,0,0,.18,.19,.16,YARN,10,7).B(0xfff2d8,.14,.04,.02,.07,.09,.07,YARN,6,5).P(0xffffff,0,-.13,0,.13,.13,.1,YARN,10).done();
  M.shoe=f().B(0x5a3a28,0,.02,.07,.13,.1,.2,CLOTH,9,6).X(0x2e1c14,0,-.05,.07,.2,.05,.36).X(thr,0,.1,.1,.1,.02,.03).done();
  // the body: a stuffed sack with a seam, in the colour of its side
  const sack=(w,d,o={})=>{const g=f().L(0xffffff,[[w*.55,-.34],[w*1.02,-.2],[w*1.06,0],[w*.9,.22],[w*.5,.36],[.1,.42]],{k:CLOTH,n:14,sz:d/w});for(let i=0;i<5;i++)g.X(thr,.012*(i&1?1:-1),-.2+i*.1,d*(1.02-.02*Math.abs(i-2)),.07,.02,.03,PLAIN,1,0,.5*(i&1?1:-1));return g};
  M.t_patch=sack(.3,.25).X(0xe8c060,.15,-.02,.215,.15,.16,.04,CLOTH,1,.5,.15).X(thr,.15,.065,.235,.1,.014,.02,PLAIN,1,.5,.15).done();
  M.t_needle=sack(.28,.23).P(0x6a4a2c,0,-.14,0,.305,.305,.07,CLOTH,14).X(0xd8b048,0,-.14,.26,.1,.09,.04,METAL).done();
  M.t_guard=sack(.34,.29).L(0xb8bcc4,[[.3,-.1],[.38,0],[.36,.16],[.2,.3]],{k:METAL,n:12,sz:.86}).done();
  M.t_shears=sack(.3,.25).X(0x3a3040,-.16,.05,0,.1,.5,.54,CLOTH,.9,0,-.45).done();
  M.t_sling=sack(.27,.23).X(0x8a6a3a,.3,-.16,.02,.14,.2,.24,CLOTH).B(0xe8c048,.3,-.04,.05,.05,.05,.05,GLOSS,7,5).B(0x58b070,.32,-.05,-.04,.05,.05,.05,GLOSS,7,5).done();
  M.t_cushion=sack(.34,.3).P(0x4a7a3a,0,-.2,0,.38,.36,.06,CLOTH,14).done();
  M.t_tailor=sack(.28,.23).X(cream,0,-.12,.2,.34,.42,.08,CLOTH,.8).X(0xf0c830,0,.2,.2,.06,.3,.05,PLAIN,1,0,.5).X(0xf0c830,-.05,.2,.2,.06,.3,.05,PLAIN,1,0,-.5).done();
  M.t_bolster=sack(.4,.36).P(cream,0,.06,0,.43,.42,.05,CLOTH,16).P(cream,0,-.1,0,.44,.44,.05,CLOTH,16).P(cream,0,.2,0,.39,.37,.05,CLOTH,16).done();
  // the head: muslin, two buttons that do not match, a sewn mouth
  M.head=f().B(0xffffff,0,0,0,.33,.33,.3,CLOTH,16,11).P(0x1c1a20,-.12,.05,.275,.075,.075,.04,GLOSS,12,PI/2).P(0x2a4a7a,.12,.05,.275,.06,.06,.04,GLOSS,12,PI/2).X(thr,-.12,.05,.3,.07,.016,.016,PLAIN,1,0,.8).X(thr,-.12,.05,.3,.07,.016,.016,PLAIN,1,0,-.8).X(thr,.12,.05,.3,.055,.014,.014,PLAIN,1,0,.8).X(thr,.12,.05,.3,.055,.014,.014,PLAIN,1,0,-.8)
    .B(0xe08070,-.2,-.07,.215,.05,.04,.03,CLOTH,7,5).B(0xe08070,.2,-.07,.215,.05,.04,.03,CLOTH,7,5).V(0x6a2a24,[[-.12,-.1,.268],[-.06,-.145,.272],[0,-.16,.27],[.06,-.145,.272],[.12,-.1,.268]],.012,PLAIN,5).X(0x6a2a24,-.06,-.145,.28,.014,.05,.014,PLAIN,1,0,-.3).X(0x6a2a24,0,-.16,.28,.014,.05,.014).X(0x6a2a24,.06,-.145,.28,.014,.05,.014,PLAIN,1,0,.3).done();
  const H=this.H,hair=(l)=>{const g=f();for(const[x,y,z,r,q]of l)g.B(0xffffff,x,y,z,r,q||r,r,YARN,8,6);return g.done()};
  this.hair=[hair([[0,.3,0,.18],[.17,.25,0,.15],[-.17,.25,0,.15],[0,.26,-.17,.17],[.1,.3,.14,.11],[-.08,.31,.15,.1]]),hair([[0,.4,0,.09,.16],[.07,.38,-.05,.08,.15],[-.07,.38,.03,.08,.15],[0,.28,-.06,.18,.1]]),hair([[.3,.1,-.03,.13],[-.3,.1,-.03,.13],[0,.27,-.06,.24,.13],[.36,-.04,-.03,.1],[-.36,-.04,-.03,.1]]),hair([[0,.25,-.05,.27,.15],[0,.1,-.2,.22],[0,-.08,-.24,.16],[.14,.25,.16,.1],[0,.27,.19,.1]]),hair([[-.2,.25,.05,.1],[-.06,.32,.06,.1],[.08,.32,.06,.1],[.21,.24,.05,.1],[0,.3,-.12,.17]])];
  H.patch=f().P(0xffffff,0,.17,0,.318,.29,.1,CLOTH,16).B(0xffffff,.3,.13,-.1,.08,.05,.08,CLOTH,7,5).X(0xffffff,.38,.02,-.12,.05,.2,.1,CLOTH,.5,0,.4).done();
  H.needle=f().L(0xc8ccd4,[[.34,.1],[.33,.16],[.27,.38],[.2,.45],[0,.47]],{k:METAL,n:14}).P(0xd8b048,0,.11,0,.36,.36,.05,METAL,16).done();// a thimble
  H.guard=f().L(0xd8a838,[[.36,.02],[.35,.1],[.29,.36],[.2,.45],[0,.47]],{k:METAL,n:14}).P(0xffffff,0,.56,0,.03,.09,.24,YARN,8).done();
  H.shears=f().B(0x3a3040,0,.1,-.03,.35,.33,.34,CLOTH,14,8,.55).X(0xffffff,0,.16,.27,.5,.07,.1,CLOTH).done();
  H.sling=f().B(0xffffff,0,.06,-.02,.35,.34,.33,YARN,14,8,.52).P(cream,0,.1,-.01,.36,.36,.09,YARN,14).B(cream,0,.45,0,.1,.1,.1,YARN,8,6).done();
  {const g=f().B(0xd23c30,0,.27,0,.3,.17,.28,CLOTH,14,8);for(let i=0;i<7;i++){const a=i*.9+.3,x=Math.cos(a)*.16,z=Math.sin(a)*.15;g.V(0xd0d4dc,[[x,.38,z],[x*1.5,.58,z*1.5]],.012,METAL,5).B([0xf0d040,0x60c0e0,0xf4f4f4,0x70c060][i%4],x*1.5,.6,z*1.5,.04,.04,.04,GLOSS,7,5)}for(let i=0;i<5;i++)g.X(0x3f7a38,Math.cos(i*1.257)*.1,.44,Math.sin(i*1.257)*.1,.16,.02,.06,CLOTH,1,-i*1.257);H.cushion=g.done()}
  const rim=x=>[...Array(13)].map((_,i)=>[x+Math.cos(i/12*TAU)*.1,.05+Math.sin(i/12*TAU)*.1,.325]);H.tailor=f().V(0xd8b048,rim(-.12),.014,METAL,5).V(0xd8b048,rim(.12),.014,METAL,5).P(0xffffff,0,.34,-.02,.2,.17,.2,CLOTH,14).P(0xffffff,0,.25,-.02,.34,.34,.03,CLOTH,16).P(0xf0c830,0,.28,-.02,.21,.21,.05,PLAIN,14).done();
  H.bolster=f().L(0xffffff,[[.35,.06],[.33,.2],[.24,.38],[.14,.52],[.05,.64]],{k:CLOTH,n:14}).P(cream,0,.08,0,.37,.37,.1,YARN,14).B(cream,0,.68,0,.1,.1,.1,YARN,9,7).done();
  // what they hold, standing along Y from the hand
  const W=this.W;W.needle=f().P(0xd4d8e0,0,.75,0,.045,.04,2.2,METAL,8).P(0xd4d8e0,0,2.02,0,.04,.002,.45,METAL,8).X(0xd4d8e0,-.04,-.5,0,.025,.34,.05,METAL).X(0xd4d8e0,.04,-.5,0,.025,.34,.05,METAL).B(0xd4d8e0,0,-.68,0,.055,.05,.04,METAL,8,5).V(0xffffff,[[0,-.5,0],[.16,-.62,.1],[.2,-.85,.05],[.05,-.98,-.06]],.022,YARN,5).done();
  W.guard=f().P(0xd4d8e0,0,.42,0,.022,.016,.8,METAL,7).P(0xd4d8e0,0,.86,0,.016,.001,.16,METAL,7).B(0xffffff,0,-.06,0,.1,.1,.1,GLOSS,10,7).done();
  W.button=f().P(0xffffff,0,0,0,.56,.56,.1,GLOSS,22,PI/2);for(const a of[0,1,2,3]){const x=(a&1?1:-1)*.13,y=(a&2?1:-1)*.13;W.button.P(0x2a1a14,x,y,0,.06,.06,.108,PLAIN,10,PI/2)}W.button.X(thr,0,0,.055,.36,.035,.03,YARN,1,0,PI/4).X(thr,0,0,.055,.36,.035,.03,YARN,1,0,-PI/4);{const g=W.button;for(let i=0;i<22;i++){const a=i/22*TAU;g.B(0xffffff,Math.cos(a)*.53,Math.sin(a)*.53,.03,.085,.085,.06,GLOSS,5,4)}}W.button=W.button.done();
  W.shears=f().X(0xcfd4dc,.03,.95,0,.2,1.3,.045,METAL,.12).P(0x8a8e96,0,.28,0,.07,.07,.09,METAL,10,PI/2);{const g=W.shears,l=[];for(let i=0;i<=12;i++){const a=i/12*TAU;l.push([Math.sin(a)*.15-.05,-.06+Math.cos(a)*.24,0])}g.V(0xf08a28,l,.04,GLOSS,7).V(0xf08a28,[[-.02,.16,0],[0,.34,0]],.05,GLOSS,7);W.shears=g.done()}
  W.sling=f().P(0xb07a40,0,.1,0,.03,.025,.6,OAK,8).B(0xb07a40,0,.48,0,.11,.14,.05,OAK,10,6).B(0xe8c048,0,.48,.05,.08,.08,.03,GLOSS,9,5).done();
  W.cushion=f().P(0xc89050,0,.1,0,.22,.22,.08,OAK,14).P(0xffffff,0,.42,0,.17,.17,.58,YARN,14).P(0xc89050,0,.76,0,.18,.27,.14,OAK,14).P(0x2a1a14,0,.835,0,.17,.17,.01,PLAIN,12).done();
  W.tailor=f().P(0xe0e4ec,0,.3,0,.022,.002,.9,METAL,7).X(0xe0e4ec,0,-.16,0,.05,.16,.02,METAL).V(0xffffff,[[0,-.2,0],[-.1,-.35,.04],[.02,-.46,.02]],.016,YARN,5).done();
  W.bolster=f().P(0xd09a58,0,1.25,0,.2,.2,1.7,OAK,14).P(0x9a6434,0,.2,0,.07,.09,.44,OAK,10).P(0x9a6434,0,2.28,0,.09,.07,.38,OAK,10).done();
  M.fluff=f().B(0xfffaf0,0,0,0,.1,.09,.09,YARN,6,5).B(0xfffaf0,.08,.04,.02,.07,.07,.07,YARN,6,4).B(0xfffaf0,-.06,.05,.04,.06,.06,.06,YARN,6,4).done();
  /* what flies out of a tear: a tuft, not a ball */Bits.m=f().B(0xffffff,0,0,0,.72,.6,.66,YARN,6,5).B(0xffffff,.5,.2,.1,.5,.46,.5,YARN,6,4).B(0xffffff,-.44,.26,.2,.48,.42,.44,YARN,6,4).B(0xffffff,.05,-.1,-.5,.5,.44,.42,YARN,6,4).done({shade:false});
  M.thread=f().P(0xffffff,0,.5,0,1,1,1,GLOW,5).done({shade:false});
  M.shot=f().P(0xffffff,0,0,0,.2,.2,.07,GLOSS,14).B(0x2a1a14,.05,.04,.05,.03,.02,.03,PLAIN,5,4).B(0x2a1a14,-.05,.04,-.05,.03,.02,.03,PLAIN,5,4).done();
  {const g=f().B(0xd23c30,0,0,0,.34,.27,.34,CLOTH,12,8);for(let i=0;i<14;i++){const a=i*2.4,y=1-(i+.5)/7,r=Math.sqrt(1-y*y),d=[r*Math.cos(a),y*.8,r*Math.sin(a)];g.V(0xd0d4dc,[d.map(v=>v*.25),d.map(v=>v*.5)],.014,METAL,5).B([0xf0d040,0x60c0e0,0xf4f4f4,0x70c060][i%4],d[0]*.52,d[1]*.52,d[2]*.52,.045,.045,.045,GLOSS,6,4)}M.bomb=g.done()}
  M.ring=f();{const l=[];for(let i=0;i<=28;i++){const a=i/28*TAU;l.push([Math.cos(a),0,Math.sin(a)])}for(let i=0;i<28;i+=2)M.ring.V(0xffffff,[l[i],l[i+1]],.05,GLOW,5);M.ring=M.ring.done({shade:false})}
  // ---- the place: a bed quilt, its pillows, a zip down the middle, spools for trees
  M.land=f().land(112,76,Ground,()=>0xffffff,GROUND).done();
  /* a pillow: |x|^4 + |z|^4 + (y/h)^2 = 1, its corners drawn out a little, piping along the edge */
  const pil=(c,c2)=>{const g=f(),N=36,Q=16,F=p=>p[0]**4+p[2]**4+(p[1]/.36)**2,P=(i,j)=>{const a=i/N*TAU,b=j/Q*PI,d=[Math.sin(b)*Math.cos(a),Math.cos(b)*.5,Math.sin(b)*Math.sin(a)];let lo=0,hi=4;for(let k=0;k<22;k++){const m=(lo+hi)/2;if(F(d.map(v=>v*m))>1)hi=m;else lo=m}const o=d.map(v=>v*lo),n=[4*o[0]**3,2*o[1]/.13,4*o[2]**3],l=Math.hypot(...n)||1;return[o,n.map(v=>v/l)]};
    for(let j=0;j<Q;j++)for(let i=0;i<N;i++){const a=P(i,j),b=P(i+1,j),d=P(i+1,j+1),e=P(i,j+1),x=(a[0][0]+d[0][0])/2;g.ink(Math.abs(Math.floor((x+1)*6))%2?c2:c,CLOTH);g.quad(b[0],a[0],e[0],d[0],[b[1],a[1],e[1],d[1]])}
    const l=[];for(let i=0;i<=N;i++)l.push(P(i,Q/2)[0]);return g.V(c2,l,.022,YARN,6).done()};
  M.pil=[pil(0xf0e2c4,0xc86a58),pil(0xeee6d2,0x6a8fae),pil(0xe6c27a,0xf4e8cc),pil(0xd6a0a4,0xf4e0dc)];
  const spool=c=>{const g=f().P(0xc89050,0,.18,0,.8,.72,.36,OAK,18).P(0xc89050,0,1.5,0,.26,.26,2.6,OAK,12).P(0xc89050,0,2.62,0,.66,.74,.3,OAK,18);g.L(c,[[.3,.36],[.66,.42],[.74,.9],[.62,1.5],[.72,2.1],[.66,2.44],[.3,2.48]],{k:YARN,n:18,wob:0});return g};
  M.tree=[0x6f9a4a,0xd88a3a,0x4a8a86].map((c,i)=>{const g=spool([0xe0c060,0xa03a48,0xe8dcc0][i]);for(let j=0;j<13;j++){const a=j*2.4,r=j<7?1.15:j<11?.7:.15,y=j<7?3.3:j<11?4.15:4.75;g.B(c,Math.cos(a)*r,y+Math.sin(j*5)*.14,Math.sin(a)*r,.72,.68,.72,YARN,10,7)}return g.done()});
  M.bigb=f().P(0xffffff,0,.1,0,1.5,1.46,.26,GLOSS,30).P(0xffffff,0,.24,0,1.5,1.36,.06,GLOSS,30);{const g=M.bigb;for(const a of[0,1,2,3])g.P(0x241812,(a&1?1:-1)*.36,.235,(a&2?1:-1)*.36,.17,.17,.09,PLAIN,14);g.X(thr,0,.3,0,1.1,.07,.1,YARN,1,PI/4).X(thr,0,.3,0,1.1,.07,.1,YARN,1,-PI/4);M.bigb=g.done()}
  M.pin=f().P(0xd0d4dc,0,1.3,0,.045,.045,3.2,METAL,8).B(0xffffff,0,3,0,.3,.3,.3,GLOSS,14,10).done();
  {const g=f();for(let i=0;i<44;i++){const z=-22+i*1,s=i&1?1:-1,y=Ground(s*.12,z)+.07;if(!i)for(let k=0;k<44;k++){const a=-22.5+k,b=a+1;g.ink(0x1e1620,PLAIN).quad([-.36,Ground(-.36,a)+.045,a],[-.36,Ground(-.36,b)+.045,b],[.36,Ground(.36,b)+.045,b],[.36,Ground(.36,a)+.045,a])}g.X(0xd8b048,s*.14,y+.05,z,.42,.14,.5,METAL,.86)}for(let i=0;i<44;i++)for(const s of[-1,1]){const z=-22+i,a=[s*.34,Ground(s*.34,z-.5)+.05,z-.5],b=[s*1.0,Ground(s*1,z-.5)+.045,z-.5],c=[s*1,Ground(s*1,z+.5)+.045,z+.5],d=[s*.34,Ground(s*.34,z+.5)+.05,z+.5];g.ink(0x3a2e3c,CLOTH);if(s>0)g.quad(a,d,c,b);else g.quad(a,b,c,d)}
    const y=Ground(0,-14);g.X(0xe8c050,0,y+.3,-14,.7,.3,.9,METAL,.8).V(0xe8c050,[[0,y+.42,-13.7],[0,y+.5,-12.9],[.2,y+.3,-12.4],[0,y+.22,-11.9],[-.2,y+.3,-12.4],[0,y+.5,-12.9]],.07,METAL,7);M.zip=g.done()}
  this.scene=[];const put=(m,x,z,ry,s,tint=0xffffff,y=0)=>this.scene.push([m,x,Ground(x,z)+y,z,ry,s,tint]);Sim.props.length=0;
  for(const[x,z,i,s]of[[-13,11,0,1],[-22,3,1,1.1],[-9,-14,2,.95],[12,-12.5,0,1.05],[22,-3,2,1.1],[9,14,1,.95],[-25,-13,0,1.25],[25,14,0,1.2]]){put(M.tree[i],x,z,x,s);Sim.props.push({x,z,r:.75*s,h:3.2*s})}
  for(const[x,z,c,s]of[[-17,-9,0xe8c048,1.1],[17,9.5,0xe86a50,1.15],[-5,16,0x58b0a0,.8],[6,-16.5,0xf0e4cc,.85]])put(M.bigb,x,z,x*.7,s,LT(c));
  for(const[x,z,c,r]of[[-19,15,0xf0d040,.25],[-20.5,14,0xe85848,-.2],[19,-15,0x60c0e0,.2],[20.6,-14.2,0xf4f4f4,-.3],[2.6,-18,0xe85848,.15],[-2.4,-18.4,0x70c060,-.2]])this.scene.push([M.pin,x,Ground(x,z)-.3,z,0,1,LT(c),r]);
  for(let i=0;i<22;i++){const a=i/22*TAU+.14,x=Math.cos(a)*(44+(i%3)*4),z=Math.sin(a)*(32+(i%2)*4);put(M.pil[i%4],x,z,a*2.3+i,11+(i*7%5)*1.4,0xffffff,1.5+(i%3)*1.2)}
};
// a limb from a to b, as thick as r; its front looks along f
const _f=[0,0,1];
function limb(m,p,a,b,r,tint,glow=0,l0=0){a*=3;b*=3;let x=p[b]-p[a],y=p[b+1]-p[a+1],z=p[b+2]-p[a+2],l=Math.sqrt(x*x+y*y+z*z)||1e-5;x/=l;y/=l;z/=l;rod(m,p[a],p[a+1],p[a+2],x,y,z,r,l0||l,r,tint,glow)}
function rod(m,px,py,pz,x,y,z,sx,sy,sz,tint,glow){/* X = Y × front, then front again */let ax=y*_f[2]-z*_f[1],ay=z*_f[0]-x*_f[2],az=x*_f[1]-y*_f[0],q=Math.sqrt(ax*ax+ay*ay+az*az);if(q<.05){ax=y*0-z*1;ay=z*0-x*0;az=x*1-y*0;q=Math.sqrt(ax*ax+ay*ay+az*az)||1}ax/=q;ay/=q;az/=q;const fx=ay*z-az*y,fy=az*x-ax*z,fz=ax*y-ay*x;G3.raw(m,[ax*sx,x*sy,fx*sz,px,ay*sx,y*sy,fy*sz,py,az*sx,z*sy,fz*sz,pz],tint,glow,Math.max(m.r*sx,m.r*sy))}
View.doll=function(u){const M=this.M,p=u.p,K=u.K,s=K.s,id=K.id,T=TEAM[u.side],skin=MUSLIN[u.skin],fl=u.flash>0?u.flash*.55:0,pants=PANTS[u.side];_f[0]=-Math.sin(u.yaw);_f[1]=0;_f[2]=-Math.cos(u.yaw);
  if(u.dead||u.down){/* lying down, the front is the side its arms and legs bend to */const a=p[HL*3]+p[HR*3]-2*p[3],b=p[HL*3+1]+p[HR*3+1]-2*p[4],c=p[HL*3+2]+p[HR*3+2]-2*p[5];_f[0]=_f[0]*.6+a*.2;_f[1]=b*.2;_f[2]=_f[2]*.6+c*.2;const l=Math.hypot(..._f)||1;_f[0]/=l;_f[1]/=l;_f[2]/=l}
  const big=id==='bolster'?1.25:1,ar=.1*s*big,lr=.12*s*big,bx=p[3]-p[6],by=p[4]-p[7],bz=p[5]-p[8],bl=Math.sqrt(bx*bx+by*by+bz*bz)||1;
  rod(M['t_'+id],(p[3]+p[6])/2,(p[4]+p[7])/2,(p[5]+p[8])/2,bx/bl,by/bl,bz/bl,s,s,s,T,fl);
  let x=p[0]-p[3],y=p[1]-p[4],z=p[2]-p[5],l=Math.sqrt(x*x+y*y+z*z)||1;x/=l;y/=l;z/=l;rod(M.head,p[0],p[1],p[2],x,y,z,s,s,s,skin,fl);if(this.H[id])rod(this.H[id],p[0],p[1],p[2],x,y,z,s,s,s,id==='needle'||id==='guard'?STEEL[u.side]:T,fl);if(id==='patch'||id==='tailor'||id==='shears')rod(this.hair[u.hair],p[0],p[1]-(id==='patch'?0:y*.08*s),p[2],x,y,z,s*.98,s*.9,s*.98,HAIR[(u.hair+u.skin)%5],fl);
  // shoulders and hips stand out from the spine, across the front
  const kx=by/bl*_f[2]-bz/bl*_f[1],ky=bz/bl*_f[0]-bx/bl*_f[2],kz=bx/bl*_f[1]-by/bl*_f[0],kq=Math.hypot(kx,ky,kz)||1,A=this.tmp||(this.tmp=new Float32Array(6));
  for(const[sg,e,h,k,f]of[[1,EL,HL,KL,FL],[-1,ER,HR,KR,FR]]){const sx=kx/kq*sg,sy=ky/kq*sg,sz=kz/kq*sg,w=.27*s*big,v=.13*s*big;const P=(o,i,a,b,c)=>{A[0]=a;A[1]=b;A[2]=c;A[3]=p[i*3];A[4]=p[i*3+1];A[5]=p[i*3+2]};
    P(0,e,p[3]+sx*w+bx/bl*.07*s,p[4]+sy*w+by/bl*.07*s,p[5]+sz*w+bz/bl*.07*s);limb(M.sleeve,A,0,1,ar*1.12,T,fl);limb(M.skin,p,e,h,ar*.92,skin,fl);
    P(0,k,p[6]+sx*v,p[7]+sy*v,p[8]+sz*v);limb(M.sleeve,A,0,1,lr*1.1,pants,fl);limb(M.sleeve,p,k,f,lr*.95,pants,fl);
    const i=h*3,j=e*3,a=p[i]-p[j],b=p[i+1]-p[j+1],c=p[i+2]-p[j+2],q=Math.hypot(a,b,c)||1;rod(id==='patch'?M.mitt:M.hand,p[i]+a/q*.06*s,p[i+1]+b/q*.06*s,p[i+2]+c/q*.06*s,a/q,b/q,c/q,s*big,s*big,s*big,id==='patch'?T:skin,fl);
    const m=f*3,n=k*3,g=p[m]-p[n],o=p[m+1]-p[n+1],r=p[m+2]-p[n+2],t=Math.hypot(g,o,r)||1;rod(M.shoe,p[m],p[m+1],p[m+2],-g/t*.5,-o/t*.5+.5,-r/t*.5,s*big,s*big,s*big,0xffffff,fl)}
  if(this.W[id]&&!(u.dead&&u.pop)){const a=HR*3,b=TIP*3,d=p[b]-p[a],e=p[b+1]-p[a+1],f=p[b+2]-p[a+2],q=Math.hypot(d,e,f)||1,c=id==='bolster'?1:s;rod(this.W[id],p[a],p[a+1],p[a+2],d/q,e/q,f/q,c,c,c,0xffffff,0)}
  if(id==='guard'){const i=HL*3;rod(this.W.button,p[i]+_f[0]*.14*s,p[i+1]+_f[1]*.14*s,p[i+2]+_f[2]*.14*s,_f[0]*.12,1,_f[2]*.12,s,s,s,STEEL[u.side],fl*.5)}
  const hurt=1-u.hp/K.hp;if(hurt>.4){rod(M.fluff,(p[3]*.6+p[6]*.4)+_f[0]*.25*s*big,(p[4]*.6+p[7]*.4)+_f[1]*.25*s,(p[5]*.6+p[8]*.4)+_f[2]*.25*s*big,bx/bl,by/bl,bz/bl,s*(.8+hurt),s*(.8+hurt),s*(.8+hurt),0xffffff,0);if(hurt>.72)rod(M.fluff,p[0]+kx/kq*.24*s,p[1]+.16*s,p[2]+kz/kq*.24*s,0,1,0,s*1.1,s*1.1,s*1.1,0xffffff,0)}
  if(u.sewn&&!u.dead){const c=s*1.02;for(let i=0;i<3;i++){const a=p[3]+_f[0]*.27*s,b=p[4]-.02-i*.09*s,d=p[5]+_f[2]*.27*s;rod(M.thread,a-kx/kq*.1*c,b,d-kz/kq*.1*c,kx/kq,.5,kz/kq,.018*s,.2*c,.018*s,0xffe070,0)}}
};
const ENV={sun:[-.52,.62,.46],sunC:0xffdcae,power:2.15,sky:[0x3f93de,0xffe0b4,0xc88a78],amb:[0xa9b4dc,0x8a6a62],ambK:.86,fog:[0xf0c49c,.0068],cloud:0,time:0,wind:[.25,.15],far:170,shade:30,at:[0,0,0]};
View.draw=function(cam,time,o={}){ENV.time=time;ENV.at=o.at||[cam.tx||0,0,cam.tz||0];ENV.shade=clamp((cam.d||20)*1.05,14,36);G3.begin(cam,ENV);const M=this.M;if(!o.bare){G3.put(M.land,0,0,0);G3.put(M.zip,0,0,0);for(const s of this.scene){if(s[7])rod(s[0],s[1],s[2],s[3],Math.sin(s[7]),1,Math.cos(s[7]*3)*.15,1,1,1,s[6],0);else G3.put(s[0],s[1],s[2],s[3],s[4],s[5],s[6])}}
  for(const u of Sim.u)this.doll(u);for(const s of Sim.shots){const l=Math.hypot(s.vx,s.vy,s.vz)||1;_f[0]=s.vx/l;_f[1]=s.vy/l;_f[2]=s.vz/l;rod(s.k==='bomb'?M.bomb:M.shot,s.x,s.y,s.z,Math.cos(s.r),Math.sin(s.r),Math.sin(s.r*.7)*.4,1,1,1,s.k==='bomb'?0xffffff:STEEL[s.side],0)}
  for(const t of Sim.threads){const a=t.a.p,b=t.b.p,i=TIP*3;let px=a[i],py=a[i+1],pz=a[i+2];for(let k=1;k<=6;k++){const m=k/6,x=mix(a[i],b[3],m),y=mix(a[i+1],b[4]+.2,m)-Math.sin(m*PI)*.25+Math.sin(time*30+k)*.05,z=mix(a[i+2],b[5],m)+Math.cos(time*24+k*2)*.06,d=Math.hypot(x-px,y-py,z-pz)||1;rod(M.thread,px,py,pz,(x-px)/d,(y-py)/d,(z-pz)/d,.022,d,.022,0xffd850,.2);px=x;py=y;pz=z}}
  if(o.ring)G3.put(M.ring,o.ring[0],Ground(o.ring[0],o.ring[1])+.12,o.ring[1],time*.6,o.ring[2],o.ring[3],0);
  Bits.draw();G3.end({bloom:.55,dark:.55,light:1.04})};
