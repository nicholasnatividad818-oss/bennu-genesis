package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.billing.BennuBillingProducts
import com.example.domain.MegasystemData
import com.example.domain.MegasystemPhysicsEngine
import com.example.export.PdfDossierGenerator
import com.example.model.CoastalSitePreset
import com.example.model.SimulationPreset
import com.example.ui.AdvisorViewModel
import com.example.ui.MegasystemViewModel
import com.example.ui.theme.BennuGenesisTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
// Tall enough that LazyColumn composes every card, so the test can find them by tag.
@Config(sdk = [36], qualifiers = "w411dp-h9000dp")
class BennuAppEndToEndTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `end to end navigation across dashboard, blueprint, simulator, site check, vault, advisor, and impact`() {
        val viewModel = MegasystemViewModel()
        val advisorViewModel = AdvisorViewModel()
        var sharedBriefTriggered = false
        var exportPdfTriggered = false
        var exportCsvTriggered = false
        var exportJsonTriggered = false

        composeRule.setContent {
            BennuGenesisTheme(darkTheme = true) {
                BennuGenesisApp(
                    viewModel = viewModel,
                    advisorViewModel = advisorViewModel,
                    isDarkTheme = true,
                    onShareBrief = { sharedBriefTriggered = true },
                    onExportPdfDossier = { exportPdfTriggered = true },
                    onExportCsv = { exportCsvTriggered = true },
                    onExportJson = { exportJsonTriggered = true },
                )
            }
        }

        // 0. Main Dashboard displays real-time telemetry gauges & unit toggle
        composeRule.onNodeWithText("Megasystem Telemetry Console").assertIsDisplayed()
        composeRule.onNodeWithTag("dashboard_units_toggle").performClick()
        composeRule.onNodeWithTag("dash_dispatch_water_first").performScrollTo().performClick()
        composeRule.onNodeWithTag("dash_fault_otec_pipe_fouling").performScrollTo().performClick()
        composeRule.onNodeWithTag("gauge_card_renewable").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("gauge_card_desalination").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("gauge_card_hydrogen").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("gauge_card_otec").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("gauge_card_gravity_storage").performScrollTo().assertIsDisplayed()

        // 0b. Open SCADA Fault Lab, Plume & Permitting, and Finance Tornado from Dashboard
        composeRule.onNodeWithTag("dashboard_open_fault_lab").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("SCADA Fault Lab & Alarms").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_dashboard").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_open_plume_permitting").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Plume Dispersion & Permitting").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_dashboard").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_open_finance_tornado").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bankability & Tornado Studio").assertIsDisplayed()
        composeRule.onNodeWithTag("finance_unlock_pro_button").performScrollTo().assertIsDisplayed()

        // 1. Navigate to Blueprint screen and tap interactive hotspot
        composeRule.onNodeWithTag("nav_blueprint").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bennu Ocean Genesis Blueprint").assertIsDisplayed()
        composeRule.onNodeWithTag("hotspot_otec").performClick()

        // 2. Subsystem sheet opens and jumps to Simulator when tapping Tune button
        composeRule.onNodeWithTag("tune_in_simulator_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Phase-1 Coupled System Simulator").assertIsDisplayed()

        // 3. Free tier triggers paywall on commercial exports, Share Brief remains free
        composeRule.onNodeWithTag("sim_export_pdf_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pro_paywall_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("paywall_dismiss_button").performClick()
        assertFalse(exportPdfTriggered)

        composeRule.onNodeWithTag("share_brief_button").performClick()
        assertTrue(sharedBriefTriggered)

        // Unlock Bennu Pro entitlement and verify commercial features run unlocked
        composeRule.runOnUiThread {
            viewModel.applyBillingEntitlement(true, BennuBillingProducts.ENTERPRISE_LIFETIME)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sim_auto_optimize_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("sim_export_csv_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("sim_export_json_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("sim_preset_peak_solar_surplus").performScrollTo().performClick()
        composeRule.onNodeWithTag("buoy_fetch_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("export_pdf_button").performClick()
        assertTrue(exportPdfTriggered)
        assertTrue(exportCsvTriggered)
        assertTrue(exportJsonTriggered)

        // 4. Navigate to Site Check via Dashboard card and test Southern California preset
        composeRule.onNodeWithTag("nav_dashboard").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_open_site_check").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Site Feasibility & Phased Rollout").assertIsDisplayed()
        composeRule.onNodeWithTag("site_preset_socal_bight").performScrollTo().performClick()
        composeRule.onNodeWithText("Selective Site (Exclude Baseload OTEC)").assertIsDisplayed()

        // 5. Navigate to Cloud Vault tab and verify Google Sign-In auth gate
        composeRule.onNodeWithTag("nav_vault").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Save & Compare Coastal Designs").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()

        // 6. Navigate to Advisor tab and jump into Impact & Guardrails
        composeRule.onNodeWithTag("nav_advisor").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bennu Technical Advisor").assertIsDisplayed()
        composeRule.onNodeWithTag("advisor_open_impact_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("System Impact & Real-World Guardrails").assertIsDisplayed()
        composeRule.onNodeWithTag("impact_export_pdf_button").performScrollTo().assertIsDisplayed()

        // 7. Open Bennu Pro & Commercial Licensing screen from TopBar
        composeRule.onNodeWithTag("open_pro_upgrade_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bennu Pro & Commercial Licensing").assertIsDisplayed()
        composeRule.onNodeWithTag("pro_restore_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `pdf dossier page renderers draw all four standalone pages without errors`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val inputs = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL)
        val outputs = MegasystemPhysicsEngine.simulate(inputs)
        val siteInputs = MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA)
        val report = MegasystemPhysicsEngine.evaluateSite(siteInputs)

        val bmp1 = android.graphics.Bitmap.createBitmap(612, 792, android.graphics.Bitmap.Config.ARGB_8888)
        val bmp2 = android.graphics.Bitmap.createBitmap(612, 792, android.graphics.Bitmap.Config.ARGB_8888)
        val bmp3 = android.graphics.Bitmap.createBitmap(612, 792, android.graphics.Bitmap.Config.ARGB_8888)
        val bmp4 = android.graphics.Bitmap.createBitmap(612, 792, android.graphics.Bitmap.Config.ARGB_8888)

        PdfDossierGenerator.renderPage1ToCanvas(
            android.graphics.Canvas(bmp1),
            context = context,
            siteName = "Kailua-Kona, Hawaii",
            inputs = inputs,
            outputs = outputs,
        )
        PdfDossierGenerator.renderPage2ToCanvas(android.graphics.Canvas(bmp2), inputs, outputs)
        PdfDossierGenerator.renderPage3ToCanvas(android.graphics.Canvas(bmp3), outputs)
        PdfDossierGenerator.renderPage4ToCanvas(android.graphics.Canvas(bmp4), siteInputs, report)

        assertTrue(bmp1.width == 612 && bmp2.width == 612 && bmp3.width == 612 && bmp4.height == 792)
        bmp1.recycle()
        bmp2.recycle()
        bmp3.recycle()
        bmp4.recycle()
    }
}
