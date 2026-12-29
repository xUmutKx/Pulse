// Loads the rules into node, without a page.
const fs=require('fs'),p=require('path'),d=p.join(__dirname,'..');
module.exports=(names,extra='',tr=false)=>{const s=['data.js','rules.js'].concat(names.includes('GOALS')?['goals.js']:[]).map(f=>fs.readFileSync(p.join(d,f),'utf8').replace("'use strict';",'')).join('\n').replace("var TR=typeof navigator!=='undefined'&&(navigator.language||'').toLowerCase().startsWith('tr');",'var TR='+tr+';');return new Function(s+'\n'+extra+'\nreturn{'+names+',setNote:f=>{onNote=f}}')()};
