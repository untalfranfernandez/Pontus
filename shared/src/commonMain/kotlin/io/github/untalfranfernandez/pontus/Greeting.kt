package io.github.untalfranfernandez.pontus

class Greeting {
    private val platform = getPlatform()

    fun greet(): String = sayHello(platform.name)
}
