package io.github.untalfranfernandez.pontus

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
