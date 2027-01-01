/* Misprint: the sheets. Cells: see Rules.read. `sol` is the shortest way, found by _test/solve.js (U R D L, . is a wait). */
(function(G){
const LEVELS=[
{id:'proof',sol:'RRRRRRRR',t:['First proof','İlk prova'],n:['Arrows, WASD or a swipe. What is printed is true.','Ok tuşları, WASD ya da kaydırma. Ne basılıysa o doğrudur.'],
 h:['STONE is LOOSE, so it can be pushed. Push it out of the gap and walk to the moon.','TAŞ OYNAK, yani itilir. Aralıktaki taşı it, aya yürü.'],map:`
!HARE !> !ME . % . . . . . .
. . . . % . . . . . .
. . . . % . . . . . .
. h . . o . . . . m .
. . . . % . . . . . .
. . . . % . . . . . .
!STONE !> !LOOSE . % . . . !MOON !> !END`},
{id:'paper',sol:'URRRRRR',t:['Paper walls','Kâğıt duvarlar'],n:['Wooden type can be pushed. Lead type is cast and stays.','Tahta harfler itilir. Kurşun satırlar yerinden oynamaz.'],
 h:['A wall is SOLID only while the line says so. Push one word out of the line.','Duvar, satır öyle dediği sürece KATI. Satırdan bir kelimeyi it.'],map:`
!HARE !> !ME . . . . !MOON !> !END
. . . . . . . . . .
. . . . . # # # # #
. . WALL . . # . . . #
. . > . . # . m . #
. h SOLID . . # . . . #
. . . . . # # # # #
. . . . . . . . . .`},
{id:'slot',sol:'DRRRURDDDDUUURRUR',t:['The missing word','Eksik kelime'],n:['The moon means nothing yet. Finish its line.','Ay henüz hiçbir şey değil. Satırını tamamla.'],
 h:['Get END behind the pointing hand. You can only push, so mind the edges.','SON kelimesini işaret eden elin arkasına getir. Yalnız itebilirsin, kenarlara dikkat.'],map:`
!HARE !> !ME . . . . . .
. . . . % % % . .
. h . . . . % . m
. . END . . . . . .
. . . % % . . . .
. . . . % . . . .
. . . . . . . . .
. . . !MOON !> . % . .`},
{id:'other',sol:'URDDDDRR',t:['Somebody else','Başka biri'],n:['The walls are cast in lead this time.','Bu sefer duvarın satırı kurşun.'],
 h:['You are whoever stands before ME. Push one name out with another.','BEN kelimesinin önünde kim varsa o sensin. Bir adı başka bir adla it.'],map:`
!WALL !> !SOLID . . . . !MOON !> !END
# # # # # # . . . .
# . . . . # . o . .
# h STONE . . # . . # #
# . HARE !> !ME # . . # .
# . . . . # . . . m
# . . . . # . . # #
# # # # # # . . . .`},
{id:'river',sol:'DDLDRRRRRRRUUR',t:['Deep water','Derin su'],n:['Deep takes one thing and is gone with it.','Derin olan bir şeyi yutar, onunla birlikte yok olur.'],
 h:['Make the stone LOOSE first, then give it to the water.','Önce taşı OYNAK yap, sonra suya ver.'],map:`
!HARE !> !ME . . . ~ . . .
. . . . . . ~ . . .
. h . % % . ~ . . .
. . . o . . ~ . m .
. LOOSE . % . . ~ . . .
. . . . . . ~ . . .
. . . . . . ~ . . .
. !STONE !> . . . ~ !MOON !> !END
!WATER !> !DEEP . . . ~ . . .`},
{id:'thorn',sol:'RRRRDDDLDRURDRRD',t:['A bed of thorns','Diken yatağı'],n:['Nobody walks over sharp things.','Keskin şeylerin üstünden kimse geçemez.'],
 h:['The moon is only the end because a line says so. Something nearer could be.','Ay, yalnız satır öyle dediği için son. Daha yakındaki bir şey de olabilir.'],map:`
!HARE !> !ME . . . t t t t
. . . . . . t . . t
. h . . . . t . m t
. . . !MOON !> END t . . t
. . % . . . t t t t
. . % . . . . . . .
. . . . . . . . . .
. . . . !STONE !> . . o .
. . . . . . . % . .
!THORN !> !SHARP . . . . . . .`},
{id:'wax',sol:'RDDDLDRURDURUUURRRR',t:['The wax hare','Mum tavşan'],n:['Wax and fire do not get on.','Mumla ateş geçinemez.'],
 h:['What is both HOT and WAX melts itself.','Hem SICAK hem MUM olan kendini eritir.'],map:`
!HARE !> !ME . . f . . . .
. . . . . f . . . .
. h . % . f . . m .
. . . % . f . . . .
. . WAX % . f . . . .
. . . . . f !MOON !> !END .
. . . . . f . . . .
. !FIRE !> . . f . . . .
. . . . . f !HARE !> !WAX .
. !FIRE !> !HOT . f . . . .`},
{id:'over',sol:'DRURDDDDDLDRRUUURRRUUU',t:['Overprint','Üst baskı'],n:['There is no moon on this sheet, only its name.','Bu sayfada ay yok, yalnız adı var.'],
 h:['A thing can be named another thing. When the stones have turned, the word is free again.','Bir şeye başka bir şeyin adı verilebilir. Taşlar dönüşünce kelime yine boşta kalır.'],map:`
!HARE !> !ME . . . . . .
. . . . % . . . .
. h . . . . . o .
. . MOON . % . . . .
. . . . % % % . %
. . . . . . . . .
. !STONE !> . . . . . .
. . . . . . . . .
. . . . . . !> !END .`},
{id:'both',sol:'UDLDRURRRRLDDL',t:['Hare and stone','Tavşan ve taş'],n:['Two names on one line walk together.','Bir satırdaki iki ad birlikte yürür.'],
 h:['Join STONE to your own line, then steer the stone. The walls of your room help you.','TAŞ kelimesini kendi satırına ekle, sonra taşı yürüt. Odanın duvarları işine yarar.'],map:`
. . !& !HARE !> !ME % . . . .
. STONE . . . . % . o . .
. h . . . . % . END . .
. . . t . . % . . . .
. . t m . . % . . . .
. . . . . . % !MOON !> . %
!THORN !> !SHARP . . . % . . . .`},
{id:'night',sol:'DRRURDDDDRDLURRRRR',t:['Night shift','Gece vardiyası'],n:['The fox works in the next room. It only needs an order.','Tilki yan odada çalışır. Ona yalnız bir emir gerek.'],
 h:['A walking fox pushes what is loose. Let it bring the last word.','Yürüyen tilki oynak olanı iter. Son kelimeyi o getirsin.'],map:`
!HARE !> !ME . . % % % % % %
. . . . . % . . !MOON . %
. h . . . % . . !> . %
. . WALKS . . % x END . % %
. . . . . % % % % % %
. . % !FOX . . . . . . .
. . . !> . . . . . m .
. % . . . . . . . . .
. . . . . . % . . . .`},
{id:'spare',sol:'RRURDDULLLLDDRRRRRRRRRDRD',t:['Spare words','Artık kelimeler'],n:['One stone, four channels.','Tek taş, dört kanal.'],
 h:['Type sinks too. Put the stone in front of its own line, then push the lot.','Harfler de batar. Taşı kendi satırının önüne koy, sonra hepsini birden it.'],map:`
!HARE !> !ME . . ~ ~ ~ ~ . .
. h . . o ~ ~ ~ ~ . !MOON
. % . . . ~ ~ ~ ~ . !>
. STONE > LOOSE . ~ ~ ~ ~ . !END
. . % . . ~ ~ ~ ~ . .
!WATER !> !DEEP % . ~ ~ ~ ~ . m`},
{id:'nomoon',sol:'URRRDDUULLDDDDDRDRUUUUU',t:['No moon tonight','Bu gece ay yok'],n:['No moon anywhere. The almanac still needs an end.','Hiçbir yerde ay yok. Almanağa yine de bir son gerek.'],
 h:['One name can start two lines, across and down. Who is always with you?','Bir ad iki satır başlatabilir: biri yana, biri aşağı. Her zaman yanında olan kim?'],map:`
. . . . !HARE !> !ME . .
. . . . . . . . .
. . . . . . . . .
. h . % . . % . .
. . . !WALL > !SOLID . . .
. . . % . . . . .
# # # # # # # # #
. . . END . . . . .
. . . . . . . . .`}
];
if(typeof module!=='undefined')module.exports=LEVELS;else G.LEVELS=LEVELS;
})(typeof window!=='undefined'?window:globalThis);
