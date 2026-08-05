/* Склеювання всього докупи + рендер. */
(() => {
  const $ = s => document.querySelector(s);
  const $$ = s => [...document.querySelectorAll(s)];

  const S = {
    sym: localStorage.getItem('aitrader.sym') || 'BTCUSDT',
    tf: localStorage.getItem('aitrader.tf') || '1h',
    candles: [],
    source: '',
    prices: {},          // остання відома ціна кожного символу
    lev: 1,
    lastAnalysis: null,
    busy: false,
  };

  const symName = id => (Market.SYMBOLS.find(s => s.id === id) || {}).name || id;
  const fmt = Chart.fmtPrice;
  const money = v => (v < 0 ? '-$' : '$') + Math.abs(v).toFixed(2);
  // компактне число: великі значення без зайвих знаків після коми
  const num = v => {
    if (v == null) return '—';
    const a = Math.abs(v);
    return a >= 100 ? v.toFixed(1) : a >= 1 ? v.toFixed(2) : v.toFixed(4);
  };

  /* ---------- завантаження ринку ---------- */

  async function loadMarket(showSpinner = true) {
    if (showSpinner) $('#src').textContent = 'завантаження…';
    const { candles, source } = await Market.candles(S.sym, S.tf, 200);
    S.candles = candles;
    S.source = source;
    S.prices[S.sym] = candles[candles.length - 1].c;
    $('#src').textContent = 'джерело: ' + source + ' · оновлено ' +
      new Date().toLocaleTimeString('uk-UA', { hour: '2-digit', minute: '2-digit' });
    renderMarket();
    renderTrade();
    refreshOtherPrices();
    const liq = Store.liquidate(S.prices);
    if (liq.length) {
      $('#orderMsg').textContent =
        `Позицію ${liq[0].symName} закрито примусово: збиток з'їв заставу.`;
      renderTrade();
      renderMore();
    }
  }

  /* Позиції можуть бути відкриті по інших монетах, ніж та, що на екрані —
     підтягуємо їхні ціни окремо, щоб P&L був живим. */
  async function refreshOtherPrices() {
    const need = [...new Set(Store.get().positions.map(p => p.sym))]
      .filter(s => s !== S.sym);
    for (const sym of need) {
      try {
        const { candles, source } = await Market.candles(sym, '5m', 50);
        // демо-ряд беремо лише якщо реальної ціни ще взагалі немає,
        // щоб не псувати P&L відкритої позиції вигаданим числом
        if (!source.startsWith('демо') || S.prices[sym] == null) {
          S.prices[sym] = candles[candles.length - 1].c;
        }
      } catch (e) { /* лишаємо попередню відому ціну */ }
    }
    if (need.length) { renderTrade(); Store.liquidate(S.prices); }
  }

  /* ---------- вкладка «Ринок» ---------- */

  function renderMarket() {
    const c = S.candles;
    if (!c.length) return;
    const closes = c.map(k => k.c);
    const price = closes[closes.length - 1];
    const prev = closes[Math.max(0, closes.length - 25)];
    const chg = ((price - prev) / prev) * 100;

    $('#symbolName').textContent = symName(S.sym);
    $('#price').textContent = fmt(price);
    const ch = $('#change');
    ch.textContent = (chg >= 0 ? '+' : '') + chg.toFixed(2) + '%';
    ch.className = 'change ' + (chg >= 0 ? 'up' : 'dn');

    const ema20 = TA.ema(closes, 20);
    const ema50 = TA.ema(closes, 50);
    Chart.draw($('#chart'), c, ema20, ema50);

    const a = Analyst.analyse(c, symName(S.sym), S.tf);
    S.lastSnap = a.snap;
    const s = a.snap;

    const cell = (k, v, sub, cls) =>
      `<div class="ind"><div class="k">${k}</div><div class="v">${v}</div>
       <div class="s ${cls || ''}">${sub}</div></div>`;

    const rsiCls = s.rsi > 70 ? 'dn' : s.rsi < 30 ? 'up' : '';
    const rsiTxt = s.rsi > 70 ? 'перекупленість' : s.rsi < 30 ? 'перепроданість' : 'нейтрально';
    const trendUp = s.ema20 > s.ema50;
    const macdUp = s.macdHist > 0;

    $('#indGrid').innerHTML =
      cell('RSI (14)', s.rsi == null ? '—' : s.rsi.toFixed(0), rsiTxt, rsiCls) +
      cell('Тренд', trendUp ? '↑ вгору' : '↓ вниз',
           trendUp ? 'EMA20 > EMA50' : 'EMA20 < EMA50', trendUp ? 'up' : 'dn') +
      cell('MACD', num(s.macdHist),
           macdUp ? 'бичачий імпульс' : 'ведмежий імпульс', macdUp ? 'up' : 'dn') +
      cell('Обсяг', s.volRatio.toFixed(2) + '×',
           s.volRatio > 1.3 ? 'вище норми' : s.volRatio < 0.7 ? 'нижче норми' : 'у нормі', '');

    $('#lvRes').textContent = fmt(s.res);
    $('#lvSup').textContent = fmt(s.sup);
    $('#lvAtr').textContent = s.atr == null ? '—'
      : fmt(s.atr) + '  (' + ((s.atr / s.price) * 100).toFixed(2) + '%)';
  }

  /* ---------- вкладка «AI» ---------- */

  async function runAnalysis() {
    if (S.busy || !S.candles.length) return;
    S.busy = true;
    const btn = $('#analyzeBtn');
    btn.disabled = true;
    btn.textContent = 'Рахую…';

    const a = Analyst.analyse(S.candles, symName(S.sym), S.tf);
    S.lastAnalysis = a;
    renderSignal(a);

    const key = localStorage.getItem('aitrader.key');
    const model = localStorage.getItem('aitrader.model') || 'claude-opus-5';
    if (key) {
      const box = document.createElement('div');
      box.className = 'card';
      box.innerHTML = '<h4>Розбір від Claude</h4><div class="spinner">AI думає…</div>';
      $('#aiResult').appendChild(box);
      try {
        const text = await Analyst.askClaude(a, key, model);
        box.innerHTML = '<h4>Розбір від Claude</h4><div class="ai-text"></div>';
        box.querySelector('.ai-text').textContent = text;
      } catch (e) {
        box.innerHTML = '<h4>Розбір від Claude</h4><div class="ai-text"></div>';
        box.querySelector('.ai-text').textContent = 'Не вийшло: ' + e.message;
      }
    }

    btn.disabled = false;
    btn.textContent = 'Аналізувати ринок';
    S.busy = false;
  }

  function renderSignal(a) {
    const col = a.side === 'LONG' ? 'var(--up)' : a.side === 'SHORT' ? 'var(--dn)' : 'var(--warn)';
    const label = { LONG: 'LONG ↑', SHORT: 'SHORT ↓', WAIT: 'ЧЕКАТИ' }[a.side];

    const plan = a.side === 'WAIT'
      ? `<div class="plan"><div><div class="k">Ціна</div><div class="v">${fmt(a.entry)}</div></div>
         <div><div class="k">Опір</div><div class="v">${fmt(a.snap.res)}</div></div>
         <div><div class="k">Підтримка</div><div class="v">${fmt(a.snap.sup)}</div></div></div>`
      : `<div class="plan">
         <div><div class="k">Вхід</div><div class="v">${fmt(a.entry)}</div></div>
         <div><div class="k">Стоп</div><div class="v">${fmt(a.sl)}</div></div>
         <div><div class="k">Тейк</div><div class="v">${fmt(a.tp)}</div></div></div>
         <div class="hint">Співвідношення ризик/прибуток ≈ 1 до ${a.rr.toFixed(1)}.
         Стоп і тейк розраховані від ATR — поточної волатильності ринку.</div>`;

    const reasons = a.reasons.slice(0, 7).map(r => {
      const icon = r.w > 0 ? '🟢' : r.w < 0 ? '🔴' : '⚪️';
      return `<li><span class="w">${icon}</span><span>${r.text}</span></li>`;
    }).join('');

    $('#aiResult').className = '';
    $('#aiResult').innerHTML = `
      <div class="signal">
        <div class="sig-head">
          <div class="badge ${a.side}">${label}</div>
          <div class="conf">впевненість<br><b style="font-size:17px;color:${col}">${a.confidence}%</b></div>
        </div>
        <div class="bar"><i style="width:${a.confidence}%;background:${col}"></i></div>
        ${plan}
      </div>
      <div class="card">
        <h3>Чому саме так</h3>
        <ul class="reasons">${reasons}</ul>
      </div>`;
  }

  /* ---------- вкладка «Торги» ---------- */

  function renderTrade() {
    const eq = Store.equity(S.prices);
    const op = Store.openPnl(S.prices);
    $('#balance').textContent = money(eq);
    $('#freeCash').textContent = money(Store.get().cash);
    const el = $('#openPnl');
    el.textContent = (op >= 0 ? '+' : '') + money(op);
    el.className = op >= 0 ? 'up' : 'dn';

    const list = $('#positions');
    const ps = Store.get().positions;
    if (!ps.length) {
      list.innerHTML = '<div class="empty">Відкритих позицій немає</div>';
      return;
    }
    list.innerHTML = ps.map(p => {
      const price = S.prices[p.sym] ?? p.entry;
      const res = Store.pnl(p, price);
      const pct = Store.pnlPct(p, price);
      const cls = res >= 0 ? 'up' : 'dn';
      return `<div class="pos">
        <div class="pos-top">
          <div><span class="pos-sym">${p.symName}</span><span class="side ${p.side}">${p.side} x${p.lev}</span></div>
          <div class="pos-pnl ${cls}">${res >= 0 ? '+' : ''}${money(res)}<br>
            <span style="font-size:12px">${pct >= 0 ? '+' : ''}${pct.toFixed(1)}%</span></div>
        </div>
        <div class="pos-meta">
          <span>вхід <b>${fmt(p.entry)}</b></span>
          <span>зараз <b>${fmt(price)}</b></span>
          <span>обсяг <b>$${p.size.toFixed(0)}</b></span>
        </div>
        <button class="close-btn" data-close="${p.id}">Закрити позицію</button>
      </div>`;
    }).join('');

    list.querySelectorAll('[data-close]').forEach(b => {
      b.onclick = () => {
        const p = Store.get().positions.find(x => x.id === b.dataset.close);
        if (!p) return;
        const rec = Store.close(p.id, S.prices[p.sym] ?? p.entry);
        if (rec) {
          $('#orderMsg').textContent =
            `Закрито ${rec.symName}: ${rec.pnl >= 0 ? '+' : ''}${money(rec.pnl)}`;
        }
        renderTrade(); renderMore();
      };
    });
  }

  function placeOrder(side) {
    const size = parseFloat($('#orderSize').value);
    const price = S.prices[S.sym];
    if (!price) { $('#orderMsg').textContent = 'Ще немає ціни — зачекай секунду.'; return; }
    const r = Store.open({ sym: S.sym, symName: symName(S.sym), side, size, lev: S.lev, price });
    $('#orderMsg').textContent = r.msg;
    renderTrade();
  }

  /* ---------- вкладка «Ще» ---------- */

  function renderMore() {
    const st = Store.stats();
    $('#stats').innerHTML = `
      <div class="stat"><div class="k">Угод закрито</div><div class="v">${st.trades}</div></div>
      <div class="stat"><div class="k">Прибуткових</div><div class="v">${st.winrate.toFixed(0)}%</div></div>
      <div class="stat"><div class="k">Результат</div>
        <div class="v ${st.realized >= 0 ? 'up' : 'dn'}">${st.realized >= 0 ? '+' : ''}${money(st.realized)}</div></div>
      <div class="stat"><div class="k">Найкраща угода</div>
        <div class="v up">+${money(Math.max(0, st.best))}</div></div>`;

    const h = Store.get().history;
    $('#history').innerHTML = h.length
      ? h.slice(0, 25).map(x => `<div class="pos">
          <div class="pos-top">
            <div><span class="pos-sym">${x.symName}</span><span class="side ${x.side}">${x.side} x${x.lev}</span></div>
            <div class="pos-pnl ${x.pnl >= 0 ? 'up' : 'dn'}">${x.pnl >= 0 ? '+' : ''}${money(x.pnl)}</div>
          </div>
          <div class="pos-meta">
            <span>вхід <b>${fmt(x.entry)}</b></span>
            <span>вихід <b>${fmt(x.exit)}</b></span>
            <span>${new Date(x.closedAt).toLocaleString('uk-UA', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' })}</span>
            ${x.reason === 'liquidation' ? '<span class="dn">ліквідація</span>' : ''}
          </div>
        </div>`).join('')
      : '<div class="empty">Історія порожня</div>';
  }

  /* ---------- навігація ---------- */

  function showView(v) {
    $$('.view').forEach(el => el.classList.toggle('active', el.id === 'view-' + v));
    $$('.tab').forEach(el => el.classList.toggle('active', el.dataset.view === v));
    if (v === 'market') renderMarket();
    if (v === 'trade') renderTrade();
    if (v === 'more') renderMore();
    window.scrollTo(0, 0);
  }

  function buildSheet() {
    $('#symbolList').innerHTML = Market.SYMBOLS.map(s =>
      `<div class="sym-item" data-sym="${s.id}"><span>${s.name}</span><small>${s.label}</small></div>`
    ).join('');
    $$('#symbolList .sym-item').forEach(el => {
      el.onclick = async () => {
        S.sym = el.dataset.sym;
        localStorage.setItem('aitrader.sym', S.sym);
        $('#sheet').classList.add('hidden');
        $('#aiResult').className = 'ai-empty card';
        $('#aiResult').textContent = 'Ринок змінено — натисни «Аналізувати ринок».';
        await loadMarket();
      };
    });
  }

  /* ---------- підписки ---------- */

  function wire() {
    $$('.tab').forEach(b => b.onclick = () => showView(b.dataset.view));

    $$('.tf').forEach(b => b.onclick = async () => {
      $$('.tf').forEach(x => x.classList.remove('active'));
      b.classList.add('active');
      S.tf = b.dataset.tf;
      localStorage.setItem('aitrader.tf', S.tf);
      await loadMarket();
    });
    $$('.tf').forEach(b => b.classList.toggle('active', b.dataset.tf === S.tf));

    $('#symbolBtn').onclick = () => $('#sheet').classList.remove('hidden');
    $('#sheetClose').onclick = () => $('#sheet').classList.add('hidden');
    $('.sheet-bg').onclick = () => $('#sheet').classList.add('hidden');

    $('#analyzeBtn').onclick = runAnalysis;

    $('#buyBtn').onclick = () => placeOrder('LONG');
    $('#sellBtn').onclick = () => placeOrder('SHORT');

    $$('.chip[data-pct]').forEach(b => b.onclick = () => {
      const free = Store.get().cash;
      $('#orderSize').value = Math.floor(free * parseFloat(b.dataset.pct) * S.lev);
    });

    $$('#levChips .chip').forEach(b => b.onclick = () => {
      $$('#levChips .chip').forEach(x => x.classList.remove('active'));
      b.classList.add('active');
      S.lev = parseInt(b.dataset.lev, 10);
    });

    $('#saveKey').onclick = () => {
      const k = $('#apiKey').value.trim();
      if (!k) { $('#keyMsg').textContent = 'Поле порожнє.'; return; }
      localStorage.setItem('aitrader.key', k);
      localStorage.setItem('aitrader.model', $('#modelSel').value);
      $('#keyMsg').textContent = 'Збережено. Тепер вкладка AI даватиме ще й текстовий розбір.';
    };
    $('#clearKey').onclick = () => {
      localStorage.removeItem('aitrader.key');
      $('#apiKey').value = '';
      $('#keyMsg').textContent = 'Ключ видалено з пам\'яті браузера.';
    };
    $('#modelSel').onchange = () =>
      localStorage.setItem('aitrader.model', $('#modelSel').value);

    $('#resetBtn').onclick = () => {
      if (confirm('Точно скинути демо-рахунок? Історія зникне.')) {
        Store.reset();
        renderTrade(); renderMore();
        $('#orderMsg').textContent = 'Рахунок скинуто до $' + Store.START;
      }
    };

    window.addEventListener('resize', () => {
      if ($('#view-market').classList.contains('active')) renderMarket();
    });
    document.addEventListener('visibilitychange', () => {
      if (!document.hidden) loadMarket(false);
    });
  }

  /* ---------- старт ---------- */

  async function init() {
    Store.load();
    buildSheet();
    wire();
    if (localStorage.getItem('aitrader.key')) $('#apiKey').value = '••••••••••••';
    $('#modelSel').value = localStorage.getItem('aitrader.model') || 'claude-opus-5';
    renderTrade();
    renderMore();
    await loadMarket();
    setInterval(() => loadMarket(false), 25000);

    if ('serviceWorker' in navigator) {
      navigator.serviceWorker.register('sw.js').catch(() => {});
    }
  }

  init();
})();
