/* Handful of World: language, chance, noise, names and small tools. Nothing here knows the game. */
'use strict';
const TR=(navigator.language||'').toLowerCase().startsWith('tr'),t=(e,r)=>TR?r:e,L=a=>a?a[TR?1:0]:'';
document.documentElement.lang=TR?'tr':'en';
const $=s=>document.querySelector(s),$$=s=>[...document.querySelectorAll(s)];
const clamp=(v,a,b)=>v<a?a:v>b?b:v,lerp=(a,b,k)=>a+(b-a)*k,TAU=Math.PI*2;
const fmt=n=>String(Math.round(n)).replace(/\B(?=(\d{3})+(?!\d))/g,TR?'.':',');
/* ---- chance ---- */
let SEED=1;const seedR=s=>{SEED=s>>>0||1};
function R(){SEED=SEED+0x6D2B79F5|0;let q=Math.imul(SEED^SEED>>>15,1|SEED);q=q+Math.imul(q^q>>>7,61|q)^q;return((q^q>>>14)>>>0)/4294967296}
const ri=n=>R()*n|0,rr=(a,b)=>a+R()*(b-a),hit=p=>R()<p,pick=a=>a[R()*a.length|0];
const h2=(x,y)=>{let n=Math.imul(x,374761393)+Math.imul(y,668265263)|0;n=Math.imul(n^n>>>13,1274126177);return((n^n>>>16)>>>0)/4294967296};
/* ---- noise: smooth values on a lattice, several octaves ---- */
function noiser(seed){const v=(x,y)=>h2(x+seed*131,y-seed*57),s=q=>q*q*(3-2*q);const one=(x,y)=>{const a=Math.floor(x),b=Math.floor(y),u=s(x-a),w=s(y-b);return lerp(lerp(v(a,b),v(a+1,b),u),lerp(v(a,b+1),v(a+1,b+1),u),w)};
  return(x,y,o=4)=>{let r=0,k=.5,n=0;for(let i=0;i<o;i++){r+=one(x+i*17.3,y-i*9.1)*k;n+=k;k*=.5;x*=2;y*=2}return r/n}}
