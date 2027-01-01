/* Stay on the Line: the first call, taken together. */
const HGuide=(()=>{const at=id=>()=>{const h=hits.find(q=>q.id===id);return h?{x:h.x,y:h.y,w:h.w,h:h.h}:null},il=()=>S.lines.findIndex(l=>l&&!l.open);
  Guide.init({id:'hatta',look:{bg:'#26302bfa',ink:'#f6eed8',edge:'#00000080',accent:'#ffb63c',on:'#231a08',head:'#ffd48a',radius:9,z:60,font:'"Hatta Plate","Arial Narrow",sans-serif',size:17},hold(v){still=v},off:()=>page!=='play'||Plus.shown});
  const steps=()=>[
    {h:t('A line is ringing','Bir hat çalıyor'),p:t('Pick it up before the thin bar runs out.','İnce çubuk bitmeden aç.'),at:()=>L.lines&&L.lines[Math.max(0,il())],block:0,side:'top',until:()=>S.call},
    {h:t('Where first','Önce yer'),p:t('Lines can break. With the address in hand, help can set out while you go on talking.','Hat her an kesilebilir. Adresi alırsan sen konuşurken ekip yola çıkar.'),at:at('oloc'),block:0,side:'top',until:()=>!S.call||S.call.inc},
    ()=>S.call&&{h:t('Send someone','Birini gönder'),p:t('The place is ringed on the real map. A burning kitchen is for the fire crew: press F1. The number is how many seconds it needs.','Yer, gerçek haritada daire içinde. Yanan mutfak itfaiyenin işi: F1’e bas. Altındaki sayı, kaç saniyede varacağı.'),at:()=>S.units[6].box,keep:()=>L.fleet,block:0,until:()=>S.units.some(u=>u.inc)||!S.inc.length},
    ()=>S.call&&!S.call.aid&&{h:t('Help is you, until then','O zamana kadar yardım sensin'),p:t('Tell the caller what to do. The right words buy time, the wrong ones cost it.','Arayana ne yapacağını söyle. Doğru söz zaman kazandırır, yanlış söz kaybettirir.'),at:()=>['oaid0','oaid1'].map(i=>at(i)()).filter(Boolean),block:0,side:'top',until:()=>!S.call||S.call.aid},
    ()=>S.call&&{h:t('Hang up','Kapat'),p:t('Put the receiver down. Other people are calling.','Ahizeyi yerine koy. Arayan başkaları da var.'),at:at('hang'),block:0,until:()=>!S.call},
    {h:t('All night long','Gece boyunca'),p:t('Press a ring on the map, then the vehicles for it. Some need two crews, some need nobody at all.','Haritada bir daireye bas, sonra gidecek araçlara. Kimi olay iki ekip ister, kimi hiç kimseyi.'),at:()=>S.inc.map(o=>o.box).filter(Boolean)}];
  const run=()=>{S.soft=1;Guide.play(steps(),{key:'first'}).finally(()=>{still=false;if(S)S.soft=0})};
  return{start(){if(!Guide.seen('first'))run();else S.soft=0},again(){Guide.forget('first');begin(true)}}})();
