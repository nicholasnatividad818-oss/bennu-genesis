package com.example.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import java.io.File
import java.util.Locale

object TelemetryExporter {

    private fun escapeJson(value: String): String = buildString(value.length) {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    private fun fmt(value: Float, decimals: Int = 2): String =
        String.format(Locale.US, "%.${decimals}f", value)

    fun buildCsvContent(
        siteName: String,
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
    ): String = buildString {
        appendLine("# Bennu Ocean Genesis — Time-Series & Stress-Test Export")
        appendLine("# Site,$siteName")
        appendLine("# Preset,${inputs.preset.label},Dispatch,${inputs.dispatchPriority.label},Fault,${inputs.faultMode.label}")
        appendLine("# RenewableMW,${fmt(outputs.totalRenewableMw)},DesalMGD,${fmt(outputs.actualDesalMgd)},HydrogenKgDay,${fmt(outputs.actualHydrogenKgDay, 1)},LCOE_USD_MWh,${fmt(outputs.lcoeUsdPerMwh)}")
        appendLine()
        appendLine("SERIES,TIME_STEP,WIND_MW,SOLAR_MW,WAVE_MW,OTEC_MW,TOTAL_GEN_MW_OR_GWH,TOTAL_LOAD_MW_OR_GWH,HYDRO_SOC_PCT_OR_RELIABILITY_PCT")
        outputs.hourlyCycle.forEach { pt ->
            appendLine(
                String.format(
                    Locale.US,
                    "HOURLY,%02d:00,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.1f",
                    pt.hour,
                    pt.windMw,
                    pt.solarMw,
                    pt.waveMw,
                    pt.otecNetMw,
                    pt.totalGenMw,
                    pt.totalLoadMw,
                    pt.storageSocPct,
                ),
            )
        }
        outputs.seasonalStress.monthlyPoints.forEach { m ->
            appendLine(
                String.format(
                    Locale.US,
                    "MONTHLY,%s,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.1f",
                    m.monthLabel,
                    m.avgWindMw,
                    m.avgSolarMw,
                    m.avgWaveMw,
                    m.avgOtecMw,
                    m.totalGenGwh,
                    m.totalLoadGwh,
                    m.reliabilityPct,
                ),
            )
        }
    }

    fun buildJsonContent(
        siteName: String,
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
    ): String = buildString {
        appendLine("{")
        appendLine("  \"siteName\": \"${escapeJson(siteName)}\",")
        appendLine("  \"preset\": \"${escapeJson(inputs.preset.label)}\",")
        appendLine("  \"dispatchPriority\": \"${escapeJson(inputs.dispatchPriority.label)}\",")
        appendLine("  \"faultMode\": \"${escapeJson(inputs.faultMode.label)}\",")
        appendLine("  \"summary\": {")
        appendLine("    \"totalRenewableMw\": ${fmt(outputs.totalRenewableMw)},")
        appendLine("    \"actualDesalMgd\": ${fmt(outputs.actualDesalMgd)},")
        appendLine("    \"actualDesalM3Day\": ${fmt(outputs.actualDesalM3Day, 1)},")
        appendLine("    \"actualHydrogenKgDay\": ${fmt(outputs.actualHydrogenKgDay, 1)},")
        appendLine("    \"otecNetMw\": ${fmt(outputs.otecNetMw)},")
        appendLine("    \"otecDeltaTC\": ${fmt(outputs.otecDeltaTC)},")
        appendLine("    \"otecCarnotLimitPct\": ${fmt(outputs.otecCarnotLimitPct)},")
        appendLine("    \"currentStoredMwh\": ${fmt(outputs.currentStoredMwh)},")
        appendLine("    \"storageCapacityMwh\": ${fmt(outputs.storageCapacityMwh)},")
        appendLine("    \"estimatedCapexBillions\": ${fmt(outputs.estimatedCapexBillions, 3)},")
        appendLine("    \"lcoeUsdPerMwh\": ${fmt(outputs.lcoeUsdPerMwh)},")
        appendLine("    \"lcowUsdPerM3\": ${fmt(outputs.lcowUsdPerM3)},")
        appendLine("    \"lcohUsdPerKg\": ${fmt(outputs.lcohUsdPerKg)},")
        appendLine("    \"annualReliabilityPct\": ${fmt(outputs.seasonalStress.annualReliabilityPct, 1)},")
        appendLine("    \"waterReliabilityPct\": ${fmt(outputs.seasonalStress.waterReliabilityPct, 1)}")
        appendLine("  },")
        appendLine("  \"hourly24hCycle\": [")
        outputs.hourlyCycle.forEachIndexed { idx, pt ->
            val comma = if (idx < outputs.hourlyCycle.lastIndex) "," else ""
            appendLine(
                "    {\"hour\": ${pt.hour}, \"windMw\": ${fmt(pt.windMw)}, \"solarMw\": ${fmt(pt.solarMw)}, \"waveMw\": ${fmt(pt.waveMw)}, \"otecNetMw\": ${fmt(pt.otecNetMw)}, \"totalGenMw\": ${fmt(pt.totalGenMw)}, \"totalLoadMw\": ${fmt(pt.totalLoadMw)}, \"storageSocPct\": ${fmt(pt.storageSocPct, 1)}}$comma",
            )
        }
        appendLine("  ],")
        appendLine("  \"monthly8760hStress\": [")
        outputs.seasonalStress.monthlyPoints.forEachIndexed { idx, m ->
            val comma = if (idx < outputs.seasonalStress.monthlyPoints.lastIndex) "," else ""
            appendLine(
                "    {\"month\": \"${escapeJson(m.monthLabel)}\", \"avgWindMw\": ${fmt(m.avgWindMw)}, \"avgSolarMw\": ${fmt(m.avgSolarMw)}, \"avgWaveMw\": ${fmt(m.avgWaveMw)}, \"avgOtecMw\": ${fmt(m.avgOtecMw)}, \"totalGenGwh\": ${fmt(m.totalGenGwh)}, \"totalLoadGwh\": ${fmt(m.totalLoadGwh)}, \"reliabilityPct\": ${fmt(m.reliabilityPct, 1)}, \"minSocPct\": ${fmt(m.minSocPct, 1)}, \"curtailedGwh\": ${fmt(m.curtailedGwh)}}$comma",
            )
        }
        appendLine("  ]")
        append("}")
    }

    fun shareCsvExport(context: Context, siteName: String, inputs: SimulationInputs, outputs: SimulationOutputs) {
        val dir = File(context.cacheDir, "dossiers").apply { mkdirs() }
        val file = File(dir, "bennu_genesis_timeseries.csv")
        file.writeText(buildCsvContent(siteName, inputs, outputs))
        shareFile(context, file, "text/csv", "Export Telemetry CSV ($siteName)")
    }

    fun shareJsonExport(context: Context, siteName: String, inputs: SimulationInputs, outputs: SimulationOutputs) {
        val dir = File(context.cacheDir, "dossiers").apply { mkdirs() }
        val file = File(dir, "bennu_genesis_timeseries.json")
        file.writeText(buildJsonContent(siteName, inputs, outputs))
        shareFile(context, file, "application/json", "Export Telemetry JSON ($siteName)")
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, "Bennu Ocean Genesis — $chooserTitle")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
    }
}
