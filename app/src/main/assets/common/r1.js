/* Scrivania R1 — funzioni comuni.
   - schermo sempre acceso (Wake Lock)
   - rotella e tasto del Rabbit R1: la rotella arriva come rotellina del mouse o come frecce su/giu',
     il tasto come Invio/Spazio. Le app ascoltano R1.su / R1.giu / R1.ok
   - toast, formati, service worker */
(function(){
  var R1 = window.R1 = {};
  var ascolti = {su:[], giu:[], ok:[], indietro:[]};
  R1.su = function(f){ ascolti.su.push(f); };
  R1.giu = function(f){ ascolti.giu.push(f); };
  R1.ok = function(f){ ascolti.ok.push(f); };
  R1.indietro = function(f){ ascolti.indietro.push(f); };
  R1.nativo = !!window.R1Nativo;
  // chiamate dall'app Android: tasto laterale e tasto indietro
  R1.premi = function(){ lancia('ok', null); };
  R1.indietroNativo = function(){ return lancia('indietro', null); };
  function lancia(tipo, e){
    var l = ascolti[tipo]; if(!l.length) return false;
    l.forEach(function(f){ try{ f(e); }catch(err){ console.error(err); } });
    return true;
  }
  function stoScrivendo(){
    var a = document.activeElement;
    return a && (a.tagName==='INPUT' || a.tagName==='TEXTAREA' || a.tagName==='SELECT' || a.isContentEditable);
  }
  document.addEventListener('keydown', function(e){
    if(e.defaultPrevented) return;
    var k = e.key;
    if(k==='ArrowDown' || k==='PageDown' || k==='AudioVolumeDown'){ if(!stoScrivendo() && lancia('giu',e)) e.preventDefault(); }
    else if(k==='ArrowUp' || k==='PageUp' || k==='AudioVolumeUp'){ if(!stoScrivendo() && lancia('su',e)) e.preventDefault(); }
    else if(k==='Enter' || k===' ' || k==='MediaPlayPause' || k==='Camera' || k==='Select'){
      if(stoScrivendo() || (document.activeElement && document.activeElement.tagName==='BUTTON')) return;
      if(lancia('ok',e)) e.preventDefault();
    }
    else if(k==='Escape' || k==='BrowserBack' || k==='GoBack'){ if(lancia('indietro',e)) e.preventDefault(); }
  });
  // rotella: accumulo per non saltare 5 righe con uno scatto
  var acc = 0, ultimo = 0;
  window.addEventListener('wheel', function(e){
    if(!ascolti.su.length && !ascolti.giu.length) return;
    if(e.target && e.target.closest && e.target.closest('[data-scorri]')) return; // zone che scorrono da sole
    e.preventDefault();
    var ora = Date.now();
    if(ora - ultimo > 250) acc = 0;
    ultimo = ora;
    acc += e.deltaY;
    var soglia = e.deltaMode === 1 ? 1 : 40;
    while(Math.abs(acc) >= soglia){
      if(acc > 0){ lancia('giu',e); acc -= soglia; } else { lancia('su',e); acc += soglia; }
    }
  }, {passive:false});

  // schermo sempre acceso
  var blocco = null;
  R1.tieniAcceso = function(){
    if(!('wakeLock' in navigator)) return;
    navigator.wakeLock.request('screen').then(function(b){ blocco = b; b.addEventListener('release', function(){ blocco = null; }); }).catch(function(){});
  };
  document.addEventListener('visibilitychange', function(){ if(document.visibilityState==='visible' && !blocco) R1.tieniAcceso(); });
  document.addEventListener('pointerdown', function(){ if(!blocco) R1.tieniAcceso(); }, {passive:true});
  R1.tieniAcceso();

  // toast
  var t, tt;
  R1.toast = function(msg, ms){
    if(!t){ t = document.createElement('div'); t.className='toast'; document.body.appendChild(t); }
    t.textContent = msg; t.classList.add('si');
    clearTimeout(tt); tt = setTimeout(function(){ t.classList.remove('si'); }, ms || 2200);
  };
  R1.vibra = function(ms){
    try{
      if(window.R1Nativo){ var t = Array.isArray(ms) ? ms.reduce(function(a,b){ return a+b; }, 0) : (ms || 60); window.R1Nativo.vibra(t); return; }
      navigator.vibrate && navigator.vibrate(ms || 60);
    }catch(e){}
  };
  function base64(file){
    return file.arrayBuffer().then(function(b){
      var u = new Uint8Array(b), s = '', i, pezzo = 0x8000;
      for(i = 0; i < u.length; i += pezzo) s += String.fromCharCode.apply(null, u.subarray(i, i + pezzo));
      return btoa(s);
    });
  }
  // salva un file nei Download (app Android) o lo scarica (browser)
  R1.salvaFile = function(file){
    if(window.R1Nativo) return base64(file).then(function(b){ var r = window.R1Nativo.salva(file.name, b, file.type || 'application/octet-stream'); if(r !== 'ok') throw new Error(r); return 'ok'; });
    var a = document.createElement('a'); a.href = URL.createObjectURL(file); a.download = file.name; document.body.appendChild(a); a.click(); a.remove();
    return Promise.resolve('ok');
  };
  // manda un file a un'altra app (Qfile, Drive, WhatsApp...)
  R1.condividiFile = function(file){
    if(window.R1Nativo) return base64(file).then(function(b){ var r = window.R1Nativo.condividi(file.name, b, file.type || 'application/octet-stream'); if(r !== 'ok') throw new Error(r); return 'ok'; });
    if(navigator.canShare && navigator.canShare({files:[file]})) return navigator.share({files:[file], title:file.name}).then(function(){ return 'ok'; });
    return R1.salvaFile(file).then(function(){ return 'salvato'; });
  };
  R1.apri = function(url){ if(window.R1Nativo) window.R1Nativo.apri(url); else window.open(url, '_blank'); };
  var ctx;
  R1.bip = function(f, d){
    try{
      ctx = ctx || new (window.AudioContext || window.webkitAudioContext)();
      var o = ctx.createOscillator(), g = ctx.createGain();
      o.frequency.value = f || 880; g.gain.value = .12;
      o.connect(g); g.connect(ctx.destination); o.start();
      g.gain.exponentialRampToValueAtTime(.0001, ctx.currentTime + (d || .18));
      o.stop(ctx.currentTime + (d || .18) + .02);
    }catch(e){}
  };

  // formati italiani
  var fe = new Intl.NumberFormat('it-IT', {style:'currency', currency:'EUR'});
  var fn = new Intl.NumberFormat('it-IT');
  R1.euro = function(n){ return fe.format(isFinite(n) ? n : 0); };
  R1.num = function(n){ return fn.format(n || 0); };
  R1.esc = function(s){ return String(s == null ? '' : s).replace(/[&<>"']/g, function(c){ return {'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]; }); };
  R1.leggi = function(k, def){ try{ var v = localStorage.getItem(k); return v == null ? def : JSON.parse(v); }catch(e){ return def; } };
  R1.salva = function(k, v){ try{ localStorage.setItem(k, JSON.stringify(v)); }catch(e){} };
  R1.giorno = function(d){ d = d || new Date(); return d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0'); };

  if('serviceWorker' in navigator && !window.R1Nativo && location.protocol === 'https:'){
    window.addEventListener('load', function(){ navigator.serviceWorker.register('sw.js').catch(function(){}); });
  }
})();
