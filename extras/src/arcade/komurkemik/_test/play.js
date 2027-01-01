// Plays the whole game without a page, to see that it can be finished and how long that takes.
//   MAX=60 node play.js 50 1 77     (nights, difficulty 0-2, seed; MAX seconds of real time)
const fs=require('fs'),D=__dirname+'/../';
const src=['core','data','world','camp','mine','battle'].map(f=>fs.readFileSync(D+f+'.js','utf8').replace(/^if\(typeof module.*$/m,'')).join('\n');
const bot=fs.readFileSync(__dirname+'/player.js','utf8');
new Function('require','process',src+'\n'+bot)(require,process);
