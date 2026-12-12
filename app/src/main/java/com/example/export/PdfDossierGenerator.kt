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
import com.example.model.FeasibilityInputs
import com.example.model.FeasibilityReport
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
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
    ): File {
        val dir = File(context.cacheDir, "dossiers").apply { mkdirs() }
        val outFile = File(dir, "bennu_genesis_dossier.pdf")

        val pdf = PdfDocument()
        try {
            drawPage1CoverAndBlueprint(pdf, context, siteName, inputs, outputs)
            drawPage2SeasonalAndEconomics(pdf, outputs)
            drawPage3FeasibilityAndGuardrails(pdf, feasibilityInputs, report)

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
    ) {
        val file = generateDossierFile(context, siteName, inputs, outputs, feasibilityInputs, report)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_SUBJECT, "Bennu Ocean Genesis — Investor & Grant Dossier ($siteName)")
            putExtra(
                Intent.EXTRA_TEXT,
                "Attached is the Phase-1 engineering, 12-month stress-test, and coastal feasibility dossier for Bennu Ocean Genesis ($siteName).",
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
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = pdf.startPage(pageInfo)
        renderPage1ToCanvas(page.canvas, context, siteName, inputs, outputs)
        pdf.finishPage(page)
    }

    internal fun renderPage1ToCanvas(
        c: Canvas,
        context: Context,
        siteName: String,
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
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
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(186, 230, 253)
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 31, 51)
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10f
        }

        // Header banner
        c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, navyPaint)
        c.drawText("BENNU OCEAN GENESIS", MARGIN, 40f, titlePaint)
        c.drawText("PHASE-1 TECHNICAL, WATER & INVESTOR DOSSIER", MARGIN, 58f, subPaint)
        c.drawText("Target Coastline: $siteName  •  Preset: ${inputs.preset.label}", MARGIN, 76f, subPaint)

        // Blueprint illustration
        var y = 116f
        c.drawText("1. Integrated Coastal Megasystem Architecture", MARGIN, y, sectionPaint)
        y += 10f

        val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.bennu_megasystem_blueprint)
        if (bitmap != null) {
            val targetW = PAGE_WIDTH - MARGIN * 2f
            val targetH = targetW * (bitmap.height.toFloat() / bitmap.width.toFloat())
            val dest = RectF(MARGIN, y, MARGIN + targetW, y + targetH)
            c.drawBitmap(bitmap, null, dest, null)
            c.drawRect(dest, borderPaint)
            y += targetH + 20f
            bitmap.recycle()
        } else {
            y += 20f
        }

        // KPI Grid
        c.drawText("2. Phase-1 Instantaneous & Daily Capacity Snapshot", MARGIN, y, sectionPaint)
        y += 14f

        val cardW = (PAGE_WIDTH - MARGIN * 2f - 12f) / 2f
        val cardH = 68f
        drawKpiBox(
            c, MARGIN, y, cardW, cardH,
            "CLEAN GENERATION",
            "${outputs.totalRenewableMw.roundToInt()} MW",
            "Wind ${outputs.windMw.roundToInt()} • Solar ${outputs.solarMw.roundToInt()} • OTEC ${outputs.otecNetMw.roundToInt()} MW",
            cyanPaint, borderPaint,
        )
        drawKpiBox(
            c, MARGIN + cardW + 12f, y, cardW, cardH,
            "SWRO FRESH WATER",
            "${String.format("%.1f", outputs.actualDesalMgd)} MGD",
            "~${String.format("%,d", outputs.householdsWaterServed)} homes • +${String.format("%.2f", outputs.brineSalinityDeltaPpt)} ppt ΔS",
            cyanPaint, borderPaint,
        )
        y += cardH + 12f
        drawKpiBox(
            c, MARGIN, y, cardW, cardH,
            "GREEN HYDROGEN + O2",
            "${String.format("%,d", outputs.actualHydrogenKgDay.roundToInt())} kg/day",
            "+${(outputs.oxygenByproductKgDay / 1000f).roundToInt()} t/day O2 • ${outputs.hydrogenPowerMw.roundToInt()} MW PEM",
            cyanPaint, borderPaint,
        )
        drawKpiBox(
            c, MARGIN + cardW + 12f, y, cardW, cardH,
            "GRAVITY HYDRO STORAGE",
            "${String.format("%.2f", outputs.storageCapacityMwh / 1000f)} GWh",
            "${String.format("%.2f", outputs.reservoirVolumeMillionM3)}M m³ @ ${inputs.reservoirHeadM.roundToInt()} m cliff head",
            cyanPaint, borderPaint,
        )

        y += cardH + 22f
        c.drawText("Prepared by Bennu Genesis Engineering Suite • Realistic Phase-1 Benchmark Model", MARGIN, y, bodyPaint)
        drawPageFooter(c, 1)
    }

    private fun drawPage2SeasonalAndEconomics(
        pdf: PdfDocument,
        outputs: SimulationOutputs,
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
        val page = pdf.startPage(pageInfo)
        renderPage2ToCanvas(page.canvas, outputs)
        pdf.finishPage(page)
    }

    internal fun renderPage2ToCanvas(
        c: Canvas,
        outputs: SimulationOutputs,
    ) {
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 31, 51)
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10.5f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 31, 51)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val borderPaint = Paint().apply {
            color = Color.rgb(203, 218, 232)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        var y = 46f
        c.drawText("3. 12-Month (8,760-Hr) Seasonal Stress-Test", MARGIN, y, sectionPaint)
        y += 16f
        val stress = outputs.seasonalStress
        c.drawText(
            "Grid Uptime: ${String.format("%.1f", stress.annualReliabilityPct)}%   •   Water Uptime: ${String.format("%.1f", stress.waterReliabilityPct)}%   •   Min Hydro SoC: ${stress.minStorageSocPct.roundToInt()}%   •   Curtailed: ${stress.annualCurtailedGwh.roundToInt()} GWh",
            MARGIN,
            y,
            bodyPaint,
        )
        y += 14f

        // Vector Bar Chart for 12 Months
        val chartLeft = MARGIN
        val chartTop = y
        val chartW = PAGE_WIDTH - MARGIN * 2f
        val chartH = 175f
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

        y += chartH + 28f
        c.drawText("4. Phase-1 Capital & Levelized Economics (25-Year Asset Life)", MARGIN, y, sectionPaint)
        y += 16f

        val econRows = listOf(
            "Estimated Phase-1 Integrated CapEx" to "$${String.format("%.2f", outputs.estimatedCapexBillions)} Billion USD",
            "Annual Clean Electricity Generation" to "${String.format("%,d", outputs.annualEnergyGwh.roundToInt())} GWh / yr",
            "Levelized Cost of Electricity (LCOE)" to "$${outputs.lcoeUsdPerMwh.roundToInt()} / MWh",
            "Levelized Cost of SWRO Water (LCOW)" to "$${String.format("%.2f", outputs.lcowUsdPerM3)} / m³ (3.5 kWh/m³)",
            "Levelized Cost of Green Hydrogen (LCOH)" to "$${String.format("%.2f", outputs.lcohUsdPerKg)} / kg H₂ (54 kWh/kg)",
            "Annual CO₂ Displaced (CCGT + SMR)" to "${String.format("%,d", outputs.co2AvoidedTonnesYr.roundToInt())} tonnes CO₂ / yr",
            "OTEC Thermal ΔT & Deep Cold Flow" to "${String.format("%.1f", outputs.otecDeltaTC)}°C • ${outputs.otecColdFlowM3s.roundToInt()} m³/s @ 800 m",
            "Outflow Brine Salinity & Temp" to "+${String.format("%.2f", outputs.brineSalinityDeltaPpt)} ppt ΔS • ${String.format("%.1f", outputs.blendedOutflowTempC)}°C plume",
        )

        econRows.forEachIndexed { idx, (label, value) ->
            val rowTop = y
            val rowBg = Paint().apply {
                color = if (idx % 2 == 0) Color.rgb(241, 245, 249) else Color.WHITE
            }
            c.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 26f, rowBg)
            c.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 26f, borderPaint)
            c.drawText(label, MARGIN + 10f, rowTop + 17f, bodyPaint)
            c.drawText(value, MARGIN + 275f, rowTop + 17f, boldBodyPaint)
            y += 26f
        }

        drawPageFooter(c, 2)
    }

    private fun drawPage3FeasibilityAndGuardrails(
        pdf: PdfDocument,
        feasibilityInputs: FeasibilityInputs,
        report: FeasibilityReport,
    ) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 3).create()
        val page = pdf.startPage(pageInfo)
        renderPage3ToCanvas(page.canvas, feasibilityInputs, report)
        pdf.finishPage(page)
    }

    internal fun renderPage3ToCanvas(
        c: Canvas,
        feasibilityInputs: FeasibilityInputs,
        report: FeasibilityReport,
    ) {

        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 31, 51)
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 31, 51)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10f
        }
        val accentPaint = Paint().apply { color = Color.rgb(4, 120, 87) }
        val trackPaint = Paint().apply { color = Color.rgb(226, 232, 240) }

        var y = 46f
        c.drawText("5. Coastal Site Feasibility Scorecard", MARGIN, y, sectionPaint)
        y += 18f
        c.drawText(
            "Site: ${feasibilityInputs.sitePreset.label}   •   Overall Score: ${report.overallScore}/100",
            MARGIN,
            y,
            boldPaint,
        )
        y += 15f
        c.drawText("Verdict: ${report.overallVerdict}", MARGIN, y, bodyPaint)
        y += 22f

        report.dimensions.forEach { dim ->
            c.drawText("${dim.title} — ${dim.score}/100 (${dim.status})", MARGIN, y, boldPaint)
            y += 6f
            val barW = PAGE_WIDTH - MARGIN * 2f
            c.drawRect(MARGIN, y, MARGIN + barW, y + 8f, trackPaint)
            c.drawRect(MARGIN, y, MARGIN + barW * (dim.score / 100f), y + 8f, accentPaint)
            y += 20f
            c.drawText(dim.detail, MARGIN, y, bodyPaint)
            y += 18f
        }

        y += 10f
        c.drawText("6. Recommended Phased Deployment Roadmap", MARGIN, y, sectionPaint)
        y += 16f
        report.recommendedBuildOrder.forEach { step ->
            y = drawWrappedLine(c, "• $step", MARGIN, y, PAGE_WIDTH - MARGIN * 2f, bodyPaint)
            y += 6f
        }

        y += 14f
        c.drawText("7. Real-World Engineering & Permitting Guardrails", MARGIN, y, sectionPaint)
        y += 16f
        report.keyEngineeringRisks.forEach { risk ->
            y = drawWrappedLine(c, "• $risk", MARGIN, y, PAGE_WIDTH - MARGIN * 2f, bodyPaint)
            y += 6f
        }

        drawPageFooter(c, 3)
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
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9f
        }
        c.drawText(label, left + 12f, top + 18f, labelPaint)
        c.drawText(value, left + 12f, top + 40f, valuePaint)
        c.drawText(subtext, left + 12f, top + 56f, subPaint)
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
                y += 14f
                line = StringBuilder("  $word")
            } else {
                line = StringBuilder(test)
            }
        }
        if (line.isNotEmpty()) {
            c.drawText(line.toString(), x, y, paint)
            y += 14f
        }
        return y
    }

    private fun drawPageFooter(c: Canvas, pageNum: Int) {
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9f
        }
        c.drawText("Bennu Ocean Genesis — Coastal Clean Energy, Water & Hydrogen Dossier", MARGIN, PAGE_HEIGHT - 22f, footerPaint)
        c.drawText("Page $pageNum / 3", PAGE_WIDTH - MARGIN - 48f, PAGE_HEIGHT - 22f, footerPaint)
    }
}
