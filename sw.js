// Sakinah service worker v3 – network first for the app page so every phone gets updates the moment
// it is online; cached copy when offline. Change VERSION on each release.
const VERSION = 'sakinah-v3.7';
const CORE = ['./', './index.html', './manifest.webmanifest', './icon-180.png', './icon-192.png', './icon-512.png', './icon-maskable-512.png'];
self.addEventListener('install', e => {
  e.waitUntil(caches.open(VERSION).then(async c => { await c.addAll(CORE); for (const f of ['./adhan.mp3', './adhan-mishary.mp3', './iftar-dua.mp3']) { try { await c.add(f); } catch (err) {} } }).then(() => self.skipWaiting()));
});
self.addEventListener('activate', e => {
  // Remove old copies, take over, then reload any open Sakinah window so nobody stays on an old version.
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== VERSION).map(k => caches.delete(k))))
    .then(() => self.clients.claim())
    .then(() => self.clients.matchAll({ type: 'window' }))
    .then(cs => Promise.all(cs.map(c => c.navigate(c.url).catch(() => {})))));
});
const fresh = /(\/|index\.html|version\.json|config\.json|media\.json)$/;
function networkFirst(req) {
  return new Promise(resolve => {
    let done = false;
    const fallback = () => caches.match(req, { ignoreSearch: true }).then(r => r || caches.match('./index.html')).then(r => { if (!done) { done = true; resolve(r || Response.error()); } });
    const timer = setTimeout(fallback, 5000);
    fetch(req, { cache: 'no-store' }).then(res => {
      clearTimeout(timer);
      if (res && res.ok) { const copy = res.clone(); caches.open(VERSION).then(c => c.put(req, copy)); }
      if (!done) { done = true; resolve(res); }
    }).catch(() => { clearTimeout(timer); fallback(); });
  });
}
self.addEventListener('fetch', e => {
  const url = new URL(e.request.url);
  if (e.request.method !== 'GET' || url.origin !== location.origin || url.pathname.includes('/downloads/') || url.pathname.includes('/media/') || /\.(mp4|mov|m4v|webm|3gp|mkv)$/i.test(url.pathname)) return;
  if (e.request.mode === 'navigate' || fresh.test(url.pathname)) { e.respondWith(networkFirst(e.request)); return; }
  e.respondWith(caches.match(e.request, { ignoreSearch: true }).then(hit => hit || fetch(e.request).then(res => {
    if (res.ok) { const copy = res.clone(); caches.open(VERSION).then(c => c.put(e.request, copy)); }
    return res;
  })));
});
