/* Отримання свічок. Пробуємо кілька публічних джерел підряд —
   якщо якесь заблоковане в мережі/регіоні, беремо наступне.
   Останній запасний варіант — згенеровані демо-дані, щоб застосунок
   лишався робочим навіть офлайн. */
const Market = (() => {

  const SYMBOLS = [
    { id: 'BTCUSDT',  name: 'BTC/USDT',  label: 'Bitcoin'  },
    { id: 'ETHUSDT',  name: 'ETH/USDT',  label: 'Ethereum' },
    { id: 'SOLUSDT',  name: 'SOL/USDT',  label: 'Solana'   },
    { id: 'BNBUSDT',  name: 'BNB/USDT',  label: 'BNB'      },
    { id: 'XRPUSDT',  name: 'XRP/USDT',  label: 'XRP'      },
    { id: 'DOGEUSDT', name: 'DOGE/USDT', label: 'Dogecoin' },
    { id: 'ADAUSDT',  name: 'ADA/USDT',  label: 'Cardano'  },
    { id: 'AVAXUSDT', name: 'AVAX/USDT', label: 'Avalanche'},
  ];

  const TF_MS = { '5m': 3e5, '15m': 9e5, '1h': 36e5, '4h': 144e5, '1d': 864e5 };

  const timeout = (ms) => {
    const c = new AbortController();
    setTimeout(() => c.abort(), ms);
    return c.signal;
  };

  const getJSON = async (url) => {
    const r = await fetch(url, { signal: timeout(9000), cache: 'no-store' });
    if (!r.ok) throw new Error('HTTP ' + r.status);
    return r.json();
  };

  const norm = (t, o, h, l, c, v) => ({
    t: +t, o: +o, h: +h, l: +l, c: +c, v: +v,
  });

  const sources = [
    {
      name: 'Binance',
      async fetch(sym, tf, limit) {
        const d = await getJSON(
          `https://api.binance.com/api/v3/klines?symbol=${sym}&interval=${tf}&limit=${limit}`);
        return d.map(k => norm(k[0], k[1], k[2], k[3], k[4], k[5]));
      },
    },
    {
      name: 'Bybit',
      async fetch(sym, tf, limit) {
        const map = { '5m': '5', '15m': '15', '1h': '60', '4h': '240', '1d': 'D' };
        const d = await getJSON(
          `https://api.bybit.com/v5/market/kline?category=spot&symbol=${sym}&interval=${map[tf]}&limit=${Math.min(limit, 1000)}`);
        if (!d.result || !d.result.list) throw new Error('bad payload');
        return d.result.list
          .map(k => norm(k[0], k[1], k[2], k[3], k[4], k[5]))
          .reverse();
      },
    },
    {
      name: 'OKX',
      async fetch(sym, tf, limit) {
        const map = { '5m': '5m', '15m': '15m', '1h': '1H', '4h': '4H', '1d': '1D' };
        const inst = sym.replace(/USDT$/, '-USDT');
        const d = await getJSON(
          `https://www.okx.com/api/v5/market/candles?instId=${inst}&bar=${map[tf]}&limit=${Math.min(limit, 300)}`);
        if (!d.data || !d.data.length) throw new Error('bad payload');
        return d.data
          .map(k => norm(k[0], k[1], k[2], k[3], k[4], k[5]))
          .reverse();
      },
    },
  ];

  /* Детермінований псевдовипадковий ряд — щоб демо-графік не стрибав
     при кожному перемальовуванні. */
  const demo = (sym, tf, limit) => {
    let seed = 0;
    for (const ch of sym + tf) seed = (seed * 31 + ch.charCodeAt(0)) % 2147483647;
    const rnd = () => { seed = (seed * 16807) % 2147483647; return seed / 2147483647; };
    const base = { BTCUSDT: 68000, ETHUSDT: 3400, SOLUSDT: 150, BNBUSDT: 590,
                   XRPUSDT: 0.62, DOGEUSDT: 0.14, ADAUSDT: 0.45, AVAXUSDT: 32 }[sym] || 100;
    const step = TF_MS[tf];
    const now = Math.floor(Date.now() / step) * step;
    const out = [];
    let price = base;
    for (let i = limit - 1; i >= 0; i--) {
      const drift = (rnd() - 0.485) * base * 0.012;
      const o = price;
      const c = Math.max(base * 0.4, o + drift);
      const h = Math.max(o, c) * (1 + rnd() * 0.004);
      const l = Math.min(o, c) * (1 - rnd() * 0.004);
      out.push(norm(now - i * step, o, h, l, c, rnd() * 1000));
      price = c;
    }
    return out;
  };

  /* Повертає { candles, source } */
  const candles = async (sym, tf, limit = 200) => {
    for (const s of sources) {
      try {
        const c = await s.fetch(sym, tf, limit);
        if (c && c.length > 30 && c.every(k => isFinite(k.c) && k.c > 0)) {
          return { candles: c, source: s.name };
        }
      } catch (e) { /* пробуємо наступне джерело */ }
    }
    return { candles: demo(sym, tf, limit), source: 'демо-дані (немає зв\'язку з біржами)' };
  };

  return { SYMBOLS, TF_MS, candles };
})();
