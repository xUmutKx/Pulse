/* Thin Air: the first steps are taught while they are walked. */
{const box=k=>()=>{if(!touchShown()&&!(TOUCH&&PLAY))return null;const p=padPos(k);return{x:p.x-p.r,y:p.y-p.r,w:2*p.r,h:2*p.r}},key=k=>TOUCH?'':' ('+KB[k].slice(0,2).map(KN).join(' / ')+')';let ev={};
const see=(f,h,p,k,o)=>{let n=0;return{h,p:p+key(k),block:0,hold:0,at:box(k),before(){n=0},until(){return f()},...(o||{})}};let x0=0;
Guide.page({id:'incehava',look:{bg:'#241842f5',ink:'#fff4dc',edge:'#f2c25a',accent:'#f2c25a',on:'#2a1630',head:'#ffd87a',radius:0,line:3,size:18,z:3,font:'IncePix,monospace'},tr:()=>LANG===1,touch:()=>TOUCH,tap(){A.sfx('ui')},hold(v){HELD=v;clearInput()},
 when:()=>PLAY&&!SCREEN&&!TALK&&!TRN&&!WIPE&&!DIEF&&!BOT&&LV&&LV.side==='A',leave:()=>!PLAY||!!SCREEN,
 first:()=>[
  {h:t('Walk','Yürü'),p:t('Put your left thumb down and lean it to a side.','Sol başparmağını koy, bir yana yatır.')+(TOUCH?'':' ('+t('arrow keys','ok tuşları')+')'),block:0,hold:0,at:TOUCH?box('stick'):null,drag:TOUCH?{x:46,y:0}:null,before(){x0=S[0]},until:()=>Math.abs(S[0]-x0)>40},
  see(()=>!S[Q.GR]&&S[Q.JVT]>0,t('Jump','Zıpla'),t('The longer you hold it, the higher you go.','Ne kadar basılı tutarsan o kadar yükselirsin.'),'jump'),
  see(()=>S[Q.DTM]>0,t('Dash','Atıl'),t('One breath in the air, any of eight ways. Your scarf turns pale until you stand again.','Havada tek soluk, sekiz yöne. Atkın solar, yere basınca renklenir.')+(TOUCH&&SET.swipe?t(' A swipe on the right side does the same.',' Sağ yanda kaydırmak da olur.'):''),'dash')],
 later:[{k:'wall',when:()=>S&&!S[Q.GR]&&S[Q.SLD]===1,s:()=>({h:t('Hold on','Tutun'),p:SET.grab==='auto'?t('Lean towards the wall and you hold it; up climbs, a jump leaves it. Strength runs out until you stand again.','Duvara doğru yaslan, tutunursun; yukarı tırmanır, zıplayınca bırakırsın. Güç biter, yere basınca dolar.'):t('Hold the hand button at a wall; up climbs, a jump leaves it. Strength runs out until you stand again.','Duvarda el düğmesini basılı tut; yukarı tırmanır, zıplayınca bırakırsın. Güç biter, yere basınca dolar.')+key('grab'),at:box('grab')})},
  {k:'note',when:()=>CARRY&&S[Q.GR],s:()=>({h:t('A note','Bir nağme'),p:t('It follows you, and is yours once you stand on firm ground.','Peşinden gelir, sağlam yere basınca senindir.')})}],
 menu:[{in:'#pbody',cls:'b',go:'#pbody .b.g'}]})}
