/* Aucun service worker : les comptes et opérations restent lus sur le serveur. */
(function(){
 var ios=/iPad|iPhone|iPod/.test(navigator.userAgent)||(navigator.platform==='MacIntel'&&navigator.maxTouchPoints>1);
 if(!ios)return;
 var standalone=window.matchMedia&&window.matchMedia('(display-mode: standalone)').matches||navigator.standalone===true;
 document.documentElement.classList.add('max-games-ios');
 if(standalone)document.documentElement.classList.add('max-games-ios-standalone');
})();
