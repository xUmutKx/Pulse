const vm=require('vm'),fs=require('fs');const D=__dirname+'/../';global.navigator={language:'en'};const LS={};global.localStorage={getItem:k=>LS[k]??null,setItem:(k,v)=>{LS[k]=v}};
vm.runInThisContext(['core','data','world','play'].map(f=>fs.readFileSync(D+f+'.js','utf8')).join('\n')+';'+fs.readFileSync(__dirname+'/botin.js','utf8'));
