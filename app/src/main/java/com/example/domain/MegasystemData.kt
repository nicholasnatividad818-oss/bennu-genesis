package com.example.domain

import com.example.model.BenefitCardData
import com.example.model.CoastalSitePreset
import com.example.model.ConsiderationItem
import com.example.model.FeasibilityInputs
import com.example.model.SimulationInputs
import com.example.model.SimulationPreset
import com.example.model.SpecMetric
import com.example.model.SubsystemCategory
import com.example.model.SubsystemSpec
import com.example.model.SystemFlowStage

object MegasystemData {

    val subsystems: List<SubsystemSpec> = listOf(
        SubsystemSpec(
            id = "offshore_wind",
            title = "Offshore Wind",
            shortTitle = "Wind",
            category = SubsystemCategory.RENEWABLE,
            flowStage = 1,
            phase1Capacity = "100–500 MW (10–20 MW floating turbines)",
            blueprintSummary = "Deep-water semi-submersible or spar-buoy floating turbines capturing higher, steadier offshore marine winds.",
            realisticEngineeringNotes = "15 MW class floating turbines cut in at 3.0 m/s, reach rated power near 11.5 m/s, and achieve ~42–52% annual capacity factor in strong coastal wind corridors after array wake losses (~8–10%).",
            metrics = listOf(
                SpecMetric("Unit Rating", "15 MW (10–20 MW class)"),
                SpecMetric("Phase 1 Fleet", "7–33 Floating Units"),
                SpecMetric("Cut-In / Rated", "3.0 / 11.5 m/s"),
                SpecMetric("Realistic Annual CF", "42–52%"),
            ),
            hotspotX = 0.14f,
            hotspotY = 0.25f,
        ),
        SubsystemSpec(
            id = "solar_array",
            title = "Floating Solar Array",
            shortTitle = "Solar",
            category = SubsystemCategory.RENEWABLE,
            flowStage = 1,
            phase1Capacity = "100–300 MW (wave-resistant platforms)",
            blueprintSummary = "Modular marine-grade PV membranes or articulated pontoon arrays anchored in sheltered nearshore zones.",
            realisticEngineeringNotes = "Marine evaporative cooling reduces PV cell temperature by 4–8°C versus land installs, improving peak efficiency by ~4–6%. Realistic ocean-protected DC/AC derate is ~0.86; diurnal average CF is ~20–24%.",
            metrics = listOf(
                SpecMetric("Phase 1 Footprint", "~0.9–2.6 km² sea surface"),
                SpecMetric("System Derate", "0.86 (marine cooling boost)"),
                SpecMetric("Peak Irradiance", "1,000 W/m²"),
                SpecMetric("Realistic Annual CF", "20–24%"),
            ),
            hotspotX = 0.27f,
            hotspotY = 0.37f,
        ),
        SubsystemSpec(
            id = "wave_energy",
            title = "Wave Energy",
            shortTitle = "Wave",
            category = SubsystemCategory.RENEWABLE,
            flowStage = 1,
            phase1Capacity = "10–50 MW (point absorbers & OWC)",
            blueprintSummary = "Point-absorber buoys and oscillating water column converters harvesting ocean swell orbital energy.",
            realisticEngineeringNotes = "Wave power scales with Hs² × Tp. Commercially still pre-utility scale; arrays typically achieve 25–38% capacity factor at 15–35 kW/m swell sites and require storm-lock survival above 5.5 m Hs.",
            metrics = listOf(
                SpecMetric("Converter Tech", "Point Absorber + OWC"),
                SpecMetric("Rated Swell (Hs)", "3.5 m (5.5 m survival)"),
                SpecMetric("Power Scaling", "∝ Hs² × Period"),
                SpecMetric("Realistic Annual CF", "25–38%"),
            ),
            hotspotX = 0.09f,
            hotspotY = 0.45f,
        ),
        SubsystemSpec(
            id = "otec",
            title = "OTEC Baseload Loop",
            shortTitle = "OTEC",
            category = SubsystemCategory.RENEWABLE,
            flowStage = 1,
            phase1Capacity = "50–200 MW continuous baseload",
            blueprintSummary = "Closed-loop Rankine cycle using 24–28°C surface water and 4–8°C deep water from 600–1,000 m depth.",
            realisticEngineeringNotes = "With ΔT = 21°C, Carnot limit is ~7.0% and real net Rankine efficiency is ~2.8–3.2% after ~28% parasitic pumping load across 800 m cold-water pipes. Generates 24/7 baseload and supplies ~3.2 m³/s per MW of nutrient-rich deep water.",
            metrics = listOf(
                SpecMetric("Warm Intake", "24–28°C @ 50–100 m"),
                SpecMetric("Cold Intake", "4–8°C @ 600–1,000 m"),
                SpecMetric("Net Thermal Eff.", "~2.8–3.2% (ΔT ≥ 20°C)"),
                SpecMetric("Cold Flow Rate", "~3.2 m³/s per MW net"),
            ),
            hotspotX = 0.33f,
            hotspotY = 0.56f,
        ),
        SubsystemSpec(
            id = "cloud_tower",
            title = "Cloud Tower (Research)",
            shortTitle = "Cloud",
            category = SubsystemCategory.RESEARCH_ECOLOGY,
            flowStage = 2,
            phase1Capacity = "Pilot Scale (~1.5–3.0 MW research load)",
            blueprintSummary = "Experimental marine cloud brightening / vapor plume facility studying local albedo and precipitation potential.",
            realisticEngineeringNotes = "Strictly an atmospheric research pilot (~2 MW for high-pressure seawater atomizers, cooling, and LiDAR telemetry). Cloud condensation effects are highly sensitive to wind shear and humidity and cannot guarantee local rainfall.",
            metrics = listOf(
                SpecMetric("Status", "Experimental Pilot"),
                SpecMetric("Nominal Draw", "1.5–3.0 MW"),
                SpecMetric("Aerosol Medium", "Filtered seawater mist"),
                SpecMetric("Primary Output", "Climate & cloud microphysics data"),
            ),
            hotspotX = 0.47f,
            hotspotY = 0.27f,
        ),
        SubsystemSpec(
            id = "desalination",
            title = "RO Desalination Plant",
            shortTitle = "Desal",
            category = SubsystemCategory.WATER_HYDROGEN,
            flowStage = 3,
            phase1Capacity = "50–200 Million Gallons/Day (MGD)",
            blueprintSummary = "Seawater reverse osmosis (SWRO) powered by coastal renewables with pressure-exchanger energy recovery.",
            realisticEngineeringNotes = "Modern SWRO with isobaric energy recovery consumes ~3.5 kWh/m³ (0.552 MW continuous per 1 MGD). A 100 MGD plant needs ~55.2 MW continuous and supplies ~300,000 coastal households.",
            metrics = listOf(
                SpecMetric("Specific Energy", "~3.5 kWh/m³ (0.55 MW/MGD)"),
                SpecMetric("Recovery Ratio", "~50% fresh / 50% brine"),
                SpecMetric("100 MGD Power", "~55.2 MW continuous"),
                SpecMetric("100 MGD Yield", "378,541 m³/day"),
            ),
            hotspotX = 0.63f,
            hotspotY = 0.34f,
        ),
        SubsystemSpec(
            id = "hydrogen",
            title = "Green Hydrogen Electrolysis",
            shortTitle = "Hydrogen",
            category = SubsystemCategory.WATER_HYDROGEN,
            flowStage = 4,
            phase1Capacity = "10,000–50,000 kg/day Green H₂ + O₂",
            blueprintSummary = "PEM/Alkaline electrolyzers converting purified RO water and surplus clean power into green H₂ and pure O₂.",
            realisticEngineeringNotes = "System-level electrolysis + compression uses ~54 kWh/kg H₂ (22.5 MW per 10,000 kg/day; 112.5 MW per 50,000 kg/day). Stoichiometrically yields 7.94 kg pure O₂ and consumes ~9 L purified water per kg H₂.",
            metrics = listOf(
                SpecMetric("System Energy", "~54 kWh/kg H₂"),
                SpecMetric("Water Draw", "~9 L purified / kg H₂"),
                SpecMetric("O₂ Byproduct", "7.94 kg O₂ / kg H₂"),
                SpecMetric("25 t/day Power", "~56.3 MW continuous"),
            ),
            hotspotX = 0.68f,
            hotspotY = 0.47f,
        ),
        SubsystemSpec(
            id = "upper_reservoir",
            title = "Upper Reservoir (Gravity Storage)",
            shortTitle = "Upper Res.",
            category = SubsystemCategory.STORAGE,
            flowStage = 4,
            phase1Capacity = "500 MWh – 5 GWh site-dependent",
            blueprintSummary = "Elevated coastal basin storing pumped water during renewable surpluses for multi-hour grid dispatch.",
            realisticEngineeringNotes = "At 300 m elevation head, storing 2,000 MWh (2 GWh) requires ~2.68 million m³ of active seawater/brackish volume. Seawater-lined basins prevent groundwater salinization.",
            metrics = listOf(
                SpecMetric("Storage Energy", "0.5–5.0 GWh"),
                SpecMetric("Round-Trip Eff.", "~78% (88% pump × 89% turb)"),
                SpecMetric("Vol @ 300 m Head", "~1.34M m³ per GWh"),
                SpecMetric("Response Time", "< 30 sec spinning reserve"),
            ),
            hotspotX = 0.89f,
            hotspotY = 0.14f,
        ),
        SubsystemSpec(
            id = "powerhouse",
            title = "Powerhouse (Gravity Turbines)",
            shortTitle = "Turbines",
            category = SubsystemCategory.STORAGE,
            flowStage = 4,
            phase1Capacity = "150–400 MW reversible Francis pump-turbines",
            blueprintSummary = "High-head penstocks and turbine hall dispatching clean power during wind/solar lulls and evening peaks.",
            realisticEngineeringNotes = "Reversible variable-speed pump-turbines absorb sub-minute wind/solar ramps and provide synchronous inertia for coastal grid stability. Corrosion-resistant duplex stainless steel is required for seawater.",
            metrics = listOf(
                SpecMetric("Turbine Efficiency", "~89% generating"),
                SpecMetric("Pump Efficiency", "~88% charging"),
                SpecMetric("Grid Service", "Frequency + Evening Peak"),
                SpecMetric("Metallurgy", "Duplex stainless / titanium"),
            ),
            hotspotX = 0.87f,
            hotspotY = 0.27f,
        ),
        SubsystemSpec(
            id = "lower_reservoir",
            title = "Lower Reservoir",
            shortTitle = "Lower Res.",
            category = SubsystemCategory.STORAGE,
            flowStage = 3,
            phase1Capacity = "Matched active surge & intake buffer",
            blueprintSummary = "Coastal retention basin buffering turbine discharge before ocean return or desalination intake.",
            realisticEngineeringNotes = "Decouples turbine tailrace surges from sensitive RO membrane intakes and allows thermal equilibration and sediment settling before discharge.",
            metrics = listOf(
                SpecMetric("Primary Role", "Tailrace surge buffer"),
                SpecMetric("Intake Synergy", "Pre-screened RO feed"),
                SpecMetric("Retention", "4–12 hours hydraulic"),
            ),
            hotspotX = 0.83f,
            hotspotY = 0.40f,
        ),
        SubsystemSpec(
            id = "nutrient_outflow",
            title = "Nutrient-Rich Outflow",
            shortTitle = "Outflow",
            category = SubsystemCategory.RESEARCH_ECOLOGY,
            flowStage = 5,
            phase1Capacity = "Blended deep OTEC + RO diffuser plume",
            blueprintSummary = "Submerged multi-port diffuser returning cool, nutrient-rich deep water blended with RO brine to boost kelp and marine life.",
            realisticEngineeringNotes = "Mixing ~4.4 m³/s of 70 ppt RO brine (100 MGD) into ~320 m³/s of OTEC deep discharge dilutes the salinity anomaly to < 0.5 ppt above ambient seawater while gently cooling warm surface waters.",
            metrics = listOf(
                SpecMetric("Salinity Anomaly", "< 0.5 ppt after OTEC mix"),
                SpecMetric("Nutrient Profile", "Deep nitrate & phosphate"),
                SpecMetric("Ecological Goal", "Kelp, plankton, fisheries"),
            ),
            hotspotX = 0.83f,
            hotspotY = 0.56f,
        ),
    )

