package com.example.pontus

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform