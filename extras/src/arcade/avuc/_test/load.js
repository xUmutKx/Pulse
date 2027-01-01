// runs the game's rules without a page
const fs=require('fs'),path=''+__dirname+'/../';
global.load=(files,tail='')=>{Object.defineProperty(global,'navigator',{value:{language:process.env.LANGG||'en'},configurable:true});global.document=global.document||{documentElement:{},querySelector(){},querySelectorAll(){return[]}};const m={};global.localStorage=global.localStorage||{getItem:k=>k in m?m[k]:null,setItem:(k,v)=>{m[k]=''+v},removeItem:k=>{delete m[k]}};
return (0,eval)(files.map(f=>fs.readFileSync(path+f+'.js','utf8').replace(/^'use strict';/m,'')).join('\n')+'\n'+tail)};
