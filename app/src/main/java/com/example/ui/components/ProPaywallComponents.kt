package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.billing.BillingUiState
import com.example.billing.PlayBillingManager
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.SolarAmber

/** Shown wherever a plan can be bought. */
const val SUBSCRIPTION_TERMS = "Monthly and annual plans renew automatically until you cancel. Cancel any time " +
    "in the Google Play Store under Payments & subscriptions."

@Composable
fun ProBadgePill(
    isUnlocked: Boolean,
    modifier: Modifier = Modifier,
) {
    val color = if (isUnlocked) EmeraldHydrogen else SolarAmber
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (!isUnlocked) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Requires Bennu Pro",
                    tint = color,
                    modifier = Modifier.size(11.dp),
                )
            }
            Text(
                text = "PRO",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = color,
            )
        }
    }
}

@Composable
fun ProPaywallDialog(
    featureName: String,
    billingState: BillingUiState,
    onSelectPlanAndOpenStore: (String) -> Unit,
    onOpenPlansScreen: () -> Unit,
    onRequestConsulting: () -> Unit,
    onRestorePurchases: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        modifier = Modifier.testTag("pro_paywall_dialog"),
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.WorkspacePremium,
                contentDescription = null,
                tint = SolarAmber,
            )
        },
        title = {
            Text(
                text = "Unlock Bennu Pro",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = SolarAmber.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "$featureName requires a Bennu Pro subscription or Enterprise Site License. The core telemetry dashboard & physics simulator remain free.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp),
                    )
                }

                PlayBillingManager.catalogItems.forEach { plan ->
                    val accent = if (plan.badge != null) SolarAmber else CyanPrimary
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = plan.title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = billingState.displayPriceFor(plan) ?: "Unavailable",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accent,
                                )
                            }
                            Text(
                                text = plan.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(
                                onClick = { onSelectPlanAndOpenStore(plan.productId) },
                                enabled = billingState.hasLiveStoreProduct(plan.productId),
                                modifier = Modifier.testTag("paywall_select_${plan.productId}"),
                            ) {
                                Text(if (plan.isSubscription) "Subscribe" else "Buy once")
                            }
                        }
                    }
                }

                Text(
                    text = SUBSCRIPTION_TERMS,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                OutlinedButton(
                    onClick = onRequestConsulting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paywall_consulting_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.BusinessCenter,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ask About Site Consulting")
                }

                TextButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paywall_restore_button"),
                ) {
                    Text("Restore Existing Play Purchase")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenPlansScreen,
                modifier = Modifier.testTag("paywall_upgrade_button"),
            ) {
                Text("View Plans")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("paywall_dismiss_button"),
            ) {
                Text("Not Now")
            }
        },
    )
}
