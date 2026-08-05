/* Аналітичний рушій.
   1) Локальний скоринг за індикаторами — працює завжди, без ключів.
   2) Необов'язковий текстовий розбір від Claude, якщо користувач додав свій ключ. */
const Analyst = (() => {

  /* ---------- 1. Локальний рушій ---------- */

  const snapshot = (candles) => {
    const c = candles.map(k => k.c);
    const h = candles.map(k => k.h);
    const l = candles.map(k => k.l);
    const v = candles.map(k => k.v);

    const ema20 = TA.ema(c, 20);
    const ema50 = TA.ema(c, 50);
    const rsi = TA.rsi(c, 14);
    const macd = TA.macd(c);
    const bb = TA.bollinger(c, 20, 2);
    const atr = TA.atr(h, l, c, 14);
    const st = TA.stoch(h, l, c);
    const lv = TA.levels(h, l);

    const price = c[c.length - 1];
    const res = lv.highs.filter(x => x > price).sort((a, b) => a - b)[0]
             ?? Math.max(...h.slice(-40));
    const sup = lv.lows.filter(x => x < price).sort((a, b) => b - a)[0]
             ?? Math.min(...l.slice(-40));

    const volAvg = v.slice(-20).reduce((s, x) => s + x, 0) / 20;
    const volNow = v[v.length - 1];

    const back = Math.min(24, c.length - 1);
    const chg = ((price - c[c.length - 1 - back]) / c[c.length - 1 - back]) * 100;

    return {
      price,
      ema20: TA.last(ema20), ema50: TA.last(ema50),
      ema20Arr: ema20, ema50Arr: ema50,
      rsi: TA.last(rsi),
      macdLine: TA.last(macd.line), macdSig: TA.last(macd.signal),
      macdHist: TA.last(macd.hist),
      macdHistPrev: macd.hist[macd.hist.length - 2] ?? null,
      bbUp: TA.last(bb.up), bbLow: TA.last(bb.low), bbMid: TA.last(bb.mid),
      atr: TA.last(atr),
      stochK: TA.last(st.k), stochD: TA.last(st.d),
      res, sup,
      volRatio: volAvg ? volNow / volAvg : 1,
      chg,
    };
  };

  const score = (s) => {
    const R = [];
    let sc = 0;
    const add = (w, text) => { sc += w; R.push({ w, text }); };

    // Тренд за ковзними
    if (s.ema20 != null && s.ema50 != null) {
      if (s.ema20 > s.ema50) {
        const strong = s.price > s.ema20;
        add(strong ? 22 : 12, strong
          ? 'Висхідний тренд: EMA20 вище EMA50, ціна над обома'
          : 'EMA20 вище EMA50, але ціна просіла під EMA20 — тренд слабшає');
      } else {
        const strong = s.price < s.ema20;
        add(strong ? -22 : -12, strong
          ? 'Спадний тренд: EMA20 нижче EMA50, ціна під обома'
          : 'EMA20 нижче EMA50, але ціна вибилась вище — тиск продавців слабшає');
      }
    }

    // RSI
    if (s.rsi != null) {
      if (s.rsi < 30) add(18, `RSI ${s.rsi.toFixed(0)} — перепроданість, можливий відскок угору`);
      else if (s.rsi > 70) add(-18, `RSI ${s.rsi.toFixed(0)} — перекупленість, ризик корекції вниз`);
      else if (s.rsi > 55) add(9, `RSI ${s.rsi.toFixed(0)} — імпульс на боці покупців`);
      else if (s.rsi < 45) add(-9, `RSI ${s.rsi.toFixed(0)} — імпульс на боці продавців`);
      else R.push({ w: 0, text: `RSI ${s.rsi.toFixed(0)} — нейтрально` });
    }

    // MACD
    if (s.macdHist != null && s.macdHistPrev != null) {
      if (s.macdHist > 0 && s.macdHistPrev <= 0) add(20, 'MACD щойно перетнув сигнальну вгору — свіжий бичачий сигнал');
      else if (s.macdHist < 0 && s.macdHistPrev >= 0) add(-20, 'MACD щойно перетнув сигнальну вниз — свіжий ведмежий сигнал');
      else if (s.macdHist > 0) add(10, 'MACD над сигнальною — імпульс угору триває');
      else add(-10, 'MACD під сигнальною — імпульс униз триває');
    }

    // Смуги Боллінджера
    if (s.bbUp != null) {
      if (s.price > s.bbUp) add(-8, 'Ціна вище верхньої смуги Боллінджера — розтягнуто, ймовірне повернення до середини');
      else if (s.price < s.bbLow) add(8, 'Ціна нижче нижньої смуги Боллінджера — розтягнуто вниз, ймовірний відскок');
    }

    // Стохастик
    if (s.stochK != null && s.stochD != null) {
      if (s.stochK < 20 && s.stochK > s.stochD) add(10, 'Стохастик розвертається з зони перепроданості');
      else if (s.stochK > 80 && s.stochK < s.stochD) add(-10, 'Стохастик розвертається з зони перекупленості');
    }

    // Обсяг
    if (s.volRatio > 1.6) {
      const dir = s.chg >= 0 ? 1 : -1;
      add(dir * 10, `Обсяг у ${s.volRatio.toFixed(1)}× вище середнього — рух підтверджений грошима`);
    } else if (s.volRatio < 0.6) {
      R.push({ w: 0, text: 'Обсяг нижче середнього — рухам бракує підтвердження' });
    }

    // Близькість до рівнів
    if (s.res && s.sup) {
      const toRes = (s.res - s.price) / s.price;
      const toSup = (s.price - s.sup) / s.price;
      if (toRes < 0.008) add(-8, 'Ціна впритул до опору — місця для росту мало');
      else if (toSup < 0.008) add(8, 'Ціна впритул до підтримки — зона, де часто розвертає');
    }

    return { score: Math.max(-100, Math.min(100, sc)), reasons: R };
  };

  const analyse = (candles, symbolName, tf) => {
    const s = snapshot(candles);
    const { score: sc, reasons } = score(s);

    let side = 'WAIT';
    if (sc >= 25) side = 'LONG';
    else if (sc <= -25) side = 'SHORT';

    const conf = Math.min(95, Math.round(Math.abs(sc) * 0.9 + 8));
    const atr = s.atr || s.price * 0.01;

    let entry = s.price, sl = null, tp = null;
    if (side === 'LONG') { sl = s.price - atr * 1.5; tp = s.price + atr * 2.6; }
    if (side === 'SHORT') { sl = s.price + atr * 1.5; tp = s.price - atr * 2.6; }

    const rr = sl && tp ? Math.abs(tp - entry) / Math.abs(entry - sl) : null;

    return {
      symbolName, tf, side, score: sc, confidence: conf,
      entry, sl, tp, rr, snap: s,
      reasons: reasons.sort((a, b) => Math.abs(b.w) - Math.abs(a.w)),
    };
  };

  /* ---------- 2. Розбір від Claude (за наявності ключа) ---------- */

  const N = (x, d = 2) => (x == null ? 'н/д' : Number(x).toFixed(d));

  const buildPrompt = (a) => {
    const s = a.snap;
    return [
      `Ринок: ${a.symbolName}, таймфрейм ${a.tf}.`,
      `Ціна: ${N(s.price, 4)} (зміна за останні 24 бари: ${N(s.chg)}%).`,
      `EMA20 ${N(s.ema20, 4)}, EMA50 ${N(s.ema50, 4)}.`,
      `RSI(14) ${N(s.rsi, 1)}. Стохастик K ${N(s.stochK, 1)} / D ${N(s.stochD, 1)}.`,
      `MACD ${N(s.macdLine, 4)}, сигнальна ${N(s.macdSig, 4)}, гістограма ${N(s.macdHist, 4)}.`,
      `Боллінджер: верх ${N(s.bbUp, 4)}, середина ${N(s.bbMid, 4)}, низ ${N(s.bbLow, 4)}.`,
      `ATR(14) ${N(s.atr, 4)}. Обсяг до середнього: ${N(s.volRatio, 2)}×.`,
      `Найближчий опір ${N(s.res, 4)}, найближча підтримка ${N(s.sup, 4)}.`,
      ``,
      `Локальний рушій дав сигнал ${a.side} зі скором ${a.score} зі 100.`,
      ``,
      `Дай короткий розбір українською: (1) що зараз відбувається на ринку в двох реченнях,`,
      `(2) чи згоден ти з сигналом і чому, (3) головний ризик цієї ідеї,`,
      `(4) на що дивитись далі. Пиши стисло, без вступів і без markdown-заголовків.`,
    ].join('\n');
  };

  const askClaude = async (a, key, model) => {
    const res = await fetch('https://api.anthropic.com/v1/messages', {
      method: 'POST',
      headers: {
        'content-type': 'application/json',
        'x-api-key': key,
        'anthropic-version': '2023-06-01',
        'anthropic-dangerous-direct-browser-access': 'true',
      },
      body: JSON.stringify({
        model,
        max_tokens: 1200,
        output_config: { effort: 'low' },
        system:
          'Ти — досвідчений трейдер-аналітик. Тобі дають готові значення індикаторів; ' +
          'ти пояснюєш ситуацію простою українською мовою. Будь конкретним і чесним щодо ' +
          'невизначеності. Ніколи не обіцяй прибутку. Не вигадуй цифр, яких немає у вхідних даних. ' +
          'Не використовуй внутрішні або системні XML-теги у відповіді.',
        messages: [{ role: 'user', content: buildPrompt(a) }],
      }),
    });

    if (!res.ok) {
      let detail = '';
      try { detail = (await res.json()).error?.message || ''; } catch (e) {}
      if (res.status === 401) throw new Error('Ключ не приймається (401). Перевір, чи скопіював його повністю.');
      if (res.status === 429) throw new Error('Ліміт запитів вичерпано (429). Спробуй за хвилину.');
      throw new Error(`Помилка API ${res.status}. ${detail}`);
    }

    const data = await res.json();
    if (data.stop_reason === 'refusal') {
      throw new Error('Модель відмовилась відповідати на цей запит.');
    }
    return (data.content || [])
      .filter(b => b.type === 'text')
      .map(b => b.text)
      .join('\n')
      .trim();
  };

  return { analyse, askClaude };
})();