    val flowStages: List<SystemFlowStage> = listOf(
        SystemFlowStage(
            stepNumber = 1,
            title = "1. Renewable Harvest",
            summary = "Wind (100–500 MW), Floating Solar (100–300 MW), Wave (10–50 MW), and 24/7 OTEC Baseload (50–200 MW).",
            subsystemIds = listOf("offshore_wind", "solar_array", "wave_energy", "otec"),
        ),
        SystemFlowStage(
            stepNumber = 2,
            title = "2. Power Management",
            summary = "Smart coastal microgrid dispatches electricity to Grid Baseload, SWRO Desalination, H₂ Electrolysis, Pumped Storage, and Cloud Research.",
            subsystemIds = listOf("cloud_tower", "desalination", "hydrogen", "powerhouse"),
        ),
        SystemFlowStage(
            stepNumber = 3,
            title = "3. Water Cycle",
            summary = "Deep & surface intakes feed OTEC, SWRO produces 50–200 MGD fresh water, and lower basin balances ocean return.",
            subsystemIds = listOf("otec", "desalination", "lower_reservoir"),
        ),
        SystemFlowStage(
            stepNumber = 4,
            title = "4. Multi-Modal Storage",
            summary = "Surplus electricity charges Upper Reservoir gravity hydro (0.5–5 GWh) and produces storable Green Hydrogen (10–50 t/day).",
            subsystemIds = listOf("upper_reservoir", "powerhouse", "hydrogen"),
        ),
        SystemFlowStage(
            stepNumber = 5,
            title = "5. Coupled Outputs",
            summary = "Delivers clean grid power, municipal freshwater, green H₂ + O₂, climate telemetry, and diluted nutrient-rich marine outflow.",
            subsystemIds = listOf("desalination", "hydrogen", "cloud_tower", "nutrient_outflow"),
        ),
    )

