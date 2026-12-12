package com.example

import android.app.Application

/** Installs Firebase App Check before any Auth or Firestore request is made. */
class BennuGenesisApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Play Integrity in release builds, the debug provider in debug builds
        // (see src/release and src/debug AppCheckSetup.kt).
        AppCheckSetup.install()
    }
}
