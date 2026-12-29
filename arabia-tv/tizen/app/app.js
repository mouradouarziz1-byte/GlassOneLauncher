/* Arabia TV + Radio for Samsung TVs. Plain ES5: the 2016 models run an old WebKit. */
(function () {
  'use strict';

  var REMOTE = 'https://raw.githubusercontent.com/mouradouarziz1-byte/GlassOneLauncher/codex/arabia-tv-android/arabia-tv/app/src/main/assets/channels.json';
  var MIN_REMOTE_CHANNELS = 20, DAY = 24 * 60 * 60 * 1000;
  var CONNECT_TIMEOUT = 25000, MAX_RETRIES = 2, PANEL_TIME = 6000;
  var COLUMNS = 4, CARD_W = 365, CARD_H = 218, GROUP_H = 60, VIEW_H = 924;
  var KEY = { LEFT: 37, UP: 38, RIGHT: 39, DOWN: 40, OK: 13, BACK: 10009, ESC: 27, CH_UP: 427, CH_DOWN: 428,
    PLAY: 415, PAUSE: 19, STOP: 413, PLAY_PAUSE: 10252 };

  // ---- storage, language ----------------------------------------------------
  function load(key, fallback) {
    try { var value = JSON.parse(localStorage.getItem('arabia.' + key)); return value === null ? fallback : value; }
    catch (error) { return fallback; }
  }
  function save(key, value) { try { localStorage.setItem('arabia.' + key, JSON.stringify(value)); } catch (error) { /* storage full or disabled */ } }

  var arabic = load('arabic', false), favorites = load('favorites', []), recent = load('recent', []);
  function t(it, ar) { return arabic ? ar : it; }

  var COUNTRIES = [['MA', 'Marocco', 'المغرب'], ['DZ', 'Algeria', 'الجزائر'], ['TN', 'Tunisia', 'تونس'], ['LY', 'Libia', 'ليبيا'],
    ['MR', 'Mauritania', 'موريتانيا'], ['EG', 'Egitto', 'مصر'], ['SD', 'Sudan', 'السودان'], ['SA', 'Arabia Saudita', 'السعودية'],
    ['AE', 'Emirati Arabi', 'الإمارات'], ['QA', 'Qatar', 'قطر'], ['KW', 'Kuwait', 'الكويت'], ['BH', 'Bahrain', 'البحرين'],
    ['OM', 'Oman', 'عُمان'], ['IQ', 'Iraq', 'العراق'], ['JO', 'Giordania', 'الأردن'], ['LB', 'Libano', 'لبنان'],
    ['PS', 'Palestina', 'فلسطين'], ['SY', 'Siria', 'سوريا'], ['YE', 'Yemen', 'اليمن'], ['SO', 'Somalia', 'الصومال'],
    ['DJ', 'Gibuti', 'جيبوتي'], ['KM', 'Comore', 'جزر القمر'], ['WORLD', 'Internazionali', 'دولية']];
  function countryLabel(code) {
    for (var i = 0; i < COUNTRIES.length; i++) if (COUNTRIES[i][0] === code) return COUNTRIES[i][arabic ? 2 : 1];
    return code;
  }

  // ---- catalog ----------------------------------------------------------------
  function isHttps(url) { return typeof url === 'string' && /^https:\/\/[^\/\s@]+(\/\S*)?$/.test(url); }
  /** Same rule as the Android app: a broken download must never replace a good list. */
  function validCatalog(list) {
    if (!(list instanceof Array) || list.length < MIN_REMOTE_CHANNELS) return false;
    for (var i = 0; i < list.length; i++) {
      var c = list[i];
      if (!c || !c.id || !c.name || !c.arabic || !c.country) return false;
      if ((c.stream && !isHttps(c.stream)) || (c.official && !isHttps(c.official)) || (c.backup && !isHttps(c.backup))) return false;
    }
    return true;
  }
  var stored = load('catalog', null);
  // An update of the app may carry a newer list than the stored one.
  var channels = stored && stored.version === window.ARABIA.version && validCatalog(stored.list) ? stored.list : window.ARABIA.channels;
  var stations = window.ARABIA.stations;

  function refreshCatalog() {
    if (stored && stored.version === window.ARABIA.version && Date.now() - stored.time < DAY && Date.now() >= stored.time) return;
    var request = new XMLHttpRequest();
    request.open('GET', REMOTE, true);
    request.timeout = 15000;
    request.onload = function () {
      var list;
      try { list = JSON.parse(request.responseText); } catch (error) { return; }
      if (request.status !== 200 || !validCatalog(list)) return;
      channels = list;
      save('catalog', { version: window.ARABIA.version, time: Date.now(), list: list });
      if (!current) showSection(section, true);
    };
    request.send();
  }
  function find(id) {
    var i;
    for (i = 0; i < channels.length; i++) if (channels[i].id === id) return channels[i];
    for (i = 0; i < stations.length; i++) if (stations[i].id === id) return stations[i];
    return null;
  }
  function title(item) { return arabic && item.arabic ? item.arabic : item.name; }
  function pick(ids) { var list = []; for (var i = 0; i < ids.length; i++) { var item = find(ids[i]); if (item) list.push(item); } return list; }

  // ---- home -------------------------------------------------------------------
  function el(id) { return document.getElementById(id); }
  function text(parent, className, value) {
    var node = document.createElement('div'); node.className = className; node.textContent = value; parent.appendChild(node); return node;
  }
  var SECTIONS = [['direct', 'Diretta immediata', 'بث فوري'], ['all', 'Tutti i Paesi', 'كل البلدان'], ['favorites', 'Preferiti', 'المفضلة'],
    ['recent', 'Recenti', 'الأخيرة'], ['radio', 'Radio Maroc', 'راديو المغرب'], ['language', 'العربية', 'Italiano']];
  var section = 'direct', menuIndex = 0, cards = [], cardIndex = 0, inMenu = false;

  function drawMenu() {
    var box = el('menuItems'); box.innerHTML = '';
    for (var i = 0; i < SECTIONS.length; i++) {
      text(box, 'item' + (SECTIONS[i][0] === section ? ' on' : '') + (inMenu && i === menuIndex ? ' focus' : ''), SECTIONS[i][arabic ? 2 : 1]);
    }
    document.body.className = document.body.className.replace(/ ?rtl/, '') + (arabic ? ' rtl' : '');
  }
  function sectionItems() {
    var list = [], i;
    if (section === 'radio') return stations;
    if (section === 'favorites') return pick(favorites);
    if (section === 'recent') return pick(recent);
    for (i = 0; i < channels.length; i++) if (section === 'all' || channels[i].stream) list.push(channels[i]);
    return list;
  }
  function tagText(item) {
    if (item.radio) return item.city;
    if (item.stream) return t('▶ Diretta immediata', '▶ بث فوري');
    if (item.access === 'account') return t('Sito · serve account', 'الموقع · يتطلب حساباً');
    if (item.access === 'none') return t('Sito · senza diretta', 'الموقع · بدون بث');
    return t('Sito ufficiale', 'الموقع الرسمي');
  }
  function drawCards() {
    var grid = el('grid'), items = sectionItems(), groups = [], i, g, y = 0;
    grid.innerHTML = ''; cards = [];
    el('heading').textContent = SECTIONS[sectionPosition(section)][arabic ? 2 : 1];
    if (section === 'all') {
      for (i = 0; i < COUNTRIES.length; i++) {
        var part = []; for (g = 0; g < items.length; g++) if (items[g].country === COUNTRIES[i][0]) part.push(items[g]);
        if (part.length) groups.push([countryLabel(COUNTRIES[i][0]), part]);
      }
    } else groups.push(['', items]);
    for (g = 0; g < groups.length; g++) {
      if (groups[g][0]) { text(grid, 'group', groups[g][0]).style.top = y + 'px'; y += GROUP_H; }
      for (i = 0; i < groups[g][1].length; i++) {
        var item = groups[g][1][i], node = document.createElement('div'), column = i % COLUMNS;
        node.className = 'card';
        node.style.top = y + Math.floor(i / COLUMNS) * CARD_H + 'px';
        node.style[arabic ? 'right' : 'left'] = column * CARD_W + 'px';
        text(node, 'name', (favorites.indexOf(item.id) >= 0 ? '★ ' : '') + title(item));
        text(node, 'sub', item.radio ? item.category : countryLabel(item.country));
        text(node, 'tag' + (item.stream ? '' : ' site'), tagText(item));
        grid.appendChild(node);
        cards.push({ item: item, node: node, column: column, top: y + Math.floor(i / COLUMNS) * CARD_H });
      }
      y += Math.ceil(groups[g][1].length / COLUMNS) * CARD_H;
    }
    if (!cards.length) {
      text(grid, '', section === 'favorites' ? t('Nessun preferito. Durante la visione premi OK e scegli “Aggiungi ai preferiti”.', 'لا توجد قنوات مفضلة. أثناء المشاهدة اضغط OK واختر «أضف إلى المفضلة».')
        : t('Qui troverai gli ultimi canali aperti.', 'ستجد هنا آخر القنوات المفتوحة.')).id = 'empty';
    }
  }
  function sectionPosition(name) { for (var i = 0; i < SECTIONS.length; i++) if (SECTIONS[i][0] === name) return i; return 0; }
  function focusCard() {
    for (var i = 0; i < cards.length; i++) cards[i].node.className = 'card' + (!inMenu && i === cardIndex ? ' focus' : '');
    if (!cards.length) { el('grid').style.top = '0px'; return; }
    var card = cards[cardIndex], top = -(parseInt(el('grid').style.top, 10) || 0);
    var margin = card.top < GROUP_H + 1 ? card.top : GROUP_H; // keep the country heading in view
    if (card.top - margin < top) top = card.top - margin;
    if (card.top + CARD_H > top + VIEW_H) top = card.top + CARD_H - VIEW_H;
    el('grid').style.top = -top + 'px';
  }
  function showSection(name, keepPosition) {
    var id = keepPosition && cards[cardIndex] ? cards[cardIndex].item.id : null;
    section = name; menuIndex = sectionPosition(name); cardIndex = 0;
    drawCards();
    for (var i = 0; id && i < cards.length; i++) if (cards[i].item.id === id) { cardIndex = i; break; }
    if (!id) el('grid').style.top = '0px';
    if (!cards.length) inMenu = true;
    drawMenu(); focusCard();
  }
  /** Nearest card in the row above or below, also across country groups of different length. */
  function vertical(step) {
    var from = cards[cardIndex], best = -1, i = cardIndex + step, row = null;
    for (; i >= 0 && i < cards.length; i += step) {
      if (cards[i].top === from.top) continue;
      if (row === null) row = cards[i].top;
      if (cards[i].top !== row) break;
      if (best < 0 || Math.abs(cards[i].column - from.column) < Math.abs(cards[best].column - from.column)) best = i;
    }
    if (best >= 0) cardIndex = best;
  }
  function homeKey(code) {
    var forward = arabic ? KEY.LEFT : KEY.RIGHT, backward = arabic ? KEY.RIGHT : KEY.LEFT;
    if (code === KEY.BACK || code === KEY.ESC) return askExit();
    if (inMenu) {
      if (code === KEY.UP && menuIndex > 0) menuIndex--;
      else if (code === KEY.DOWN && menuIndex < SECTIONS.length - 1) menuIndex++;
      else if (code === forward && cards.length) { inMenu = false; menuIndex = sectionPosition(section); }
      else if (code === KEY.OK) {
        if (SECTIONS[menuIndex][0] === 'language') { arabic = !arabic; save('arabic', arabic); drawCards(); }
        else { inMenu = false; showSection(SECTIONS[menuIndex][0]); return; }
      }
      drawMenu(); focusCard(); return;
    }
    if (code === forward && cards[cardIndex + 1] && cards[cardIndex + 1].top === cards[cardIndex].top) cardIndex++;
    else if (code === backward) { if (cards[cardIndex].column > 0) cardIndex--; else { inMenu = true; drawMenu(); } }
    else if (code === KEY.UP) vertical(-1);
    else if (code === KEY.DOWN) vertical(1);
    else if (code === KEY.OK || code === KEY.PLAY || code === KEY.PLAY_PAUSE) { openItem(cards[cardIndex].item); return; }
    focusCard();
  }
  function openItem(item) { if (item.stream) play(item); else askOfficial(item); }

  // ---- buttons shared by dialogs and the player panel ---------------------------
  function Buttons(box) {
    var list = [], index = 0;
    function draw() {
      box.innerHTML = '';
      for (var i = 0; i < list.length; i++) text(box, 'button' + (i === index ? ' focus' : ''), list[i][0]);
    }
    this.set = function (buttons, keep) { list = buttons; index = keep ? Math.min(index, list.length - 1) : 0; draw(); };
    this.key = function (code) {
      var step = code === (arabic ? KEY.LEFT : KEY.RIGHT) ? 1 : code === (arabic ? KEY.RIGHT : KEY.LEFT) ? -1 : 0;
      if (step && list[index + step]) { index += step; draw(); }
      else if (code === KEY.OK && list[index]) list[index][1]();
    };
  }
  var dialogOpen = false, dialogButtons = new Buttons(el('dialogButtons'));
  function dialog(heading, message, buttons) {
    dialogOpen = true; el('dialogTitle').textContent = heading; el('dialogText').textContent = message;
    dialogButtons.set(buttons); el('dialog').style.display = 'block';
  }
  function closeDialog() { dialogOpen = false; el('dialog').style.display = 'none'; }
  function askExit() {
    dialog(t('Uscire da Arabia TV?', 'هل تريد الخروج من التطبيق؟'), '', [
      [t('No', 'لا'), closeDialog],
      [t('Sì, esci', 'نعم'), function () { closeDialog(); try { tizen.application.getCurrentApplication().exit(); } catch (error) { /* not on a TV */ } }]]);
  }

  // ---- official pages: they open in the TV browser --------------------------------
  function askOfficial(item) {
    var message = item.access === 'account' ? t('L’emittente chiede di accedere o abbonarsi sul proprio sito.', 'تطلب القناة تسجيل الدخول أو الاشتراك في موقعها.')
      : item.access === 'none' ? t('L’emittente non pubblica una diretta web di questo canale: troverai solo il suo sito.', 'لا تنشر القناة بثاً مباشراً على الويب: ستجد موقعها فقط.')
      : t('Questo canale si guarda sulla pagina ufficiale, che si apre nel browser della TV.', 'تُشاهد هذه القناة على صفحتها الرسمية التي تُفتح في متصفح التلفزيون.');
    if (item.access === 'geo') message += ' ' + t('La diretta può essere limitata ad alcuni Paesi.', 'قد يقتصر البث على بعض البلدان.');
    var buttons = [[t('Apri la pagina', 'افتح الصفحة'), function () { openBrowser(item, item.official); }]];
    if (item.backup) buttons.push([t('Altra fonte', 'مصدر آخر'), function () { openBrowser(item, item.backup); }]);
    buttons.push([t('Chiudi', 'إغلاق'), closeDialog]);
    dialog(title(item), message, buttons);
  }
  function openBrowser(item, url) {
    function failed() { dialog(title(item), t('Questa TV non permette di aprire il browser dall’app. Indirizzo: ', 'لا يسمح هذا التلفزيون بفتح المتصفح من التطبيق. العنوان: ') + url, [[t('Chiudi', 'إغلاق'), closeDialog]]); }
    url = url.replace('https://m.youtube.com/', 'https://www.youtube.com/');
    remember(item);
    try {
      tizen.application.launchAppControl(new tizen.ApplicationControl('http://tizen.org/appcontrol/operation/view', url), null, closeDialog, failed, null);
    } catch (error) { failed(); }
  }
  function remember(item) {
    recent = recent.filter(function (id) { return id !== item.id; });
    recent.unshift(item.id); recent = recent.slice(0, 20); save('recent', recent);
  }

  // ---- video engines ---------------------------------------------------------------
  /** Samsung AVPlay: plays HLS with the TV's own hardware decoder. */
  function AvPlay(listener) {
    var av = webapis.avplay, opened = 0;
    /** Answers about a channel the user already left are ignored. */
    function only(mine, callback) { return function () { if (mine === opened) callback(); }; }
    function state() { try { return av.getState(); } catch (error) { return 'NONE'; } }
    this.open = function (url) {
      this.close();
      var mine = opened, failed = only(mine, listener.failed);
      try {
        av.open(url);
        av.setListener({
          onbufferingstart: only(mine, listener.buffering), onbufferingcomplete: only(mine, listener.ready), onstreamcompleted: failed,
          oncurrentplaytime: only(mine, listener.progress), onerror: failed
        });
        av.setDisplayRect(0, 0, 1920, 1080);
        av.setDisplayMethod('PLAYER_DISPLAY_MODE_LETTER_BOX');
        av.prepareAsync(only(mine, function () { try { av.play(); listener.ready(); } catch (error) { failed(); } }), failed);
      } catch (error) { failed(); }
    };
    this.pause = function () { if (state() === 'PLAYING') av.pause(); };
    this.close = function () {
      opened++;
      try { if (state() !== 'NONE' && state() !== 'IDLE') av.stop(); } catch (error) { /* already stopped */ }
      try { if (state() !== 'NONE') av.close(); } catch (error) { /* already closed */ }
    };
  }
  /** Outside a TV (tests on a computer). */
  function HtmlVideo(listener) {
    var video = document.createElement('video'); el('avplay').parentNode.insertBefore(video, el('radioArt'));
    video.addEventListener('playing', listener.ready); video.addEventListener('waiting', listener.buffering);
    video.addEventListener('timeupdate', listener.progress);
    video.addEventListener('error', function () { if (video.getAttribute('src')) listener.failed(); });
    this.open = function (url) { video.src = url; var started = video.play(); if (started && started['catch']) started['catch'](function () { /* reported by "error" */ }); };
    this.pause = function () { video.pause(); };
    this.close = function () { video.pause(); video.removeAttribute('src'); video.load(); };
  }

  // ---- player ------------------------------------------------------------------------
  var engine = null, current = null, source = 0, retries = 0, paused = false, failedForGood = false, session = 0;
  var panelOpen = false, panelTimer = null, watchdog = null, retryTimer = null, playerButtons = new Buttons(el('panelButtons'));

  function createEngine() {
    var listener = {
      buffering: function () { if (current && !paused) { el('spinner').style.display = 'block'; armWatchdog(); } },
      ready: function () { if (current) { retriesDone(); } },
      progress: function () { if (current && !paused) retriesDone(); },
      failed: function () { if (current && !paused) onFailure(); }
    };
    var onTv = false; try { onTv = !!webapis.avplay; } catch (error) { onTv = false; }
    return onTv ? new AvPlay(listener) : new HtmlVideo(listener);
  }
  function retriesDone() {
    clearTimeout(watchdog); el('spinner').style.display = 'none';
    if (retries || el('panelStatus').textContent !== liveText()) { retries = 0; status(liveText()); }
  }
  function liveText() { return current.radio ? current.description : t('In diretta', 'مباشر') + ' · ' + countryLabel(current.country); }
  function armWatchdog() { clearTimeout(watchdog); watchdog = setTimeout(onFailure, CONNECT_TIMEOUT); }
  function status(message) { el('panelStatus').textContent = message; }
  function sources(item) { return item.sources || [item.stream]; }

  function play(item) {
    current = item; source = 0; retries = 0; failedForGood = false;
    remember(item);
    if (document.body.className.indexOf('playing') < 0) document.body.className += ' playing';
    el('radioArt').style.display = item.radio ? 'block' : 'none'; el('radioArt').textContent = item.radio ? item.logo : '';
    el('panelTitle').textContent = title(item);
    el('panelHelp').textContent = t('▲ ▼ o CH: cambia canale   ·   OK: comandi   ·   Indietro: elenco', '▲ ▼ أو CH: تغيير القناة   ·   OK: الأوامر   ·   رجوع: القائمة');
    connect(); showPanel();
  }
  function connect() {
    if (!engine) engine = createEngine();
    paused = false; session++; clearTimeout(retryTimer);
    status(t('Connessione…', 'جارٍ الاتصال…')); el('spinner').style.display = 'block';
    screenSaver(false); armWatchdog();
    engine.open(sources(current)[source]);
  }
  function onFailure() {
    if (!current || failedForGood) return;
    clearTimeout(watchdog); clearTimeout(retryTimer);
    var mine = session;
    engine.close();
    if (retries < MAX_RETRIES) {
      retries++; source = (source + 1) % sources(current).length;
      status(t('Connessione interrotta: riprovo…', 'انقطع الاتصال: جارٍ إعادة المحاولة…')); showPanel();
      retryTimer = setTimeout(function () { if (current && session === mine) connect(); }, 1500 * retries);
      return;
    }
    failedForGood = true; el('spinner').style.display = 'none'; screenSaver(true);
    status(current.radio ? t('La radio non risponde. Controlla la rete o scegli un’altra stazione.', 'المحطة لا تستجيب. تحقق من الشبكة أو اختر محطة أخرى.')
      : t('Diretta non disponibile: il canale può essere fermo o limitato al suo Paese. Prova la pagina ufficiale.', 'البث غير متاح: قد تكون القناة متوقفة أو محصورة في بلدها. جرّب الصفحة الرسمية.'));
    showPanel();
  }
  function stopPlayer() {
    clearTimeout(watchdog); clearTimeout(retryTimer); clearTimeout(panelTimer); session++;
    var last = current; current = null; if (engine) engine.close();
    panelOpen = false; el('spinner').style.display = 'none'; screenSaver(true);
    document.body.className = document.body.className.replace(/ ?playing/, '');
    showSection(section, true);
    for (var i = 0; last && i < cards.length; i++) if (cards[i].item.id === last.id) { cardIndex = i; break; }
    focusCard();
  }
  function togglePause() {
    if (failedForGood) { retries = 0; failedForGood = false; connect(); showPanel(); return; }
    if (paused) { connect(); } // Live: reconnect, so the picture is the current one.
    else { paused = true; clearTimeout(watchdog); clearTimeout(retryTimer); engine.pause(); el('spinner').style.display = 'none'; status(t('In pausa', 'متوقف مؤقتاً')); screenSaver(true); }
    showPanel();
  }
  function toggleFavorite() {
    var at = favorites.indexOf(current.id);
    if (at >= 0) favorites.splice(at, 1); else favorites.push(current.id);
    save('favorites', favorites); showPanel();
  }
  function zap(step) {
    var list = sectionItems().filter(function (item) { return item.stream; }), at = -1;
    for (var i = 0; i < list.length; i++) if (list[i].id === current.id) at = i;
    if (list.length > 1) play(list[(at + step + list.length) % list.length]);
  }
  function showPanel() {
    var buttons = [[failedForGood ? t('Riprova', 'أعد المحاولة') : paused ? t('Riprendi', 'استئناف') : t('Pausa', 'إيقاف مؤقت'), togglePause],
      [favorites.indexOf(current.id) >= 0 ? t('★ Togli dai preferiti', '★ إزالة من المفضلة') : t('☆ Aggiungi ai preferiti', '☆ أضف إلى المفضلة'), toggleFavorite]];
    if (current.official) buttons.push([t('Pagina ufficiale', 'الصفحة الرسمية'), function () { var item = current; stopPlayer(); askOfficial(item); }]);
    playerButtons.set(buttons, panelOpen);
    panelOpen = true; el('panel').style.display = 'block';
    clearTimeout(panelTimer);
    if (!failedForGood && !paused && !current.radio) panelTimer = setTimeout(hidePanel, PANEL_TIME);
  }
  function hidePanel() { panelOpen = false; el('panel').style.display = 'none'; }
  function playerKey(code) {
    if (code === KEY.BACK || code === KEY.ESC || code === KEY.STOP) { stopPlayer(); return; }
    if (code === KEY.UP || code === KEY.CH_UP) { zap(1); return; }
    if (code === KEY.DOWN || code === KEY.CH_DOWN) { zap(-1); return; }
    if (code === KEY.PLAY_PAUSE || (code === KEY.PAUSE && !paused) || (code === KEY.PLAY && (paused || failedForGood))) { togglePause(); return; }
    if (code !== KEY.OK && code !== KEY.LEFT && code !== KEY.RIGHT) return;
    if (!panelOpen) { showPanel(); return; }
    playerButtons.key(code);
    if (current && !dialogOpen && panelOpen) showPanel();
  }
  function screenSaver(enabled) {
    try {
      var states = webapis.appcommon.AppCommonScreenSaverState;
      webapis.appcommon.setScreenSaver(enabled ? states.SCREEN_SAVER_ON : states.SCREEN_SAVER_OFF, function () {}, function () {});
    } catch (error) { /* not on a TV */ }
  }

  // ---- start ---------------------------------------------------------------------------
  document.addEventListener('keydown', function (event) {
    var code = event.keyCode;
    if (dialogOpen) { if (code === KEY.BACK || code === KEY.ESC) closeDialog(); else dialogButtons.key(code); }
    else if (current) playerKey(code);
    else homeKey(code);
    event.preventDefault();
  });
  // Samsung policy: a hidden app must stop its video, exactly like the Return key.
  document.addEventListener('visibilitychange', function () { if (document.hidden && current) stopPlayer(); });
  ['MediaPlayPause', 'MediaPlay', 'MediaPause', 'MediaStop', 'ChannelUp', 'ChannelDown'].forEach(function (name) {
    try { tizen.tvinputdevice.registerKey(name); } catch (error) { /* missing on this remote */ }
  });
  showSection('direct');
  refreshCatalog();
}());
