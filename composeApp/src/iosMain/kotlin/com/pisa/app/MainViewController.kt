package com.pisa.app

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Called from Swift (`ComposeApp.framework`) as the root view controller of the iOS app. */
fun MainViewController(): UIViewController = ComposeUIViewController {
    App()
}
