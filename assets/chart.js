/* Свічковий графік на чистому canvas — без зовнішніх бібліотек,
   щоб застосунок лишався одним статичним файлом і працював офлайн. */
const Chart = (() => {

  const C = {
    up: '#22c55e', dn: '#ef4444', grid: '#243044', text: '#8b97ad',
    ema20: '#4f8cff', ema50: '#f59e0b', vol: 'rgba(79,140,255,.22)',
  };

  const fmtPrice = p => {
    if (p >= 1000) return p.toFixed(0);
    if (p >= 10) return p.toFixed(2);
    if (p >= 1) return p.toFixed(3);
    return p.toFixed(5);
  };

  const draw = (canvas, candles, ema20, ema50) => {
    const dpr = window.devicePixelRatio || 1;
    const cssW = canvas.clientWidth || 340;
    const cssH = 220;
    canvas.style.height = cssH + 'px';
    canvas.width = Math.round(cssW * dpr);
    canvas.height = Math.round(cssH * dpr);
    const ctx = canvas.getContext('2d');
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, cssW, cssH);

    const view = candles.slice(-70);
    if (!view.length) return;
    const offset = candles.length - view.length;

    const padR = 54, padT = 8, padB = 16;
    const volH = 34;
    const plotW = cssW - padR;
    const plotH = cssH - padT - padB - volH;

    let hi = -Infinity, lo = Infinity;
    for (const k of view) { hi = Math.max(hi, k.h); lo = Math.min(lo, k.l); }
    for (const arr of [ema20, ema50]) {
      for (let i = offset; i < candles.length; i++) {
        const v = arr[i];
        if (v != null) { hi = Math.max(hi, v); lo = Math.min(lo, v); }
      }
    }
    const pad = (hi - lo) * 0.06 || hi * 0.01;
    hi += pad; lo -= pad;
    const y = p => padT + plotH - ((p - lo) / (hi - lo)) * plotH;

    // сітка + шкала цін
    ctx.font = '10px -apple-system,system-ui,sans-serif';
    ctx.textBaseline = 'middle';
    ctx.lineWidth = 1;
    for (let i = 0; i <= 4; i++) {
      const p = lo + (hi - lo) * (i / 4);
      const py = Math.round(y(p)) + 0.5;
      ctx.strokeStyle = C.grid;
      ctx.beginPath(); ctx.moveTo(0, py); ctx.lineTo(plotW, py); ctx.stroke();
      ctx.fillStyle = C.text;
      ctx.fillText(fmtPrice(p), plotW + 6, py);
    }

    // обсяги
    const maxV = Math.max(...view.map(k => k.v)) || 1;
    ctx.fillStyle = C.vol;
    const bw = plotW / view.length;
    view.forEach((k, i) => {
      const h = (k.v / maxV) * volH;
      ctx.fillRect(i * bw + bw * 0.15, cssH - padB - h, bw * 0.7, h);
    });

    // свічки
    view.forEach((k, i) => {
      const x = i * bw + bw / 2;
      const col = k.c >= k.o ? C.up : C.dn;
      ctx.strokeStyle = col; ctx.fillStyle = col;
      ctx.beginPath();
      ctx.moveTo(Math.round(x) + 0.5, y(k.h));
      ctx.lineTo(Math.round(x) + 0.5, y(k.l));
      ctx.stroke();
      const yo = y(k.o), yc = y(k.c);
      const top = Math.min(yo, yc);
      const h = Math.max(1.5, Math.abs(yc - yo));
      ctx.fillRect(x - bw * 0.32, top, bw * 0.64, h);
    });

    // ковзні середні
    const line = (arr, color) => {
      ctx.strokeStyle = color; ctx.lineWidth = 1.6;
      ctx.beginPath();
      let started = false;
      for (let i = 0; i < view.length; i++) {
        const v = arr[offset + i];
        if (v == null) { started = false; continue; }
        const x = i * bw + bw / 2, py = y(v);
        if (!started) { ctx.moveTo(x, py); started = true; } else ctx.lineTo(x, py);
      }
      ctx.stroke();
    };
    line(ema20, C.ema20);
    line(ema50, C.ema50);

    // остання ціна
    const lastC = view[view.length - 1].c;
    const ly = y(lastC);
    ctx.setLineDash([3, 3]);
    ctx.strokeStyle = '#e8edf7'; ctx.lineWidth = 1;
    ctx.beginPath(); ctx.moveTo(0, ly); ctx.lineTo(plotW, ly); ctx.stroke();
    ctx.setLineDash([]);
    ctx.fillStyle = '#e8edf7';
    ctx.fillRect(plotW + 2, ly - 8, padR - 4, 16);
    ctx.fillStyle = '#0b0f17';
    ctx.fillText(fmtPrice(lastC), plotW + 6, ly);

    // легенда
    ctx.fillStyle = C.ema20; ctx.fillText('EMA20', 6, 10);
    ctx.fillStyle = C.ema50; ctx.fillText('EMA50', 48, 10);
  };

  return { draw, fmtPrice };
})();
