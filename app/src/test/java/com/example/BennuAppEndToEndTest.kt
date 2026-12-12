package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.domain.MegasystemData
import com.example.domain.MegasystemPhysicsEngine
import com.example.export.PdfDossierGenerator
import com.example.model.CoastalSitePreset
import com.example.model.SimulationPreset
import com.example.ui.AdvisorViewModel
import com.example.ui.MegasystemViewModel
import com.example.ui.theme.BennuGenesisTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BennuAppEndToEndTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `end to end navigation across blueprint, simulator, site check, vault, advisor, and impact`() {
        val viewModel = MegasystemViewModel()
        val advisorViewModel = AdvisorViewModel()
        var sharedBriefTriggered = false
        var exportPdfTriggered = false

        composeRule.setContent {
            BennuGenesisTheme(darkTheme = true) {
                BennuGenesisApp(
                    viewModel = viewModel,
                    advisorViewModel = advisorViewModel,
                    isDarkTheme = true,
                    onShareBrief = { sharedBriefTriggered = true },
                    onExportPdfDossier = { exportPdfTriggered = true },
                )
            }
        }

        // 1. Blueprint screen displays title and interactive hotspot
        composeRule.onNodeWithText("Bennu Ocean Genesis Blueprint").assertIsDisplayed()
        composeRule.onNodeWithTag("hotspot_otec").performClick()

        // 2. Subsystem sheet opens and jumps to Simulator when tapping Tune button
        composeRule.onNodeWithTag("tune_in_simulator_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Realistic Phase-1 Capacity Simulator").assertIsDisplayed()

        // 3. Switch Simulator preset, verify buoy & seasonal cards, trigger Share & PDF actions
        composeRule.onNodeWithTag("sim_preset_peak_solar_surplus").performScrollTo().performClick()
        composeRule.onNodeWithTag("buoy_fetch_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("share_brief_button").performClick()
        composeRule.onNodeWithTag("export_pdf_button").performClick()
        assertTrue(sharedBriefTriggered)
        assertTrue(exportPdfTriggered)

        // 4. Navigate to Site Check tab and test Southern California preset
        composeRule.onNodeWithTag("nav_feasibility").performClick()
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
    }

    @Test
    fun `pdf dossier page renderers draw all three technical pages without errors`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val inputs = MegasystemData.presetInputs(SimulationPreset.BALANCED_COASTAL)
        val outputs = MegasystemPhysicsEngine.simulate(inputs)
        val siteInputs = MegasystemData.presetSite(CoastalSitePreset.HAWAII_KONA)
        val report = MegasystemPhysicsEngine.evaluateSite(siteInputs)

        val bmp1 = android.graphics.Bitmap.createBitmap(612, 792, android.graphics.Bitmap.Config.ARGB_8888)
        val bmp2 = android.graphics.Bitmap.createBitmap(612, 792, android.graphics.Bitmap.Config.ARGB_8888)
        val bmp3 = android.graphics.Bitmap.createBitmap(612, 792, android.graphics.Bitmap.Config.ARGB_8888)

        PdfDossierGenerator.renderPage1ToCanvas(
            android.graphics.Canvas(bmp1),
            context = context,
            siteName = "Kailua-Kona, Hawaii",
            inputs = inputs,
            outputs = outputs,
        )
        PdfDossierGenerator.renderPage2ToCanvas(android.graphics.Canvas(bmp2), outputs)
        PdfDossierGenerator.renderPage3ToCanvas(android.graphics.Canvas(bmp3), siteInputs, report)

        assertTrue(bmp1.width == 612 && bmp2.width == 612 && bmp3.height == 792)
        bmp1.recycle()
        bmp2.recycle()
        bmp3.recycle()
    }
}
