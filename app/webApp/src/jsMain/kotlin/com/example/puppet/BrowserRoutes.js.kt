package com.example.puppet

internal actual object BrowserRoutes {
    actual fun current(): String = js("globalThis.puppetForgeRoutes.current()")
    actual fun push(encoded: String) {
        js("globalThis.puppetForgeRoutes.push(encoded)")
    }
    actual fun back() {
        js("globalThis.puppetForgeRoutes.back()")
    }
    actual fun listen(onChange: (String) -> Unit) {
        js("globalThis.puppetForgeRoutes.listen(onChange)")
    }
    actual fun stopListening() {
        js("globalThis.puppetForgeRoutes.stopListening()")
    }
}
