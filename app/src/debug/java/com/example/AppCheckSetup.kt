package com.example

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug builds (emulators, AI Studio previews) can't pass Play Integrity, so they use the
 * debug provider. On first run it prints a debug token to Logcat
 * ("Enter this debug secret into the allow list in the Firebase Console…"); register it under
 * App Check → Apps → Manage debug tokens. Never commit that token to the repo.
 */
object AppCheckSetup {
    fun install() {
        Firebase.appCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance(),
        )
    }
}
