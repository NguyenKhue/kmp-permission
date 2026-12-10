package dev.lowtide.permission.sample

import androidx.compose.ui.window.ComposeUIViewController
import dev.lowtide.permission.PermissionsIos
import platform.UIKit.UIViewController

/** Called from Swift as `MainViewControllerKt.MainViewController()`. */
public fun MainViewController(): UIViewController = ComposeUIViewController {
    // The real controller is one instance for the process: the library hands it out lazily, so
    // every screen here queues its prompts on the same one. FakePermissionController is still
    // around as an example of a controller a preview or a test can substitute.
    SampleApp(PermissionsIos.controller)
}
