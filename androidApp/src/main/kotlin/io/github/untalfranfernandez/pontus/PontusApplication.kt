package io.github.untalfranfernandez.pontus

import android.app.Application

class PontusApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin()
    }
}
