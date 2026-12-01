package io.github.untalfranfernandez.pontus.core.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

/**
 * [runTest] with `Dispatchers.Main` backed by a [StandardTestDispatcher] on the test scheduler,
 * so code dispatching to Main runs in virtual time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun runTestWithMain(testBody: suspend TestScope.() -> Unit): TestResult {
    Dispatchers.setMain(StandardTestDispatcher())
    // shortcut: try/finally covers only targets where runTest blocks (JVM/Android/Native); revisit for JS/Wasm
    try {
        // runTest reuses Main's scheduler when Main is a TestDispatcher, so virtual time stays shared
        return runTest(testBody = testBody)
    } finally {
        Dispatchers.resetMain()
    }
}
