package dev.lowtide.permission.sample

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

/** Called from Swift as `MainViewControllerKt.MainViewController()`. */
public fun MainViewController(): UIViewController = ComposeUIViewController {
    // iOS has no real controller yet; remember the fake so the screen keeps its statuses.
    SampleApp(remember { FakePermissionController() })
}