/* ---- names: every people has its own sounds ---- */
const SYL={human:[['Al','Bar','Ced','Dor','El','Far','Gal','Har','Is','Jor','Kal','Lin','Mar','Nor','Or','Per','Ros','Sel','Tar','Ul','Ver','Wil'],['a','e','i','o','an','en','ir','ol','ar'],['ric','na','dan','ra','mund','lia','ton','wyn','das','la','bert','sa']],
  elf:[['Ae','Cae','Ela','Fae','Ily','La','Lue','Mi','Nae','Oli','Sae','Syl','Thae','Va','Yl'],['la','li','ri','re','lo','ni','the','sa'],['riel','thas','nor','wen','dil','ssa','lin','mir','rion','las']],
  dwarf:[['Bal','Bro','Dag','Dur','Gim','Grom','Hel','Kaz','Krag','Mor','Nor','Thor','Ulf','Bruf'],['a','i','o','u','ga','ri','du'],['din','li','gar','rim','nir','bek','dok','dra','grun','mund']],
  orc:[['Az','Bog','Drak','Gash','Gor','Grub','Hak','Krog','Lug','Muz','Nar','Rok','Shag','Ug','Zog'],['a','u','o','ga','bu'],['nak','dush','gul','rat','zug','bag','mok','tha','krul','sha']],
  spore:[['Pof','Mip','Tub','Lop','Bol','Fum','Pib','Nub','Mor','Chan','Sil','Puf'],['i','o','u','le','ba','po'],['lop','pin','bo','fle','cap','mi','pum','tle','dle','ry']],
  saur:[['Ssa','Tza','Xol','Ix','Kez','Tla','Zor','Ras','Chal','Ush','Sek'],['a','e','i','za','ti'],['lix','tl','khan','zar','ress','tec','kal','ssk','ra','qan']],
  frost:[['Skad','Ys','Bjor','Hva','Jok','Isl','Nif','Sno','Eir','Fros','Vin'],['a','e','i','ul','ar'],['grim','vik','dis','ulf','heim','nir','ka','run','gard','sta']],
  hill:[['Bil','Dod','Mer','Pip','Ros','Sam','Tob','Lob'],['a','i','o','le'],['bo','rin','wise','kin','fast','ly','do']],ogre:[['Hrun','Grom','Bor','Thud','Mog','Urm'],['a','o','u'],['mar','dok','gund','bash','rok','ulf']],goblin:[['Snik','Fizz','Grib','Nix','Zik','Pok','Rat'],['a','i','le'],['kit','bolt','zle','nik','pop','wick']],
  catf:[['Mir','Rash','Sha','Nya','Tam','Kes','Leo'],['a','i','ra'],['ra','sha','ki','miu','zar','lin']],bird:[['Kee','Aer','Swi','Cor','Fal','Tir','Ply'],['a','i','ee'],['ree','kaw','vin','lark','wen','ax']],tree:[['Old','Moss','Alder','Bir','Rown','Elm','Thorn'],['a','en','o'],['root','bough','wood','leaf','ash','burr']],mer:[['Nai','Ola','Thal','Mar','Cor','Und','Lir'],['a','e','ia'],['ssa','rin','lune','dor','wave','lia']],turtf:[['Tor','Gam','Hon','Old','Bru','Mon'],['u','o','a'],['tu','bell','gun','dome','rok','mu']],frogf:[['Gri','Rib','Bol','Plo','Qua','Kro'],['a','i','o'],['bit','ak','pp','glub','rok','dip']],pearl:[['Ny','Opa','Lum','Sel','Ivo','Nac'],['a','i','e'],['line','ria','lis','mira','ra','sel']],
  moonf:[['Lu','Sel','Nyx','Orb','Cel','Ve'],['a','o','e'],['nar','ra','vix','lun','sto','mir']],coral:[['Co','Ri','Ane','Mo','Na','Peri'],['ra','li','me'],['lle','na','ria','coa','dine','sh']],
  emberk:[['Cind','Ash','Pyr','Ign','Sca','Bra','Vul'],['a','e','i'],['ra','zar','eth','kan','dor','ius']],crystf:[['Qua','Ame','Ber','Pri','Zir','Jas'],['a','i','o'],['rtz','thyst','sm','con','per','lite']],shade:[['Noc','Umb','Vel','Mor','Dus','Nyx'],['a','e','i'],['ra','th','vane','lis','ris','een']],starf:[['Ori','Ves','Alt','Rig','Lyr','Cas'],['a','e','i'],['on','ta','air','el','nova','ph']],clock:[['Tik','Cog','Bra','Gea','Pend','Spri'],['-','o','a'],['tok','nine','six','lever','ring','dial']],bonef:[['Mor','Rat','Cra','Sku','Ost','Gra'],['a','o','i'],['tis','tle','nium','bone','vell','rib']],
  fox:[['Kit','Ren','Tod','Vix','Sor','Yuki','Ame','Rus','Til','Kis','Ina'],['a','e','i','u','ko','ri'],['ne','ra','ki','to','lin','mi','sha','kun','ta','ri']]};
const ENDS={human:['ford','ton','haven','stead','bridge','field'],elf:['lore','thil','dell','mere','lasse'],dwarf:['hold','deep','forge','kar','delve'],orc:['gash','pit','grom','skull','dur'],spore:['ring','moss','cap','dew','rot'],saur:['tlan','zul','pool','scale','chal'],frost:['heim','fjord','vik','snes','berg'],fox:['den','burrow','leaf','run','hara']};
const SY=r=>SYL[r]||SYL[Object.keys(SYL)[(r.length*5+r.charCodeAt(r.length-1))%Object.keys(SYL).length]],nameOf=r=>{const s=SY(r);return pick(s[0])+(hit(.35)?pick(s[1]):'')+pick(s[2])},townOf=r=>{const s=SY(r);return pick(s[0])+pick(s[1])+pick(ENDS[r]||ENDS.human)},realmOf=r=>{const s=SY(r);const q=pick(s[0])+pick(s[1]);return q+pick(['ia','or','mark','en','ar','oth','une','land','reach','vale','stead','wyn','dor','isk','esh','ara','holm'])},clanOf=r=>{const s=SY(r);return pick(s[0])+pick(s[2])};
/* ---- keeping ---- */
const KEY='pulse.avuc';
const LS={get(k){try{return localStorage.getItem(KEY+k)}catch(e){return null}},set(k,v){try{localStorage.setItem(KEY+k,v);return true}catch(e){return false}},json(k,d){const r=LS.get(k);if(!r)return d;try{return JSON.parse(r)}catch(e){LS.set(k+'.old',r);return d}}};
const OPT=Object.assign({v:1,sound:1,music:1,shake:1,sharp:0,names:1,edge:1,inv:0},LS.json('.opt',{})),saveOpt=()=>LS.set('.opt',JSON.stringify(OPT));
const BOOK=Object.assign({v:1,feats:{},trials:{},count:{},seen:0},LS.json('.book',{}));let bookT=0;const saveBook=()=>{clearTimeout(bookT);bookT=setTimeout(()=>LS.set('.book',JSON.stringify(BOOK)),400)};
