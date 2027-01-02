'use strict';
/* The battlefields. Only one quarter is drawn; it is mirrored both ways, so no side is better off than another.
   . ground  # wall  ~ water  * bush  x crate wall (breaks)  c supply point  B base  s start */
const MAPS=[
 {id:'harbour',n:['Harbour','Liman'],ic:'⚓',ground:['#6fbf5a','#66b352'],wall:'#b9794a',top:'#d99a62',water:'#2f8fd0',bush:'#2f7d3c',sky:'#123a63',q:[
  '~~~~~~~~~~~~',
  '~s....~~....',
  '~..##......c',
  '~..#c..xx...',
  '~......**..#',
  '~~..x..**..#',
  '~~..x.......',
  '...........~',
  '.####...c..~',
  '.#.....##...',
  '.#.....#..xx',
  '.B..*.....c.']},
 {id:'desert',n:['Desert Fort','Çöl Kalesi'],ic:'🏜',ground:['#e4c47c','#dcb96e'],wall:'#a4673a',top:'#c98a52',water:'#3aa6b8',bush:'#6a8a3a',sky:'#5a3a24',q:[
  '############',
  '#s.......x..',
  '#..##..*....',
  '#..#....##.c',
  '#.....x..#..',
  '#..*..x.....',
  '#..*....~~..',
  '......c.~~..',
  '.###........',
  '...#..##..x#',
  '...x.......#',
  '.B.x..*..c..']},
 {id:'snow',n:['Ice Valley','Buz Vadisi'],ic:'❄',ground:['#e9f4ff','#dcebfa'],wall:'#6f8fb8',top:'#9fbbe0',water:'#57a8dd',bush:'#3f7a6a',sky:'#1c2c4a',q:[
  '~~##########',
  '~s..........',
  '#....**..~~.',
  '#.xx.....~~.',
  '#.x...##...c',
  '#.....#c....',
  '#..~~.......',
  '...~~....x##',
  '.......*....',
  '..##..**....',
  '.......x..~~',
  '.B..c.....~~']}];
const CELL=100;let N=24,SIZE=N*CELL;
/** The last-one mode plays on four of the fields laid together, mirrored, so that a match lasts and the others are out of sight. */
const bigGrid=m=>{const q=gridOf(m),half=q.map(r=>[...r,...[...r].reverse()]);return[...half,...[...half].reverse().map(r=>[...r])]};
const field=(m,mode)=>{const g=mode==='royale'?bigGrid(m):gridOf(m);N=g.length;SIZE=N*CELL;return g};
/** The whole field from its quarter, as rows of single letters. */
const gridOf=m=>{const half=m.q.map(r=>[...r,...[...r].reverse()]);return[...half,...[...half].reverse().map(r=>[...r])].map(r=>[...r])};
