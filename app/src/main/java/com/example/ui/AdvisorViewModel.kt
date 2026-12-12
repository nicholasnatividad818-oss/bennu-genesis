package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.FeasibilityInputs
import com.example.model.FeasibilityReport
import com.example.model.SimulationInputs
import com.example.model.SimulationOutputs
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlin.math.roundToInt

private const val TAG = "AdvisorViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

sealed interface AdvisorUiState {
    data object Idle : AdvisorUiState
    data object Loading : AdvisorUiState
    data class Streaming(val text: String) : AdvisorUiState
    data class Success(val text: String) : AdvisorUiState
    data class Error(val message: String) : AdvisorUiState
}

data class AdvisorMessage(
    val isUser: Boolean,
    val text: String,
)

class AdvisorViewModel : ViewModel() {

    private val sharedSystemInstruction: Content = content {
        text(
            """
            You are the lead coastal marine, thermodynamic, desalination, hydrogen, and environmental permitting engineer for the Bennu Ocean Genesis megasystem.
            Provide concise, grounded, realistic engineering and regulatory guidance based strictly on the telemetry provided in each prompt.
            Always respect physical constraints:
            - SWRO uses ~3.5 kWh/m^3; PEM electrolysis uses ~54 kWh/kg H2 and yields 7.94 kg O2/kg H2.
            - Closed-loop OTEC requires thermal deltaT >= 18-20C to overcome ~28% cold-water pumping parasitic loads.
            - Seawater pumped-hydro requires impermeable basin lining and duplex metallurgy.
            - Marine cloud brightening / Cloud Tower is strictly an experimental research pilot (~2 MW) and must never be promised as guaranteed drought relief.
            Cite concrete numbers from the user's simulation telemetry and organize replies with crisp headings and bullet points.
            """.trimIndent(),
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction,
        )

    private val primaryModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow<AdvisorUiState>(AdvisorUiState.Idle)
    val uiState: StateFlow<AdvisorUiState> = _uiState.asStateFlow()

    private val _messages = MutableStateFlow<List<AdvisorMessage>>(emptyList())
    val messages: StateFlow<List<AdvisorMessage>> = _messages.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun askEngineeringAdvisor(
        question: String,
        siteName: String,
        inputs: SimulationInputs,
        outputs: SimulationOutputs,
        feasibilityInputs: FeasibilityInputs,
        report: FeasibilityReport,
    ) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty()) return

        _messages.update { it + AdvisorMessage(isUser = true, text = cleanQuestion) }

        val contextPrompt = buildString {
            appendLine("ACTIVE BENNU TELEMETRY ($siteName):")
            appendLine("- Weather/Ocean: Wind=${String.format("%.1f", inputs.windSpeedMs)} m/s, Solar=${inputs.solarIrradianceWm2.roundToInt()} W/m², Wave Hs=${String.format("%.1f", inputs.waveHeightM)} m, SST=${String.format("%.1f", inputs.surfaceTempC)}°C, Deep=${String.format("%.1f", inputs.deepTempC)}°C (ΔT=${String.format("%.1f", outputs.otecDeltaTC)}°C), Cliff Head=${inputs.reservoirHeadM.roundToInt()} m")
            appendLine("- Installed Capacity: Wind ${inputs.windInstalledMw.roundToInt()} MW, Solar ${inputs.solarInstalledMw.roundToInt()} MW, Wave ${inputs.waveInstalledMw.roundToInt()} MW, OTEC ${inputs.otecInstalledMw.roundToInt()} MW net, Hydro Storage ${String.format("%.1f", inputs.storageCapacityMwh / 1000f)} GWh")
            appendLine("- Current Outputs: Total Gen=${outputs.totalRenewableMw.roundToInt()} MW (OTEC net ${outputs.otecNetMw.roundToInt()} MW), Grid Served=${outputs.gridServedMw.roundToInt()} MW, Deficit=${outputs.gridDeficitMw.roundToInt()} MW, SWRO=${String.format("%.1f", outputs.actualDesalMgd)} MGD, Green H2=${outputs.actualHydrogenKgDay.roundToInt()} kg/d, Brine ΔS=+${String.format("%.2f", outputs.brineSalinityDeltaPpt)} ppt")
            appendLine("- 12-Month Stress Test: Grid Reliability=${String.format("%.1f", outputs.seasonalStress.annualReliabilityPct)}%, Water Uptime=${String.format("%.1f", outputs.seasonalStress.waterReliabilityPct)}%, Min Hydro SoC=${outputs.seasonalStress.minStorageSocPct.roundToInt()}%, Curtailed=${outputs.seasonalStress.annualCurtailedGwh.roundToInt()} GWh, Deficit Hrs=${outputs.seasonalStress.annualGridDeficitHours}")
            appendLine("- Economics: CapEx=$${String.format("%.2f", outputs.estimatedCapexBillions)}B, LCOE=$${outputs.lcoeUsdPerMwh.roundToInt()}/MWh, LCOW=$${String.format("%.2f", outputs.lcowUsdPerM3)}/m³, LCOH=$${String.format("%.2f", outputs.lcohUsdPerKg)}/kg, CO2 Avoided=${(outputs.co2AvoidedTonnesYr / 1000f).roundToInt()} kt/yr")
            appendLine("- Site Feasibility (${feasibilityInputs.sitePreset.label}): ${report.overallScore}/100 — ${report.overallVerdict} (800m trench ${String.format("%.1f", feasibilityInputs.distanceTo800mDepthKm)} km offshore)")
            appendLine()
            appendLine("USER REQUEST:")
            appendLine(cleanQuestion)
        }

        viewModelScope.launch {
            _uiState.value = AdvisorUiState.Loading
            try {
                val fullText = runWithFallback { model ->
                    _uiState.value = AdvisorUiState.Loading
                    val accumulatedText = StringBuilder()
                    model.generateContentStream(contextPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulatedText.append(delta)
                            _uiState.value = AdvisorUiState.Streaming(accumulatedText.toString())
                        }
                    }
                    accumulatedText.toString()
                }
                if (fullText.isNotBlank()) {
                    _messages.update { it + AdvisorMessage(isUser = false, text = fullText) }
                    _uiState.value = AdvisorUiState.Success(fullText)
                } else {
                    _uiState.value = AdvisorUiState.Error("Gemini returned an empty engineering brief.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Advisor generation timed out after fallback attempt", e)
                _uiState.value = AdvisorUiState.Error("Engineering advisor timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI advisor failed", e)
                _uiState.value = AdvisorUiState.Error(e.localizedMessage ?: "AI advisor request failed.")
            }
        }
    }

    fun clearHistory() {
        _messages.value = emptyList()
        _uiState.value = AdvisorUiState.Idle
    }
}
