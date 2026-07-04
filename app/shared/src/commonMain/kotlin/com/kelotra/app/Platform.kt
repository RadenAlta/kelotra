package com.kelotra.app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform