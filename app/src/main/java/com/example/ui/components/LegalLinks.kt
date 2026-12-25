package com.example.ui.components

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag

/** Served from the repo's docs/ folder by GitHub Pages. Use the same URLs in Play Console. */
const val PRIVACY_POLICY_URL = "https://nicholasnatividad818-oss.github.io/bennu-genesis/privacy.html"

@Composable
fun PrivacyPolicyLink(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    TextButton(
        onClick = { runCatching { uriHandler.openUri(PRIVACY_POLICY_URL) } },
        modifier = modifier.testTag("privacy_policy_link"),
    ) {
        Text("Privacy policy")
    }
}
