/* loads the parts that need no page */
const fs=require('fs'),vm=require('vm'),path=require('path');
module.exports=files=>{const ctx=vm.createContext({console,Math,performance:{now:()=>0},navigator:{language:'tr'}});vm.runInContext(files.map(f=>fs.readFileSync(path.join(__dirname,'..',f),'utf8')).join('\n;\n')+'\n;globalThis.X=k=>eval(k);',ctx);return ctx};
