@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.example.puppet

internal actual object BrowserRoutes {
    actual fun current(): String = currentRoutes()
    actual fun push(encoded: String) = pushRoute(encoded)
    actual fun back() = goBack()
    actual fun listen(onChange: (String) -> Unit) = listenForRoutes(onChange)
    actual fun stopListening() = stopRouteListener()
}

private fun currentRoutes(): String = js("globalThis.puppetForgeRoutes.current()")
private fun pushRoute(encoded: String): Unit = js("globalThis.puppetForgeRoutes.push(encoded)")
private fun goBack(): Unit = js("globalThis.puppetForgeRoutes.back()")
private fun listenForRoutes(onChange: (String) -> Unit): Unit = js("globalThis.puppetForgeRoutes.listen(onChange)")
private fun stopRouteListener(): Unit = js("globalThis.puppetForgeRoutes.stopListening()")
