/* Two worlds that are nothing like the green one: rocks adrift among the stars, and the floor of the sea. And an island set down by hand. */
'use strict';
(()=>{
  SHAPES.push(['space','Among the stars','Yıldızların arasında'],['abyss','Sea floor','Deniz dibi']);
  const GROUND={space:['bare','star','crystal','glimmer','bare','brass','paper','bare'],abyss:['salt','desert','crystal','glimmer','shroom','salt','desert','sugar']};
  const mask=shapeMask;shapeMask=(k,u,v,nz)=>k==='space'?mask('isles',u*1.25,v*1.25,nz)-.015:k==='abyss'?mask('lakes',u,v,nz)+.05:mask(k,u,v,nz);
  const gen=genWorld;genWorld=function(o){gen(o);const list=GROUND[o.shape];if(!list)return;const n=noiser(o.seed%997+71),m=noiser(o.seed%991+13);
    for(let i=0;i<N;i++){if(lev[i]<3)continue;const x=i%W,y=i/W|0,k=list[clamp(((n(x/17,y/17,3)-.3)*2.4*list.length)|0,0,list.length-1)],b=BI[k];if(b===undefined)continue;bio[i]=b;
      if(obj[i]&&OBJ[obj[i]].g!=='m'&&OBJ[obj[i]].g!=='x')obj[i]=0;const B=BIO[b];if(!o.bare&&!obj[i]&&lev[i]>3&&lev[i]<6){if(B.t.length&&hit(B.den*clamp((m(x/7,y/7,2)-.3)*3,0,1.6)))obj[i]=OB[pick(B.t)];else if(B.f.length&&hit(.06))obj[i]=OB[pick(B.f)]}}
    if(o.shape==='space')for(let i=0;i<N;i++)if(lev[i]===2)lev[i]=1;
    DIRTY.mesh.fill(1);DIRTY.prop.fill(1);DIRTY.r0=0;DIRTY.r1=H-1};
  /* under water everything is seen through blue; out among the stars the light is hard and cold */
  const sky=skyLight;skyLight=function(){sky();const k=WD.shape==='abyss'?[.5,.82,1.12]:WD.shape==='space'?[.9,.92,1.08]:null;if(!k)return;
    for(const f of['amb','sun'])LIT[f]=LIT[f].map((v,i)=>v*k[i]);LIT.bot=WD.shape==='abyss'?[.03,.14,.24]:[.012,.01,.03];LIT.top=WD.shape==='abyss'?[.05,.3,.45]:[0,0,.012]};
  /* bubbles rise from the sea floor; stars fall past the rocks */
  const tick=tickWorld;tickWorld=function(){tick();if(GAME.quick||WD.tick%4)return;
    if(WD.shape==='abyss'){const x=clamp(V.cx+rr(-14,14),1,W-2),y=clamp(V.cy+rr(-14,14),1,H-2);fxP('steam',x,y,yAt(x,y)+.2,rr(-.1,.1),0,rr(.5,1.1),{s:.16,T:36,g:0,c:'#d8f4ff'})}
    else if(WD.shape==='space'&&hit(.25)){const x=rr(1,W-2),y=rr(1,H-2);fxP('spark',x,y,rr(4,9),rr(-3,3),rr(-3,3),-.6,{T:24,g:0,c:'#fff4c0'})}};
  /* an island, whole, where the sea is touched */
  ICF.sh_isle=()=>shapeP('isle');
  pw('land','isle','Island','Ada','t',(x,y)=>{const r=5+ri(4),b=pick(['meadow','birch','pine','sakura','jungle','maple','citrus','desert']),B=BIO[BI[b]],ph=rr(0,TAU);
    brush(x|0,y|0,r+2,(i,u,v,d)=>{const a=Math.atan2(v-y,u-x),e=r+Math.sin(a*3+ph)*1.3+Math.sin(a*5-ph)*.8-d;if(e<0){if(e>-1.5&&lev[i]<2)setLev(i,2);return}if(bat[i])return;const l=e<1.2?3:e<4?4:5;if(lev[i]<l)setLev(i,l);if(l>3){setBio(i,BI[b]);if(!obj[i]&&!top_[i]&&hit(B.den*.5)&&B.t.length)setObj(i,OB[pick(B.t)])}});
    WD.islV++;findIslands();fxAt2('splash',x,y,yAt(x,y)+.4);quake(.4)},['A whole island rises where you touch.','Dokunduğun yerde koca bir ada yükselir.'],{ic:'sh_isle'});
})();
