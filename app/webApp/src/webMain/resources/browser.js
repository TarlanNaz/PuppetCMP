(() => {
    const routePrefix = "#/modules/";
    const base = location.pathname + location.search;

    function slugFromHash() {
        if (!location.hash.startsWith(routePrefix)) return "";
        try {
            const slug = decodeURIComponent(location.hash.slice(routePrefix.length));
            return /^[a-z0-9][a-z0-9_-]*$/i.test(slug) ? slug : "";
        } catch {
            return "";
        }
    }

    function current() {
        const slug = slugFromHash();
        const saved = history.state?.puppetForge;
        return Array.isArray(saved) && (saved.at(-1) ?? "") === slug ? saved.join("\n") : slug;
    }

    function push(encoded) {
        const stack = encoded ? encoded.split("\n") : [];
        const slug = stack.at(-1);
        history.pushState({ puppetForge: stack }, "", slug ? base + routePrefix + encodeURIComponent(slug) : base);
    }

    // Прямой вход в детали также получает каталог в истории браузера.
    if (!Array.isArray(history.state?.puppetForge)) {
        const slug = slugFromHash();
        history.replaceState({ puppetForge: [] }, "", base);
        if (slug) push(slug);
    }

    let listener;
    function stopListening() {
        if (!listener) return;
        window.removeEventListener("popstate", listener);
        window.removeEventListener("hashchange", listener);
        listener = undefined;
    }

    globalThis.puppetForgeRoutes = {
        current,
        push,
        back: () => history.back(),
        listen(onChange) {
            stopListening();
            listener = () => onChange(current());
            window.addEventListener("popstate", listener);
            window.addEventListener("hashchange", listener);
            listener();
        },
        stopListening,
    };

    if ("serviceWorker" in navigator && "PerformanceObserver" in window) {
        const registration = navigator.serviceWorker.register("service-worker.js")
            .then(() => navigator.serviceWorker.ready)
            .catch(() => undefined);
        // Самый первый запуск может загрузить хешированные WASM-файлы до активации worker.
        new PerformanceObserver(entries => {
            const wasmAndScripts = entries.getEntries().map(entry => entry.name)
                .filter(name => /\.(wasm|m?js)$/.test(new URL(name).pathname));
            if (wasmAndScripts.length) {
                registration.then(ready => ready?.active?.postMessage(wasmAndScripts));
            }
        }).observe({ type: "resource", buffered: true });
    }
})();
