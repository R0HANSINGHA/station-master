// Station Master Prep - offline cache. The app is one page, so it is cached whole and works with no network.
// A new build changes this file, which makes the browser install the new worker, fill a new cache and take over;
// the page notices (see app/a3g_update.js) and offers to switch.
const CACHE = 'sm-e2de8ffb19';
const ASSETS = ['./', 'index.html', 'manifest.webmanifest', 'icons/icon-192.png', 'icons/icon-512.png', 'icons/icon-maskable-512.png', 'icons/apple-touch-icon.png', 'icons/favicon-32.png'];
// fetched straight from the network (cache: 'reload'), so a stale copy held by the host's own HTTP cache never ends up in the new cache
const fresh = (c, a) => fetch(new Request(a, { cache: 'reload' })).then(res => { if (!res.ok) throw new Error(a + ' ' + res.status); return c.put(a, res); });
self.addEventListener('install', e => { e.waitUntil(caches.open(CACHE).then(c => Promise.all(ASSETS.map(a => fresh(c, a)))).then(() => self.skipWaiting())); });
// the page can ask for a fresh copy of everything (used when a new build is announced but this worker file did not change)
self.addEventListener('message', e => {
  if (e.data !== 'refresh' || !e.ports[0]) return;
  const port = e.ports[0];
  e.waitUntil(caches.open(CACHE).then(c => Promise.all(ASSETS.map(a => fresh(c, a)))).then(() => port.postMessage('ok'), () => port.postMessage('fail')));
});
self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== CACHE).map(k => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener('fetch', e => {
  const r = e.request, u = new URL(r.url);
  if (r.method !== 'GET') return;
  if (u.origin !== location.origin) return;
  if (/\/(version|site-config|news)\.json$/.test(u.pathname)) return;   // always asked of the network: version.json is how the app learns about a new build, site-config.json holds the site's switches
  e.respondWith(caches.match(r, { ignoreSearch: true }).then(hit => hit || fetch(r).then(res => {
    if (res && res.ok) { const c = res.clone(); caches.open(CACHE).then(k => k.put(r, c)); }
    return res;
  }).catch(() => r.mode === 'navigate' ? caches.match('index.html') : Response.error())));
});
