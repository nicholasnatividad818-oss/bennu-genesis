package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.R
import com.example.domain.MegasystemData
import com.example.model.FeasibilityInputs
import com.example.model.FeasibilityReport
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import com.example.ui.BuoyUiState
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object PdfDossierGenerator {

    private const val PAGE_WIDTH = 612
    private const val PAGE_HEIGHT = 792
    private const val MARGIN = 36f

    fun generateDossierFile(
        context: Context,
        siteName: String,
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
        feasibilityInputs: FeasibilityInputs,
        report: FeasibilityReport,
        buoyState: BuoyUiState = BuoyUiState.Idle,
        isProUnlocked: Boolean = false,
        sponsorOrgName: String = "",
    ): File {
        val dir = File(context.cacheDir, "dossiers").apply { mkdirs() }
        val outFile = File(dir, "bennu_genesis_dossier.pdf")

        val pdf = PdfDocument()
        try {
            drawPage1CoverAndBlueprint(pdf, context, siteName, inputs, outputs, buoyState, isProUnlocked, sponsorOrgName)
            drawPage2LedgerAndAssumptions(pdf, inputs, outputs)
            drawPage3SeasonalAndEconomics(pdf, outputs)
            drawPage4FeasibilityAndSubsystems(pdf, feasibilityInputs, report)

            FileOutputStream(outFile).use { stream ->
                pdf.writeTo(stream)
            }
        } finally {
            pdf.close()
        }
        return outFile
    }

    fun sharePdfDossier(
        context: Context,
        siteName: String,
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
        feasibilityInputs: FeasibilityInputs,
        report: FeasibilityReport,
        buoyState: BuoyUiState = BuoyUiState.Idle,
        isProUnlocked: Boolean = false,
        sponsorOrgName: String = "",
    ) {
        val file = generateDossierFile(
            context = context,
            siteName = siteName,
            inputs = inputs,
            outputs = outputs,
            feasibilityInputs = feasibilityInputs,
            report = report,
            buoyState = buoyState,
            isProUnlocked = isProUnlocked,
            sponsorOrgName = sponsorOrgName,
        )
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_SUBJECT, "Bennu Ocean Genesis — Investor & Engineering Dossier ($siteName)")
            putExtra(
                Intent.EXTRA_TEXT,
                "Attached is the standalone 4-page engineering, zero-sum ledger, water/H2 mass-balance, and site feasibility dossier (${MegasystemData.MODEL_VERSION}) for $siteName.",
            )
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Export PDF Technical Dossier"))
    }

    private fun drawPage1CoverAndBlueprint(
        pdf: PdfDocument,
        context: Context,
        siteName: String,
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
        buoyState: BuoyUiState,
        isProUnlocked: Boolean,
        sponsorOrgName: String,
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdf.startPage(pageInfo)
        renderPage1ToCanvas(page.canvas, context, siteName, inputs, outputs, buoyState, isProUnlocked, sponsorOrgName)
        pdf.finishPage(page)
    }

    internal fun renderPage1ToCanvas(
        c: Canvas,
        context: Context,
        siteName: String,
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
        buoyState: BuoyUiState = BuoyUiState.Idle,
        isProUnlocked: Boolean = false,
        sponsorOrgName: String = "",
    ) {
        val navyPaint = Paint().apply { color = Color.rgb(10, 26, 44) }
        val cyanPaint = Paint().apply { color = Color.rgb(3, 105, 161) }
        val borderPaint = Paint().apply {
            color = Color.rgb(203, 218, 232)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 19f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(186, 230, 253)
            textSize = 10.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 31, 51)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 9.5f
        }

        // Header banner with Site, Scenario, Model Version, and Date
        c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 94f, navyPaint)
        c.drawText("BENNU OCEAN GENESIS — PHASE-1 TECHNICAL DOSSIER", MARGIN, 34f, titlePaint)
        c.drawText(
            "Model: ${MegasystemData.MODEL_VERSION} • Date: ${MegasystemData.MODEL_DATE} • Site: $siteName",
            MARGIN,
            54f,
            subPaint,
        )
        val licenseTag = when {
            isProUnlocked && sponsorOrgName.isNotBlank() -> "Sponsor: $sponsorOrgName (Bennu Pro)"
            isProUnlocked -> "License: Bennu Pro Commercial Edition"
            else -> "Dispatch: ${inputs.dispatchPriority.label}"
        }
        c.drawText("Scenario: ${inputs.preset.label} • $licenseTag", MARGIN, 72f, subPaint)

        // Blueprint illustration
        var y = 112f
        c.drawText("1. Coastal Megasystem Architecture (11 Subsystems • Physics-Based Capacity Model)", MARGIN, y, sectionPaint)
        y += 8f

        val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.bennu_megasystem_blueprint)
        if (bitmap != null) {
            val targetW = PAGE_WIDTH - MARGIN * 2f
            val targetH = (targetW * (bitmap.height.toFloat() / bitmap.width.toFloat())).coerceAtMost(290f)
            val dest = RectF(MARGIN, y, MARGIN + targetW, y + targetH)
            c.drawBitmap(bitmap, null, dest, null)
            c.drawRect(dest, borderPaint)
            y += targetH + 16f
            bitmap.recycle()
        } else {
            y += 16f
        }

        // Modeled vs Measured + Buoy Source Box (P1-12)
        val provBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 48f)
        c.drawRect(provBox, Paint().apply { color = Color.rgb(241, 245, 249) })
        c.drawRect(provBox, borderPaint)
        val telemetrySourceLine = when (buoyState) {
            is BuoyUiState.Success -> {
                val r = buoyState.reading
                "Data Source: LIVE ${r.dataProvider} • Station ${r.stationId.uppercase()} • Observed ${r.observedAtIso} (${r.refreshCadenceLabel})"
            }
            is BuoyUiState.Error -> "Data Source: OFFLINE/STALE FALLBACK — Using Scenario Defaults (${buoyState.message})"
            else -> "Data Source: SCENARIO DEFAULTS (Not Live) — External buoy telemetry not loaded"
        }
        c.drawText(
            "MODELED vs. MEASURED: Capacities, energy flows, & LCOE/LCOW/LCOH are physics-based Phase-1 modeled estimates.",
            MARGIN + 8f,
            y + 18f,
            bodyPaint,
        )
        c.drawText(telemetrySourceLine, MARGIN + 8f, y + 35f, bodyPaint)
        y += 62f

        // Qualified KPI Grid (P0-4)
        c.drawText("2. Phase-1 Headline Capacity Snapshot (Qualified MW Units)", MARGIN, y, sectionPaint)
        y += 12f

        val cardW = (PAGE_WIDTH - MARGIN * 2f - 12f) / 2f
        val cardH = 68f
        drawKpiBox(
            c, MARGIN, y, cardW, cardH,
            "POWER (INST. vs NAMEPLATE / AVG)",
            "${outputs.totalRenewableMw.roundToInt()} MW Inst.",
            "Cap ${outputs.totalInstalledMw.roundToInt()} MW • Avg ${outputs.annualAverageGenMw.roundToInt()} MW (${outputs.annualCapacityFactorPct.roundToInt()}% CF)",
            cyanPaint, borderPaint,
        )
        drawKpiBox(
            c, MARGIN + cardW + 12f, y, cardW, cardH,
            "SWRO FRESH WATER (3.50 kWh/m³ ALL-IN)",
            "${String.format("%.1f", outputs.actualDesalMgd)} MGD",
            "~${String.format("%,d", outputs.householdsWaterServed)} homes @ 300 gal/h/d (ARPA-E target: 2.40)",
            cyanPaint, borderPaint,
        )
        y += cardH + 12f
        drawKpiBox(
            c, MARGIN, y, cardW, cardH,
            "GREEN H₂ (54 kWh/kg INCL. 350 BAR)",
            "${String.format("%.1f", outputs.actualHydrogenKgDay / 1000f)} t/day",
            "+${String.format("%.1f", outputs.oxygenByproductKgDay / 1000f)} t/d O₂ • ${String.format("%.1f", outputs.hydrogenPowerMw)} MW draw",
            cyanPaint, borderPaint,
        )
        drawKpiBox(
            c, MARGIN + cardW + 12f, y, cardW, cardH,
            "GRAVITY HYDRO (FUEL-FREE • 78% RTE)",
            "${outputs.currentStoredMwh.roundToInt()} / ${outputs.storageCapacityMwh.roundToInt()} MWh",
            "${String.format("%.1f", outputs.hoursAtRatedDischarge)}h @ ${outputs.maxHydroRatedMw.roundToInt()} MW • ${String.format("%.1f", outputs.calmNightDesalCarryHours)}h night carry",
            cyanPaint, borderPaint,
        )

        drawPageFooter(c, 1)
    }

    private fun drawPage2LedgerAndAssumptions(
        pdf: PdfDocument,
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
        val page = pdf.startPage(pageInfo)
        renderPage2ToCanvas(page.canvas, inputs, outputs)
        pdf.finishPage(page)
    }

    internal fun renderPage2ToCanvas(
        c: Canvas,
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
    ) {
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 31, 51)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 31, 51)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 9.2f
        }
        val borderPaint = Paint().apply {
            color = Color.rgb(203, 218, 232)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        var y = 44f
        c.drawText("3. Zero-Sum Energy Allocation Ledger (Sources − Uses − Export = ${String.format("%.2f", outputs.ledgerResidualMw)} MW)", MARGIN, y, sectionPaint)
        y += 14f

        outputs.energyLedger.forEachIndexed { idx, line ->
            val rowTop = y
            val rowBg = Paint().apply {
                color = if (idx % 2 == 0) Color.rgb(241, 245, 249) else Color.WHITE
            }
            c.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 21f, rowBg)
            c.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 21f, borderPaint)
            val tag = if (line.isSource) "[SOURCE]" else "[USE]   "
            c.drawText("$tag ${line.label}", MARGIN + 8f, rowTop + 14f, bodyPaint)
            c.drawText(
                "${String.format("%.1f", line.mw)} MW (${line.shareOfSupplyPct.roundToInt()}%)",
                MARGIN + 425f,
                rowTop + 14f,
                boldPaint,
            )
            y += 21f
        }

        y += 18f
        c.drawText("4. Water, Desalination & Green Hydrogen Mass Balances", MARGIN, y, sectionPaint)
        y += 14f
        val balanceLines = listOf(
            "• SWRO All-In SEC: 3.50 kWh/m³ (${String.format("%.1f", outputs.desalPowerMw)} MW) incl. intake, pre, RO, ERD, brine & dist.",
            "• ARPA-E Target Comparison: 2.40 kWh/m³ target (~${String.format("%.1f", outputs.desalArpaETargetMw)} MW) — target only, not measured baseline.",
            "• Water Mass Balance (50% recovery): Intake ${String.format("%.1f", outputs.seawaterIntakeMgd)} MGD = Product ${String.format("%.1f", outputs.actualDesalMgd)} MGD + Brine ${String.format("%.1f", outputs.brineOutflowMgd)} MGD.",
            "• Homes Formula (~${String.format("%,d", outputs.householdsWaterServed)}): Product MGD ÷ 300 gal/home/d (100 gal/person × 2.8 persons + ~7% dist./comm.).",
            "• H₂ Balance (${String.format("%.1f", outputs.electrolyzerInstalledMw)} MW PEM): 54 kWh/kg incl. 350-bar comp. (liq. excluded) -> ${String.format("%.1f", outputs.actualHydrogenKgDay / 1000f)} t/d H₂.",
            "• Electrolyzer Process Water: ${String.format("%.3f", outputs.electrolyzerWaterMgd)} MGD stoich. (9 L/kg) / ${String.format("%.3f", outputs.electrolyzerProcessWaterMgd)} MGD raw w/ DI polishing.",
            "• OTEC Loop (ΔT ${String.format("%.1f", outputs.otecDeltaTC)}°C): ${String.format("%.1f", outputs.otecGrossMw)} MW gross − ${String.format("%.1f", outputs.otecParasiticMw)} MW pump = ${String.format("%.1f", outputs.otecNetMw)} MW net credited.",
        )
        balanceLines.forEach { line ->
            y = drawWrappedLine(c, line, MARGIN, y, PAGE_WIDTH - MARGIN * 2f, bodyPaint)
            y += 2f
        }

        y += 14f
        c.drawText("5. Standalone Assumptions Table (Reproduce All Headline Numbers)", MARGIN, y, sectionPaint)
        y += 14f
        val assumptions = listOf(
            "Wind (${inputs.windInstalledMw.roundToInt()} MW cap)" to "Speed ${String.format("%.1f", inputs.windSpeedMs)} m/s • Cut-in 3.0 / Rated 11.5 / Cut-out 25.0 m/s • Max CF 91%",
            "Solar (${inputs.solarInstalledMw.roundToInt()} MW cap)" to "Irradiance ${inputs.solarIrradianceWm2.roundToInt()} W/m² • 0.86 marine-cooled DC/AC derate factor",
            "Hydro (${inputs.storageCapacityMwh.roundToInt()} MWh / ${inputs.reservoirHeadM.roundToInt()} m)" to "78.3% RTE (88% pump × 89% turb) • Initial SoC ${inputs.initialStoragePct.roundToInt()}% • Rated ${outputs.maxHydroRatedMw.roundToInt()} MW",
            "Cloud Pilot (${inputs.cloudResearchEnabled})" to "Draws ${String.format("%.1f", outputs.cloudResearchMw)} MW TRL 3–4 load • Credits 0.0 MW & 0.0 MGD to headlines",
            "Plant Aux & Fin." to "3.5% electrical/SCADA loss • 25-yr life @ ~6.2% WACC (CRF 0.0806) • 2.5% O&M",
        )
        assumptions.forEachIndexed { idx, (k, v) ->
            val rowTop = y
            val rowBg = Paint().apply {
                color = if (idx % 2 == 0) Color.rgb(241, 245, 249) else Color.WHITE
            }
            c.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 22f, rowBg)
            c.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 22f, borderPaint)
            c.drawText(k, MARGIN + 8f, rowTop + 15f, boldPaint)
            c.drawText(v, MARGIN + 155f, rowTop + 15f, bodyPaint)
            y += 22f
        }

        drawPageFooter(c, 2)
    }

    private fun drawPage3SeasonalAndEconomics(
        pdf: PdfDocument,
        outputs: SimulationOutputs,
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 3).create()
        val page = pdf.startPage(pageInfo)
        renderPage3ToCanvas(page.canvas, outputs)
        pdf.finishPage(page)
    }

    internal fun renderPage3ToCanvas(
        c: Canvas,
        outputs: SimulationOutputs,
    ) {
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 31, 51)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 31, 51)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val borderPaint = Paint().apply {
            color = Color.rgb(203, 218, 232)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        var y = 46f
        c.drawText("6. 12-Month (8,760-Hr) Seasonal Stress-Test", MARGIN, y, sectionPaint)
        y += 16f
        val stress = outputs.seasonalStress
        c.drawText(
            "Grid Uptime: ${String.format("%.1f", stress.annualReliabilityPct)}% • Water Uptime: ${String.format("%.1f", stress.waterReliabilityPct)}% • Min Hydro SoC: ${stress.minStorageSocPct.roundToInt()}% • Deficit: ${stress.annualGridDeficitHours} h/yr",
            MARGIN,
            y,
            bodyPaint,
        )
        y += 14f

        val chartLeft = MARGIN
        val chartTop = y
        val chartW = PAGE_WIDTH - MARGIN * 2f
        val chartH = 165f
        c.drawRect(chartLeft, chartTop, chartLeft + chartW, chartTop + chartH, borderPaint)

        val maxGwh = max(
            stress.monthlyPoints.maxOfOrNull { max(it.totalGenGwh, it.totalLoadGwh) } ?: 300f,
            50f,
        ) * 1.12f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(14, 116, 144) }
        val warnBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(217, 119, 6) }
        val loadLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 38, 38)
            strokeWidth = 2f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9f
        }

        val slotW = (chartW - 24f) / 12f
        val barW = slotW * 0.56f
        stress.monthlyPoints.forEachIndexed { idx, pt ->
            val left = chartLeft + 12f + idx * slotW + (slotW - barW) / 2f
            val h = (pt.totalGenGwh / maxGwh) * (chartH - 26f)
            val bottom = chartTop + chartH - 18f
            c.drawRect(
                left,
                bottom - h,
                left + barW,
                bottom,
                if (pt.reliabilityPct >= 97f) barPaint else warnBarPaint,
            )
            val loadY = bottom - (pt.totalLoadGwh / maxGwh) * (chartH - 26f)
            c.drawLine(left - 2f, loadY, left + barW + 2f, loadY, loadLinePaint)
            c.drawText(pt.monthLabel, left, chartTop + chartH - 5f, labelPaint)
        }

        y += chartH + 24f
        c.drawText("7. Phase-1 Capital & Modeled Unit Benchmarks (Pending Pilot Data)", MARGIN, y, sectionPaint)
        y += 14f

        val econRows = listOf(
            "Estimated Phase-1 CapEx (Pre-ITC)" to "$${String.format("%.2f", outputs.estimatedCapexBillions)}B (range basis per module)",
            "Annual Clean Generation & Avg" to "${String.format("%,d", outputs.annualEnergyGwh.roundToInt())} GWh/yr (${outputs.annualAverageGenMw.roundToInt()} MW Avg)",
            "Modeled LCOE (25-Yr Asset Life)" to "$${outputs.lcoeUsdPerMwh.roundToInt()} / MWh (pilot O&M pending)",
            "Modeled LCOW (All-In 3.50 kWh/m³)" to "$${String.format("%.2f", outputs.lcowUsdPerM3)} / m³ (pilot O&M pending)",
            "Modeled LCOH (54 kWh/kg w/ 350 bar)" to "$${String.format("%.2f", outputs.lcohUsdPerKg)} / kg H₂ (pre-45V PTC)",
            "Annual CO₂ Displaced (CCGT + SMR)" to "${String.format("%,d", outputs.co2AvoidedTonnesYr.roundToInt())} tonnes CO₂ / yr",
            "Outflow Salinity & Temp Mix" to "+${String.format("%.2f", outputs.brineSalinityDeltaPpt)} ppt ΔS • ${String.format("%.1f", outputs.blendedOutflowTempC)}°C",
        )

        econRows.forEachIndexed { idx, (label, value) ->
            val rowTop = y
            val rowBg = Paint().apply {
                color = if (idx % 2 == 0) Color.rgb(241, 245, 249) else Color.WHITE
            }
            c.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 24f, rowBg)
            c.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 24f, borderPaint)
            c.drawText(label, MARGIN + 10f, rowTop + 16f, bodyPaint)
            c.drawText(value, MARGIN + 260f, rowTop + 16f, boldBodyPaint)
            y += 24f
        }

        y += 20f
        c.drawText("8. Phase-1 CapEx Ranges by Subsystem", MARGIN, y, sectionPaint)
        y += 14f
        MegasystemData.phase1CapexBreakdown.forEachIndexed { idx, slice ->
            val rowTop = y
            val rowBg = Paint().apply {
                color = if (idx % 2 == 0) Color.rgb(241, 245, 249) else Color.WHITE
            }
            c.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 22f, rowBg)
            c.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 22f, borderPaint)
            c.drawText(slice.category, MARGIN + 8f, rowTop + 15f, bodyPaint)
            c.drawText(slice.rangeBillions, MARGIN + 415f, rowTop + 15f, boldBodyPaint)
            y += 22f
        }

        drawPageFooter(c, 3)
    }

    private fun drawPage4FeasibilityAndSubsystems(
        pdf: PdfDocument,
        feasibilityInputs: FeasibilityInputs,
        report: FeasibilityReport,
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 4).create()
        val page = pdf.startPage(pageInfo)
        renderPage4ToCanvas(page.canvas, feasibilityInputs, report)
        pdf.finishPage(page)
    }

    internal fun renderPage4ToCanvas(
        c: Canvas,
        feasibilityInputs: FeasibilityInputs,
        report: FeasibilityReport,
    ) {
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 31, 51)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 31, 51)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 9.2f
        }
        val borderPaint = Paint().apply {
            color = Color.rgb(203, 218, 232)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        var y = 44f
        c.drawText("9. Site Feasibility: ${feasibilityInputs.sitePreset.label} (${report.overallScore}/100)", MARGIN, y, sectionPaint)
        y += 14f
        c.drawText("Verdict: ${report.overallVerdict} • ΔT ${String.format("%.1f", feasibilityInputs.annualMeanDeltaTC)}°C • ${String.format("%.1f", feasibilityInputs.distanceTo800mDepthKm)} km shelf", MARGIN, y, boldPaint)
        y += 16f

        report.dimensions.forEach { dim ->
            c.drawText("• ${dim.title}: ${dim.score}/100 (${dim.status}) — ${dim.detail}", MARGIN, y, bodyPaint)
            y += 14f
        }

        y += 10f
        c.drawText("10. Kailua-Kona vs. La Jolla Comparison (Includes Unverified Field Surveys)", MARGIN, y, sectionPaint)
        y += 14f
        MegasystemData.siteComparisonRows.forEachIndexed { idx, row ->
            val rowTop = y
            val rowBg = Paint().apply {
                color = if (idx % 2 == 0) Color.rgb(241, 245, 249) else Color.WHITE
            }
            c.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 26f, rowBg)
            c.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 26f, borderPaint)
            c.drawText(row.field, MARGIN + 6f, rowTop + 11f, boldPaint)
            c.drawText("Kona: ${row.konaValue.take(46)} | La Jolla: ${row.laJollaValue.take(46)}", MARGIN + 6f, rowTop + 22f, bodyPaint)
            y += 26f
        }

        y += 18f
        c.drawText("11. All 11 Blueprint Subsystems & Technology Maturity Tags", MARGIN, y, sectionPaint)
        y += 14f
        MegasystemData.subsystems.forEachIndexed { idx, spec ->
            val note = spec.honestyNote?.let { " — ${it.take(56)}" } ?: ""
            c.drawText("${idx + 1}. ${spec.title} [${spec.maturity.badgeLabel}]$note", MARGIN, y, bodyPaint)
            y += 14f
        }

        drawPageFooter(c, 4)
    }

    private fun drawKpiBox(
        c: Canvas,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        label: String,
        value: String,
        subtext: String,
        accentPaint: Paint,
        borderPaint: Paint,
    ) {
        val bg = Paint().apply { color = Color.rgb(248, 250, 252) }
        val rect = RectF(left, top, left + width, top + height)
        c.drawRoundRect(rect, 8f, 8f, bg)
        c.drawRoundRect(rect, 8f, 8f, borderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentPaint.color
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 16.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 8.5f
        }
        c.drawText(label, left + 10f, top + 18f, labelPaint)
        c.drawText(value, left + 10f, top + 39f, valuePaint)
        c.drawText(subtext, left + 10f, top + 55f, subPaint)
    }

    private fun drawWrappedLine(
        c: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        paint: Paint,
    ): Float {
        var y = startY
        val words = text.split(" ")
        var line = StringBuilder()
        for (word in words) {
            val test = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(test) > maxWidth) {
                c.drawText(line.toString(), x, y, paint)
                y += 13f
                line = StringBuilder("  $word")
            } else {
                line = StringBuilder(test)
            }
        }
        if (line.isNotEmpty()) {
            c.drawText(line.toString(), x, y, paint)
            y += 13f
        }
        return y
    }

    private fun drawPageFooter(c: Canvas, pageNum: Int) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8.5f
        }
        c.drawText(
            "Bennu Ocean Genesis • ${MegasystemData.MODEL_VERSION} (${MegasystemData.MODEL_DATE}) • Modeled Capacity Brief",
            MARGIN,
            PAGE_HEIGHT - 20f,
            footerPaint,
        )
        c.drawText("Page $pageNum / 4", PAGE_WIDTH - MARGIN - 48f, PAGE_HEIGHT - 20f, footerPaint)
    }
}
