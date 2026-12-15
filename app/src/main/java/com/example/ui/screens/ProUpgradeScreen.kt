package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.billing.BillingPlanCatalogItem
import com.example.billing.BillingUiState
import com.example.billing.PlayBillingManager
import com.example.ui.components.ProBadgePill
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldHydrogen
import com.example.ui.theme.SolarAmber

@Composable
fun ProUpgradeScreen(
    billingState: BillingUiState,
    isProUnlocked: Boolean,
    activePlanId: String?,
    proOrganizationName: String,
    onUpdateOrgName: (String) -> Unit,
    onPurchasePlan: (String) -> Unit,
    onRestorePurchases: () -> Unit,
    onExportPdfDossier: () -> Unit,
    onRequestConsulting: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val effectiveUnlocked = isProUnlocked || billingState.isProUnlocked
    val effectivePlan = activePlanId ?: billingState.activePlanId

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "GOOGLE PLAY BILLING • AD-FREE MONETIZATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarAmber,
                )
                Text(
                    text = "Bennu Pro & Commercial Licensing",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    text = "Monetize with Play Store subscriptions and enterprise licenses while keeping the app 100% ad-free and Google Play Creator Program compliant.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Current Entitlement & Live Play Billing Connection Card
        item {
            val statusAccent = if (effectiveUnlocked) EmeraldHydrogen else CyanPrimary
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pro_status_card"),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (effectiveUnlocked) Icons.Filled.Verified else Icons.Filled.WorkspacePremium,
                            contentDescription = null,
                            tint = statusAccent,
                            modifier = Modifier.size(26.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (effectiveUnlocked) "ACTIVE LICENSE: ${effectivePlan ?: "BENNU PRO"}" else "CURRENT TIER: FREE EVALUATION",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusAccent,
                            )
                            Text(
                                text = if (effectiveUnlocked) "Commercial PDF Dossier & Enterprise Exports Active" else "Core Telemetry Free • Upgrade for White-Label Commercial Packs",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }

                    Text(
                        text = billingState.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedButton(
                        onClick = onRestorePurchases,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_restore_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Restore Play Store Purchases")
                    }
                }
            }
        }

        // Subscription & Enterprise Product Cards
        items(PlayBillingManager.catalogItems, key = { it.productId }) { plan ->
            PlanTierCard(
                plan = plan,
                priceLabel = billingState.displayPriceFor(plan),
                isOwned = effectivePlan == plan.productId,
                isLiveInStore = billingState.hasLiveStoreProduct(plan.productId),
                isBusy = billingState.isProcessingPurchase,
                onPurchase = { onPurchasePlan(plan.productId) },
            )
        }

        // Sponsor Branding for White-Label PDF Dossier (Paywall Protected)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pro_branding_card"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (effectiveUnlocked) EmeraldHydrogen.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Business,
                                contentDescription = null,
                                tint = CyanPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "White-Label PDF Sponsor Header",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        ProBadgePill(isUnlocked = effectiveUnlocked)
                    }
                    Text(
                        text = if (effectiveUnlocked) {
                            "Pro License active — customize your Sponsor/EPC header for 4-page commercial PDF investor dossiers."
                        } else {
                            "Locked behind Bennu Pro paywall. Subscribe or unlock Enterprise Site License above to customize Sponsor branding and export 4-page commercial PDF dossiers."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = proOrganizationName,
                        onValueChange = onUpdateOrgName,
                        enabled = effectiveUnlocked,
                        label = { Text("Sponsor / Organization Name") },
                        placeholder = { Text("e.g., Pacific Coastal Infrastructure LLC") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_org_name_input"),
                    )
                    FilledTonalButton(
                        onClick = onExportPdfDossier,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_export_pdf_button"),
                    ) {
                        Icon(
                            imageVector = if (effectiveUnlocked) Icons.Filled.PictureAsPdf else Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (effectiveUnlocked) "Export Branded 4-Page PDF" else "Unlock Bennu Pro to Export PDF",
                        )
                    }
                }
            }
        }

        // Play Store Monetization Playbook & Revenue Streams
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "REVENUE ARCHITECTURE & PLAY CONSOLE SETUP",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldHydrogen,
                    )
                    Text(
                        text = "3 Compliant Ways This App Generates Revenue",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    RevenuePointRow(
                        title = "1. Recurring SaaS Subscriptions (bennu_pro_monthly / annual)",
                        detail = "Monthly & annual Google Play Billing plans for coastal engineers, grant writers, and clean-tech investors.",
                    )
                    RevenuePointRow(
                        title = "2. Enterprise One-Time Site License (bennu_enterprise_lifetime)",
                        detail = "High-ticket commercial unlock for EPCs, municipal water boards, and port authorities building ARPA-E or DOE data rooms.",
                    )
                    RevenuePointRow(
                        title = "3. B2B Consulting & Custom Site Funnel",
                        detail = "Use the free Simulator & Feasibility Scorecard as a lead magnet; monetize bespoke bathymetric surveys, OTEC plant sizing, and investor dossiers.",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Button(
                        onClick = onRequestConsulting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_consulting_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BusinessCenter,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send B2B Site Consulting Brief")
                    }
                    Text(
                        text = "Play Console Checklist: Create subscription IDs 'bennu_pro_monthly' and 'bennu_pro_annual' (with base plans) plus in-app product 'bennu_enterprise_lifetime' under Monetize > Products in Google Play Console.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanTierCard(
    plan: BillingPlanCatalogItem,
    priceLabel: String,
    isOwned: Boolean,
    isLiveInStore: Boolean,
    isBusy: Boolean,
    onPurchase: () -> Unit,
) {
    val highlight = if (plan.badge != null || isOwned) SolarAmber else CyanPrimary
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pro_plan_card_${plan.productId}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, highlight.copy(alpha = if (isOwned) 0.9f else 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    plan.badge?.let { badge ->
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = highlight,
                        )
                    }
                    Text(
                        text = plan.title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = plan.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = priceLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = highlight,
                )
            }

            plan.features.forEach { feat ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldHydrogen,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = feat,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Button(
                onClick = onPurchase,
                enabled = !isOwned && !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pro_buy_${plan.productId}"),
            ) {
                Text(
                    text = when {
                        isOwned -> "Active Plan"
                        isLiveInStore && plan.isSubscription -> "Subscribe via Google Play"
                        isLiveInStore -> "Purchase via Google Play"
                        plan.isSubscription -> "Subscribe (SKU: ${plan.productId})"
                        else -> "Unlock License (SKU: ${plan.productId})"
                    },
                )
            }
        }
    }
}

@Composable
private fun RevenuePointRow(
    title: String,
    detail: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
