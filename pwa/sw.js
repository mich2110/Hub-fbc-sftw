/* Hub Fábrica de Software — service worker do modo aplicativo (PWA).
 * Estratégia: rede primeiro para a página (sempre a versão nova quando há
 * internet) e cópia local como reserva offline. Dados do Hub não passam
 * por aqui: eles vivem no servidor do Hub, na cópia local (localStorage)
 * e na sincronização Supabase. */
const CACHE = "hub-fabrica-v1";
const CORE = ["./", "./manifest.json", "./icon-192.png", "./icon-512.png"];

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(CACHE).then((cache) => cache.addAll(CORE)).then(() => self.skipWaiting()),
  );
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k))))
      .then(() => self.clients.claim()),
  );
});

self.addEventListener("fetch", (event) => {
  const { request } = event;
  if (request.method !== "GET") return;
  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return; // Supabase e APIs: direto na rede
  event.respondWith(
    fetch(request)
      .then((response) => {
        const copy = response.clone();
        caches.open(CACHE).then((cache) => cache.put(request, copy));
        return response;
      })
      .catch(() =>
        caches.match(request).then((cached) => cached || caches.match("./")),
      ),
  );
});
