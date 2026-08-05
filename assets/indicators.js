/* Технічні індикатори. Усе рахується локально, у браузері. */
const TA = (() => {

  const sma = (a, p) => {
    const out = new Array(a.length).fill(null);
    let sum = 0;
    for (let i = 0; i < a.length; i++) {
      sum += a[i];
      if (i >= p) sum -= a[i - p];
      if (i >= p - 1) out[i] = sum / p;
    }
    return out;
  };

  const ema = (a, p) => {
    const out = new Array(a.length).fill(null);
    if (a.length < p) return out;
    const k = 2 / (p + 1);
    let prev = a.slice(0, p).reduce((s, v) => s + v, 0) / p;
    out[p - 1] = prev;
    for (let i = p; i < a.length; i++) {
      prev = a[i] * k + prev * (1 - k);
      out[i] = prev;
    }
    return out;
  };

  /* Класичний RSI Вайлдера */
  const rsi = (a, p = 14) => {
    const out = new Array(a.length).fill(null);
    if (a.length <= p) return out;
    let gain = 0, loss = 0;
    for (let i = 1; i <= p; i++) {
      const d = a[i] - a[i - 1];
      if (d >= 0) gain += d; else loss -= d;
    }
    gain /= p; loss /= p;
    out[p] = loss === 0 ? 100 : 100 - 100 / (1 + gain / loss);
    for (let i = p + 1; i < a.length; i++) {
      const d = a[i] - a[i - 1];
      gain = (gain * (p - 1) + (d > 0 ? d : 0)) / p;
      loss = (loss * (p - 1) + (d < 0 ? -d : 0)) / p;
      out[i] = loss === 0 ? 100 : 100 - 100 / (1 + gain / loss);
    }
    return out;
  };

  const macd = (a, fast = 12, slow = 26, sig = 9) => {
    const ef = ema(a, fast), es = ema(a, slow);
    const line = a.map((_, i) => (ef[i] == null || es[i] == null) ? null : ef[i] - es[i]);
    const compact = line.filter(v => v != null);
    const sigCompact = ema(compact, sig);
    const signal = new Array(a.length).fill(null);
    let j = 0;
    for (let i = 0; i < a.length; i++) if (line[i] != null) signal[i] = sigCompact[j++];
    const hist = line.map((v, i) => (v == null || signal[i] == null) ? null : v - signal[i]);
    return { line, signal, hist };
  };

  const bollinger = (a, p = 20, mult = 2) => {
    const mid = sma(a, p);
    const up = new Array(a.length).fill(null);
    const low = new Array(a.length).fill(null);
    for (let i = p - 1; i < a.length; i++) {
      const win = a.slice(i - p + 1, i + 1);
      const m = mid[i];
      const sd = Math.sqrt(win.reduce((s, v) => s + (v - m) ** 2, 0) / p);
      up[i] = m + mult * sd;
      low[i] = m - mult * sd;
    }
    return { mid, up, low };
  };

  /* ATR Вайлдера */
  const atr = (h, l, c, p = 14) => {
    const out = new Array(c.length).fill(null);
    if (c.length <= p) return out;
    const tr = c.map((_, i) => i === 0
      ? h[0] - l[0]
      : Math.max(h[i] - l[i], Math.abs(h[i] - c[i - 1]), Math.abs(l[i] - c[i - 1])));
    let v = tr.slice(1, p + 1).reduce((s, x) => s + x, 0) / p;
    out[p] = v;
    for (let i = p + 1; i < c.length; i++) {
      v = (v * (p - 1) + tr[i]) / p;
      out[i] = v;
    }
    return out;
  };

  const stoch = (h, l, c, p = 14, sm = 3) => {
    const k = new Array(c.length).fill(null);
    for (let i = p - 1; i < c.length; i++) {
      const hh = Math.max(...h.slice(i - p + 1, i + 1));
      const ll = Math.min(...l.slice(i - p + 1, i + 1));
      k[i] = hh === ll ? 50 : ((c[i] - ll) / (hh - ll)) * 100;
    }
    const compact = k.filter(v => v != null);
    const dCompact = sma(compact, sm);
    const d = new Array(c.length).fill(null);
    let j = 0;
    for (let i = 0; i < c.length; i++) if (k[i] != null) d[i] = dCompact[j++];
    return { k, d };
  };

  /* Рівні за свінговими екстремумами останніх барів */
  const levels = (h, l, look = 60, w = 3) => {
    const from = Math.max(w, h.length - look);
    const highs = [], lows = [];
    for (let i = from; i < h.length - w; i++) {
      let isH = true, isL = true;
      for (let j = i - w; j <= i + w; j++) {
        if (j === i) continue;
        if (h[j] >= h[i]) isH = false;
        if (l[j] <= l[i]) isL = false;
      }
      if (isH) highs.push(h[i]);
      if (isL) lows.push(l[i]);
    }
    return { highs, lows };
  };

  const last = a => {
    for (let i = a.length - 1; i >= 0; i--) if (a[i] != null) return a[i];
    return null;
  };

  return { sma, ema, rsi, macd, bollinger, atr, stoch, levels, last };
})();
