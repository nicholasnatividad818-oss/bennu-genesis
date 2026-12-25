package com.example

import android.app.Application
import com.google.firebase.FirebaseApp

/** Installs Firebase App Check before any Auth or Firestore request is made. */
class BennuGenesisApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Play Integrity in release builds, the debug provider in debug builds
        // (see src/release and src/debug AppCheckSetup.kt).
        // Without google-services.json there is no Firebase app; the offline screens still work.
        if (FirebaseApp.initializeApp(this) != null) AppCheckSetup.install()
    }
}
