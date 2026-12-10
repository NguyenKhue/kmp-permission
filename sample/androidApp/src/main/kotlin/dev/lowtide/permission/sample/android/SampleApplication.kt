package dev.lowtide.permission.sample.android

import android.app.Application
import dev.lowtide.permission.PermissionsAndroid

/**
 * Installs the library before any Activity starts, so the controller can see the first screen and
 * the sample can show the real permission statuses rather than the fake ones.
 */
class SampleApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        PermissionsAndroid.install(this)
    }
}
