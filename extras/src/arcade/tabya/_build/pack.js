/* boards made small: fields of 64 squares as text, only what differs from an empty board */
const PUZZLES=(()=>{const R_=typeof R!=="undefined"&&R.blank?R:require("../rules.js");
const pk=s=>{const b=R_.blank(),o={};for(const k in s){const v=s[k];if(Array.isArray(b[k])&&b[k].length===64){if(v.some(Boolean))o[k]=v.map(q=>(+q||0).toString(36)).join('').replace(/0{4,}/g,m=>'_'+m.length.toString(36).padStart(2,'0'))}else if(k==='u')o.u=v.map(u=>{const q={};for(const f in u)if(u[f]!==0&&u[f]!=null&&u[f]!=='')q[f]=u[f];return q});else if(JSON.stringify(v)!==JSON.stringify(b[k]))o[k]=v}return o};
const un=o=>{const s=R_.blank();for(const k in o){const v=o[k];if(typeof v==='string'&&Array.isArray(s[k]))s[k]=[...v.replace(/_(..)/g,(m,a)=>'0'.repeat(parseInt(a,36)))].map(q=>parseInt(q,36));else s[k]=JSON.parse(JSON.stringify(v))}for(const u of s.u){for(const f of['s','c','hp','mx','mv','fl','ar','ms','st','fi','ic','ac','sh','wb','wr','n0','n1','mvd','act'])if(u[f]==null)u[f]=0;if(u.q===undefined)u.q=null}return s};
/** s: the board at the start, z: after the turn. */
const check=(p,s,z)=>{const lost=z.sc.lost-s.sc.lost,foes=z.u.some(u=>u.s===1&&!u.dead);if(z.u.some(u=>u.s===0&&u.wr))return false;return(p.g==='kill'||!lost)&&(p.g==='safe'||!foes)};
return{l:[],pk,un,check,open:p=>un(p.s)}})();
if(typeof module!=='undefined')module.exports=PUZZLES;
