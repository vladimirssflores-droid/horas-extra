// Guarda la app en el teléfono para que abra sin internet.
// IMPORTANTE: cada vez que cambies un archivo de la app, sube este número (v7 -> v8 ...). Eso es lo
// que hace que los navegadores descarguen la versión nueva. Los registros no se tocan: están en localStorage.
const CACHE_PREFIX = "horas-extra-";
const CACHE_NAME = CACHE_PREFIX + "v7";
const ASSETS = [
  "./",
  "./index.html",
  "./css/styles.css",
  "./js/core.js",
  "./js/components.js",
  "./js/app.js",
  "./lib/xlsx.mini.min.js",
  "./manifest.json",
  "./icons/icon-192.png",
  "./icons/icon-512.png",
  "./icons/icon-maskable-192.png",
  "./icons/icon-maskable-512.png",
  "./icons/apple-touch-icon.png"
];

self.addEventListener("install", (event) => {
  // cache: "reload" evita guardar una copia vieja que el navegador tuviera de GitHub Pages (dura 10 min).
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then((cache) => cache.addAll(ASSETS.map((url) => new Request(url, { cache: "reload" }))))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener("activate", (event) => {
  event.waitUntil((async () => {
    const old = (await caches.keys()).filter((key) => key.startsWith(CACHE_PREFIX) && key !== CACHE_NAME);
    await Promise.all(old.map((key) => caches.delete(key)));
    await self.clients.claim();
    if (!old.length) return;
    // Era una actualización: recarga las ventanas abiertas para que muestren la versión nueva.
    const windows = await self.clients.matchAll({ type: "window" });
    await Promise.all(windows.map((client) => client.navigate && client.navigate(client.url).catch(() => {})));
  })());
});

self.addEventListener("fetch", (event) => {
  if (event.request.method !== "GET") return;
  event.respondWith(
    caches.match(event.request).then((cached) => cached || fetch(event.request))
  );
});

// Al tocar el aviso "¿Ya saliste?" se abre la app.
self.addEventListener("notificationclick", (event) => {
  event.notification.close();
  event.waitUntil(
    self.clients.matchAll({ type: "window" }).then((windows) =>
      windows.length ? windows[0].focus() : self.clients.openWindow("./"))
  );
});