    val benefits: List<BenefitCardData> = listOf(
        BenefitCardData(
            id = "clean_energy",
            title = "Clean Baseload & Variable Power",
            metricHighlight = "200–800 MW",
            summary = "Combines high-capacity offshore wind and marine-cooled solar with 24/7 OTEC thermal baseload.",
        ),
        BenefitCardData(
            id = "fresh_water",
            title = "Fresh Water Security",
            metricHighlight = "50–200 MGD",
            summary = "Renewable-powered RO desalination supplies ~150,000–600,000 coastal households without fossil grid spikes.",
        ),
        BenefitCardData(
            id = "green_hydrogen",
            title = "Green Hydrogen & Pure Oxygen",
            metricHighlight = "10–50 t/day H₂",
            summary = "Flexible electrolysis absorbs midday renewable surpluses while producing ~8× mass in medical/industrial O₂.",
        ),
        BenefitCardData(
            id = "grid_stability",
            title = "Gravity Storage Grid Stability",
            metricHighlight = "0.5–5 GWh",
            summary = "Pumped-hydro turbines deliver synchronous inertia and multi-hour evening peak backup at ~78% round-trip efficiency.",
        ),
        BenefitCardData(
            id = "marine_restoration",
            title = "Brine Dilution & Marine Restoration",
            metricHighlight = "< 0.5 ppt ΔS",
            summary = "High-volume OTEC deep discharge dilutes RO brine before release, eliminating hyper-saline dead zones and nourishing kelp.",
        ),
        BenefitCardData(
            id = "drought_resilience",
            title = "Drought & Climate Resilience",
            metricHighlight = "Weather-Decoupled",
            summary = "Ocean-sourced water supply remains reliable during multi-year terrestrial droughts and reservoir depletion.",
        ),
        BenefitCardData(
            id = "climate_research",
            title = "Atmospheric & Cloud Research",
            metricHighlight = "Pilot Telemetry",
            summary = "Instrumented Cloud Tower tests seawater-aerosol microphysics while gathering coastal boundary-layer climate data.",
        ),
        BenefitCardData(
            id = "local_jobs",
            title = "Coastal Jobs & Port Infrastructure",
            metricHighlight = "Multi-Sector",
            summary = "Drives marine engineering, port fabrication, grid operation, aquaculture, and hydrogen export logistics.",
        ),
    )

