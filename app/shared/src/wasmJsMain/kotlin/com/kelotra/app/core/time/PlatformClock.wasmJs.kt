@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.kelotra.app.core.time

actual fun currentEpochMillis(): Long =
    currentTimeMillisJs().toLong()

private fun currentTimeMillisJs(): Double =
    js("Date.now()")
