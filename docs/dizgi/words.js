/* Misprint: what stands on the type, in both languages. '|' breaks a long word over two lines. */
(function(G){
const W={hare:['HARE','TAV|ŞAN'],wall:['WALL','DU|VAR'],stone:['STO|NE','TAŞ'],moon:['MOON','AY'],water:['WA|TER','SU'],thorn:['THO|RN','Dİ|KEN'],fire:['FIRE','ATEŞ'],fox:['FOX','TİL|Kİ'],
me:['ME','BEN'],end:['END','SON'],loose:['LOO|SE','OY|NAK'],solid:['SO|LID','KATI'],deep:['DEEP','DE|RİN'],sharp:['SHA|RP','KES|KİN'],hot:['HOT','SI|CAK'],wax:['WAX','MUM'],walks:['WAL|KS','YÜ|RÜR']};
const tr=()=>!!(G.navigator&&/^tr/i.test(G.navigator.language||''))||G.LANG==='tr';
G.Words={split:w=>(W[w]||[w,w])[tr()?1:0],plain:w=>(W[w]||[w,w])[tr()?1:0].replace('|',''),all:W};
G.t=(en,t2)=>tr()?t2:en;G.isTr=tr;
if(typeof module!=='undefined')module.exports=G.Words;
})(typeof window!=='undefined'?window:globalThis);
