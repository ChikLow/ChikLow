/* Сервіс-воркер: тримає оболонку застосунку в кеші, щоб він відкривався
   миттєво і працював без мережі. Ринкові дані та запити до API ніколи
   не кешуються — вони мають бути свіжими. */
const CACHE = 'aitrader-v1';
const SHELL = [
  './',
  './index.html',
  './manifest.webmanifest',
  './assets/style.css',
  './assets/indicators.js',
  './assets/market.js',
  './assets/chart.js',
  './assets/ai.js',
  './assets/store.js',
  './assets/app.js',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/apple-touch-icon.png',
];

self.addEventListener('install', e => {
  e.waitUntil(
    caches.open(CACHE).then(c => c.addAll(SHELL)).then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', e => {
  e.waitUntil(
    caches.keys()
      .then(keys => Promise.all(keys.filter(k => k !== CACHE).map(k => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', e => {
  const req = e.request;
  if (req.method !== 'GET') return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;   // біржі та Anthropic — повз кеш

  // Спершу мережа (щоб оновлення доїжджали), кеш — як запасний варіант.
  e.respondWith(
    fetch(req)
      .then(res => {
        const copy = res.clone();
        caches.open(CACHE).then(c => c.put(req, copy)).catch(() => {});
        return res;
      })
      .catch(() => caches.match(req).then(r => r || caches.match('./index.html')))
  );
});