    val considerations: List<ConsiderationItem> = listOf(
        ConsiderationItem(
            title = "OTEC Requires Steep Shelf & ΔT ≥ 20°C",
            category = "Thermodynamics & Bathymetry",
            detail = "Net OTEC power drops sharply below ΔT = 18°C due to ~28% cold-water pumping loads. Viable sites typically need 600–1,000 m water within 2–10 km of shore (e.g., tropical/subtropical islands or steep continental margins).",
        ),
        ConsiderationItem(
            title = "Phased Development With Proven Tech First",
            category = "Capital & Execution Risk",
            detail = "Offshore wind, floating solar, SWRO desalination, and pumped hydro are bankable TRL 9 technologies. Deploy those in Phase 1A before scaling utility-scale OTEC (TRL 6–7) and wave converters.",
        ),
        ConsiderationItem(
            title = "Seawater Pumped-Hydro Corrosion & Lining",
            category = "Civil Engineering",
            detail = "Only a handful of seawater pumped-hydro plants (e.g., Okinawa Yanbaru) have operated globally. Impermeable liners, duplex stainless turbines, and biofouling controls are mandatory to protect coastal aquifers.",
        ),
        ConsiderationItem(
            title = "Cloud Generation Is Strictly Experimental",
            category = "Atmospheric Science",
            detail = "Seawater aerosol seeding / marine cloud brightening research cannot guarantee local rainfall and requires strict meteorological governance, permitting, and environmental monitoring.",
        ),
        ConsiderationItem(
            title = "Multi-Agency Marine Permitting",
            category = "Environmental Compliance",
            detail = "Subsea intake/outfall diffusers, acoustic piling, and upwelling nutrients require fish-screen velocity limits (< 0.15 m/s) and baseline benthic/cetacean environmental impact assessments.",
        ),
    )

