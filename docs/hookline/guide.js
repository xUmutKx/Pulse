/* Hookline: the first swing. */
{const scr=(x,y,r)=>({x:(x-G.camx)*G.z+vw/2-r,y:(y-G.camy)*G.z+vh/2-r,w:2*r,h:2*r}),next=()=>{const h=aim();return h?scr(h.x,h.y,24):G.hooks.filter(h=>h.x>G.x).slice(0,1).map(h=>scr(h.x,h.y,24))[0]};
Guide.page({id:'hookline',look:{bg:'#241a35f2',accent:'#ff8b4a',on:'#2a1206',head:'#ffb46b',radius:12,z:3},when:()=>G&&!G.over&&$('veil').hidden&&!$('hud').hidden,
 first:()=>[{h:t('Catch a crane','Vinci yakala'),p:t('Press anywhere and hold: the rope flies to the hook and pulls you up.','Ekranda bir yere bas ve basılı tut: ip kancaya takılır, seni yukarı çeker.'),at:next,drag:{x:0,y:0,from:()=>({x:vw*.3,y:vh*.72,w:0,h:0})},block:0,side:'top',until:()=>G.on},
  {h:t('Let go going up','Yükselirken bırak'),p:t('Lift your finger as you swing up and forward, then hold again for the next hook.','İleri ve yukarı sallanırken parmağını kaldır, sonraki kanca için yine bas.'),block:0,dim:0,side:'top',until:()=>!G.on},
  {h:t('Parcels','Koliler'),p:t('Pass a waiting window or person and press this: the parcel flies there and you earn coins.','Bekleyen bir pencerenin ya da kişinin yanından geçerken buna bas: koli oraya uçar, para kazanırsın.'),at:'#act',block:0},
  {h:t('How far?','Ne kadar uzağa?'),p:t('The number is your distance. Falls and drones cost hearts; at none left the run ends and you spend your coins on gear.','Sayı gittiğin yol. Düşmek ve dronlar kalp götürür; kalp bitince tur biter, paranla donanım alırsın.'),at:()=>[$('m').parentNode,$('hearts')],block:0}],
 later:[{k:'drone',when:()=>G.foes.some(f=>f.x<G.x+620&&f.x>G.x),s:{h:t('A drone','Dron'),p:t('Swing past it, or throw a parcel at it.','Yanından sallanıp geç ya da ona koli at.'),hold:0,block:0}}],
 menu:[{in:'#veil .card',cls:'go alt',go:'#go'}]})}
