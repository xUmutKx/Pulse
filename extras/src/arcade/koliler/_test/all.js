/* loads every game script that needs no page into one scope */
const fs=require('fs'),path=require('path'),vm=require('vm');const d=path.join(__dirname,'..');
module.exports=(names,ex)=>{let s='';for(const f of names)if(fs.existsSync(path.join(d,f)))s+=fs.readFileSync(path.join(d,f),'utf8').replace(/^if\(typeof module.*$/gm,'')+'\n';return vm.runInThisContext('(function(){'+s+';return{'+ex+'}})()')};
