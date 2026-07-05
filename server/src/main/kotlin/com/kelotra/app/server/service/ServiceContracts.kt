package com.kelotra.app.server.service

interface ServerClock {
    fun nowIsoString(): String
}
