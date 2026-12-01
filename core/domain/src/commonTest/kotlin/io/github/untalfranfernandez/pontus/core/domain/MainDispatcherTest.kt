package io.github.untalfranfernandez.pontus.core.domain

import io.github.untalfranfernandez.pontus.core.testing.runTestWithMain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals

class MainDispatcherTest {
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun mainRunsInVirtualTime() =
        runTestWithMain {
            withContext(Dispatchers.Main) { delay(1_000) }

            assertEquals(1_000, currentTime)
        }

    // Children keep running after the body returns; Main must stay usable until runTest finishes.
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun mainAfterBodyReturnsRunsInVirtualTime() =
        runTestWithMain {
            launch {
                withContext(Dispatchers.Main) {
                    delay(1_000)
                    assertEquals(1_000, currentTime)
                }
            }
        }
}
