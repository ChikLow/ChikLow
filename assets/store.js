/* Демо-портфель. Усе живе в localStorage — на пристрої користувача.
   Жодні ордери нікуди не відправляються. */
const Store = (() => {

  const KEY = 'aitrader.state.v1';
  const START = 10000;

  const blank = () => ({ cash: START, positions: [], history: [] });

  const fmtP = p => p >= 1000 ? p.toFixed(0) : p >= 10 ? p.toFixed(2)
                 : p >= 1 ? p.toFixed(3) : p.toFixed(5);

  let state = blank();

  const load = () => {
    try {
      const raw = localStorage.getItem(KEY);
      if (raw) {
        const p = JSON.parse(raw);
        if (typeof p.cash === 'number' && Array.isArray(p.positions)) {
          state = { cash: p.cash, positions: p.positions, history: p.history || [] };
        }
      }
    } catch (e) { state = blank(); }
    return state;
  };

  const save = () => {
    try { localStorage.setItem(KEY, JSON.stringify(state)); } catch (e) {}
  };

  const get = () => state;

  const margin = p => p.size / p.lev;
  const marginUsed = () => state.positions.reduce((s, p) => s + margin(p), 0);

  const pnl = (p, price) =>
    (price - p.entry) * p.qty * (p.side === 'LONG' ? 1 : -1);

  const pnlPct = (p, price) => (pnl(p, price) / margin(p)) * 100;

  /* Сукупний капітал: вільні гроші + застава + незакритий результат */
  const equity = (prices) => state.cash + marginUsed() +
    state.positions.reduce((s, p) => s + pnl(p, prices[p.sym] ?? p.entry), 0);

  const openPnl = (prices) =>
    state.positions.reduce((s, p) => s + pnl(p, prices[p.sym] ?? p.entry), 0);

  const open = ({ sym, symName, side, size, lev, price }) => {
    const m = size / lev;
    if (!(size > 0)) return { ok: false, msg: 'Вкажи розмір позиції.' };
    if (m > state.cash + 1e-9) {
      return { ok: false, msg: `Не вистачає вільних коштів: потрібно $${m.toFixed(2)}, є $${state.cash.toFixed(2)}.` };
    }
    const p = {
      id: 'p' + Date.now() + Math.floor(Math.random() * 1000),
      sym, symName, side, size, lev,
      entry: price,
      qty: size / price,
      ts: Date.now(),
    };
    state.cash -= m;
    state.positions.push(p);
    save();
    return { ok: true, msg: `${side} ${symName} на $${size.toFixed(0)} відкрито за ${fmtP(price)}` };
  };

  const close = (id, price, reason = 'manual') => {
    const i = state.positions.findIndex(p => p.id === id);
    if (i === -1) return null;
    const p = state.positions[i];
    const res = pnl(p, price);
    state.cash += margin(p) + res;
    if (state.cash < 0) state.cash = 0;
    state.positions.splice(i, 1);
    const rec = {
      ...p, exit: price, pnl: res,
      pnlPct: (res / margin(p)) * 100,
      closedAt: Date.now(), reason,
    };
    state.history.unshift(rec);
    if (state.history.length > 100) state.history.length = 100;
    save();
    return rec;
  };

  /* Примусове закриття, якщо збиток з'їв заставу */
  const liquidate = (prices) => {
    const hit = [];
    for (const p of [...state.positions]) {
      const price = prices[p.sym];
      if (price == null) continue;
      if (pnl(p, price) <= -margin(p) * 0.98) {
        hit.push(close(p.id, price, 'liquidation'));
      }
    }
    return hit;
  };

  const stats = () => {
    const h = state.history;
    const wins = h.filter(x => x.pnl > 0).length;
    const total = h.reduce((s, x) => s + x.pnl, 0);
    return {
      trades: h.length,
      winrate: h.length ? (wins / h.length) * 100 : 0,
      realized: total,
      best: h.length ? Math.max(...h.map(x => x.pnl)) : 0,
    };
  };

  const reset = () => { state = blank(); save(); };

  return { load, save, get, open, close, liquidate, equity, openPnl,
           marginUsed, pnl, pnlPct, stats, reset, START };
})();
