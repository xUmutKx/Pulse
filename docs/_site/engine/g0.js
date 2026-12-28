
(function(){
 function goToHub(){document.getElementById('appTitleScreen').style.display='none';try{window.MegaSave.setMeta({introShown:true});}catch(e){}}
 try{
  var seen=!!(window.MegaSave&&window.MegaSave.meta().introShown);
  /* Realms of Factions splash removed */
 }catch(e){}
 document.getElementById('atPlay').addEventListener('click',goToHub);
 document.getElementById('atContinue').addEventListener('click',goToHub);
 document.getElementById('atHelp').addEventListener('click',function(){
  var box=document.getElementById('appTitleHelpBox');box.style.display=box.style.display==='block'?'none':'block';
 });
})();
