// loads the game's scripts without a page: node scripts call load(['core','data',...],'names to give back')
const fs=require('fs'),path=require('path');
module.exports=(files,names,extra)=>{const src="'use strict';"+files.map(f=>fs.readFileSync(path.join(__dirname,'..',f+'.js'),'utf8').replace("'use strict';",'')).join('\n;\n')+'\n;return{'+names+'}';extra=Object.assign({module:undefined,navigator:undefined},extra||{});return new Function(...Object.keys(extra),src)(...Object.values(extra))};
