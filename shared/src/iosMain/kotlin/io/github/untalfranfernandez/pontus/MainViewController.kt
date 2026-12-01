package io.github.untalfranfernandez.pontus

import androidx.compose.ui.window.ComposeUIViewController

// Name is fixed: Swift calls it as a PascalCase factory.
@Suppress("FunctionName")
fun MainViewController() = ComposeUIViewController { App() }
