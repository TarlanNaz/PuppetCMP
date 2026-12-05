const cacheName = "puppet-forge-shell-v1";
const resourceRoot = "composeResources/com.example.puppet.resources/";
const shell = [
    "./",
    "browser.js",
    "styles.css",
    "webApp.js",
    resourceRoot + "values/strings.commonMain.cvr",
    resourceRoot + "values-en/strings.commonMain.cvr",
    resourceRoot + "drawable/favorite_filled.xml",
    resourceRoot + "drawable/favorite_outline.xml",
];
const scope = new URL(self.registration.scope);
const shellUrl = new URL("./", scope).href;

function isAsset(url) {
    return url.href.startsWith(scope.href) &&
        (url.pathname.startsWith(scope.pathname + "composeResources/") ||
            /\.(wasm|m?js|css)$/.test(url.pathname));
}

self.addEventListener("install", event => {
    event.waitUntil(caches.open(cacheName).then(cache => cache.addAll(shell)));
});

self.addEventListener("activate", event => {
    event.waitUntil((async () => {
        for (const key of await caches.keys()) {
            if (key.startsWith("puppet-forge-shell-") && key !== cacheName) await caches.delete(key);
        }
        await self.clients.claim();
    })());
});

self.addEventListener("message", event => {
    if (!Array.isArray(event.data)) return;
    event.waitUntil((async () => {
        const cache = await caches.open(cacheName);
        await Promise.allSettled(event.data.filter(name => typeof name === "string" && isAsset(new URL(name)))
            .map(async name => {
                if (!await cache.match(name)) await cache.add(name);
            }));
    })());
});

self.addEventListener("fetch", event => {
    const { request } = event;
    const url = new URL(request.url);
    const isShell = request.mode === "navigate" &&
        (url.pathname === scope.pathname || url.pathname === scope.pathname + "index.html");
    if (request.method !== "GET" || (!isShell && !isAsset(url))) return;

    event.respondWith((async () => {
        const cache = await caches.open(cacheName);
        const key = isShell ? shellUrl : request;
        let response;
        try {
            response = await fetch(request);
        } catch (error) {
            const saved = await cache.match(key);
            if (saved) return saved;
            throw error;
        }
        if (response.status === 200) await cache.put(key, response.clone()).catch(() => undefined);
        return response;
    })());
});