    fun presetInputs(preset: SimulationPreset): SimulationInputs = when (preset) {
        SimulationPreset.BALANCED_COASTAL -> SimulationInputs(
            preset = preset,
            windSpeedMs = 9.5f,
            solarIrradianceWm2 = 720f,
            waveHeightM = 2.1f,
            surfaceTempC = 26.5f,
            deepTempC = 5.0f,
            reservoirHeadM = 300f,
            gridDemandMw = 180f,
            targetDesalMgd = 100f,
            targetHydrogenKgDay = 25000f,
            cloudResearchEnabled = true,
        )
        SimulationPreset.PEAK_SOLAR_SURPLUS -> SimulationInputs(
            preset = preset,
            windSpeedMs = 10.8f,
            solarIrradianceWm2 = 960f,
            waveHeightM = 2.4f,
            surfaceTempC = 27.5f,
            deepTempC = 4.8f,
            reservoirHeadM = 320f,
            gridDemandMw = 160f,
            targetDesalMgd = 150f,
            targetHydrogenKgDay = 42000f,
            cloudResearchEnabled = true,
        )
        SimulationPreset.EVENING_PEAK -> SimulationInputs(
            preset = preset,
            windSpeedMs = 7.2f,
            solarIrradianceWm2 = 0f,
            waveHeightM = 1.8f,
            surfaceTempC = 26.0f,
            deepTempC = 5.0f,
            reservoirHeadM = 300f,
            initialStoragePct = 78f,
            gridDemandMw = 270f,
            targetDesalMgd = 90f,
            targetHydrogenKgDay = 15000f,
            cloudResearchEnabled = false,
        )
        SimulationPreset.CALM_DROUGHT_STRESS -> SimulationInputs(
            preset = preset,
            windSpeedMs = 4.5f,
            solarIrradianceWm2 = 680f,
            waveHeightM = 0.8f,
            surfaceTempC = 27.0f,
            deepTempC = 5.2f,
            reservoirHeadM = 280f,
            initialStoragePct = 55f,
            gridDemandMw = 150f,
            targetDesalMgd = 160f,
            targetHydrogenKgDay = 12000f,
            cloudResearchEnabled = true,
        )
        SimulationPreset.CUSTOM -> SimulationInputs(preset = SimulationPreset.CUSTOM)
    }

    fun presetSite(preset: CoastalSitePreset): FeasibilityInputs = when (preset) {
        CoastalSitePreset.HAWAII_KONA -> FeasibilityInputs(
            sitePreset = preset,
            distanceTo800mDepthKm = 3.2f,
            annualMeanDeltaTC = 22.0f,
            cliffElevationM = 290f,
            meanOffshoreWindMs = 7.8f,
            waveFluxKwPerM = 24f,
            localWaterStressScore = 62f,
        )
        CoastalSitePreset.SOCAL_BIGHT -> FeasibilityInputs(
            sitePreset = preset,
            distanceTo800mDepthKm = 18.0f,
            annualMeanDeltaTC = 13.5f,
            cliffElevationM = 240f,
            meanOffshoreWindMs = 7.6f,
            waveFluxKwPerM = 19f,
            localWaterStressScore = 88f,
        )
        CoastalSitePreset.ATACAMA_CHILE -> FeasibilityInputs(
            sitePreset = preset,
            distanceTo800mDepthKm = 9.5f,
            annualMeanDeltaTC = 15.5f,
            cliffElevationM = 460f,
            meanOffshoreWindMs = 8.9f,
            waveFluxKwPerM = 34f,
            localWaterStressScore = 95f,
        )
        CoastalSitePreset.CANARY_ISLANDS -> FeasibilityInputs(
            sitePreset = preset,
            distanceTo800mDepthKm = 4.8f,
            annualMeanDeltaTC = 17.5f,
            cliffElevationM = 350f,
            meanOffshoreWindMs = 9.4f,
            waveFluxKwPerM = 28f,
            localWaterStressScore = 82f,
        )
        CoastalSitePreset.CUSTOM -> FeasibilityInputs(sitePreset = CoastalSitePreset.CUSTOM)
    }
}
