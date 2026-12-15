package com.example.domain

import com.example.model.BenefitCardData
import com.example.model.CoastalSitePreset
import com.example.model.ConsiderationItem
import com.example.model.FeasibilityInputs
import com.example.model.ScadaFaultMode
import com.example.model.SimulationInputs
import com.example.model.SimulationPreset
import com.example.model.SpecMetric
import com.example.model.SubsystemCategory
import com.example.model.SubsystemSpec
import com.example.model.SystemFlowStage
import com.example.model.TechnologyMaturity

data class SiteComparisonRow(
    val field: String,
    val konaValue: String,
    val laJollaValue: String,
)

data class Phase1CapexSlice(
    val category: String,
    val rangeBillions: String,
    val basis: String,
)

data class FunderQaItem(
    val question: String,
    val destination: String,
    val answer: String,
)

object MegasystemData {

    const val MODEL_VERSION = "v4.2-bennu-capacity"
    const val MODEL_DATE = "2026-12-13"
    const val MODEL_AUTHOR = "Bennu Ocean Genesis Engineering Team"
    const val MODEL_CHANGELOG = "Closed zero-sum MW ledger (Sources - Uses - Export = 0.0 MW); reconciled 3.50 kWh/m³ all-in SWRO vs 2.40 kWh/m³ ARPA-E target; unified 21.5°C Kona OTEC ΔT; added winter/storm presets, Kona vs La Jolla site coupling, and provable buoy timestamps."

    val subsystems: List<SubsystemSpec> = listOf(
        SubsystemSpec(
            id = "offshore_wind",
            title = "Offshore Wind",
            shortTitle = "Wind",
            category = SubsystemCategory.RENEWABLE,
            maturity = TechnologyMaturity.PROVEN,
            flowStage = 1,
            phase1Capacity = "100–500 MW (10–20 MW floating turbines)",
            blueprintSummary = "Deep-water semi-submersible or spar-buoy floating turbines capturing higher, steadier offshore marine winds.",
            realisticEngineeringNotes = "15 MW class floating turbines cut in at 3.0 m/s, reach rated power near 11.5 m/s, feather above 25.0 m/s, and achieve ~42–52% annual CF after ~8–10% array wake losses.",
            metrics = listOf(
                SpecMetric("Unit Rating", "15 MW (10–20 MW class)"),
                SpecMetric("Phase 1 Fleet", "7–33 Floating Units"),
                SpecMetric("Cut-In / Rated / Cut-Out", "3.0 / 11.5 / 25.0 m/s"),
                SpecMetric("Modeled Annual CF", "42–52%"),
            ),
            hotspotX = 0.14f,
            hotspotY = 0.25f,
        ),
        SubsystemSpec(
            id = "solar_array",
            title = "Floating Solar Array",
            shortTitle = "Solar",
            category = SubsystemCategory.RENEWABLE,
            maturity = TechnologyMaturity.PROVEN,
            flowStage = 1,
            phase1Capacity = "100–300 MW (wave-resistant platforms)",
            blueprintSummary = "Modular marine-grade PV membranes or articulated pontoon arrays anchored in sheltered nearshore zones.",
            realisticEngineeringNotes = "Marine evaporative cooling reduces PV cell temperature by 4–8°C versus land installs, improving peak efficiency by ~4–6%. Modeled DC/AC derate is ~0.86; diurnal average CF is ~20–24%.",
            metrics = listOf(
                SpecMetric("Phase 1 Footprint", "~0.9–2.6 km² sea surface"),
                SpecMetric("System Derate", "0.86 (marine cooling boost)"),
                SpecMetric("Peak Irradiance", "1,000 W/m²"),
                SpecMetric("Modeled Annual CF", "20–24%"),
            ),
            hotspotX = 0.27f,
            hotspotY = 0.37f,
        ),
        SubsystemSpec(
            id = "wave_energy",
            title = "Wave Energy",
            shortTitle = "Wave",
            category = SubsystemCategory.RENEWABLE,
            maturity = TechnologyMaturity.INTEGRATED_PILOT,
            honestyNote = "Supplemental contributor (25–38% CF); storm-locked above 5.5 m Hs.",
            flowStage = 1,
            phase1Capacity = "10–50 MW (point absorbers & OWC)",
            blueprintSummary = "Point-absorber buoys and oscillating water column converters harvesting ocean swell orbital energy.",
            realisticEngineeringNotes = "Wave power scales with Hs² × Tp. Still scaling to utility scale; arrays typically achieve 25–38% capacity factor at 15–35 kW/m swell sites and require storm-lock survival above 5.5 m Hs.",
            metrics = listOf(
                SpecMetric("Converter Tech", "Point Absorber + OWC"),
                SpecMetric("Rated Swell (Hs)", "3.5 m (5.5 m survival)"),
                SpecMetric("Power Scaling", "∝ Hs² × Period"),
                SpecMetric("Modeled Annual CF", "25–38%"),
            ),
            hotspotX = 0.09f,
            hotspotY = 0.45f,
        ),
        SubsystemSpec(
            id = "otec",
            title = "OTEC Baseload Loop",
            shortTitle = "OTEC",
            category = SubsystemCategory.RENEWABLE,
            maturity = TechnologyMaturity.INTEGRATED_PILOT,
            honestyNote = "Only Net MW (after ~28% cold-pipe pumping load) is credited to the ledger.",
            flowStage = 1,
            phase1Capacity = "50–200 MW net continuous baseload",
            blueprintSummary = "Closed-loop Rankine cycle using 24–28°C surface water and 4–8°C deep water from 600–1,000 m depth.",
            realisticEngineeringNotes = "At modeled ΔT = 21.5°C, Carnot limit is ~7.2% and net Rankine efficiency is ~2.8–3.2% after ~28% parasitic pumping across 800 m cold-water pipes. Supplies ~3.2 m³/s per MW net of deep water.",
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
            title = "Cloud Tower (Research Pilot)",
            shortTitle = "Cloud",
            category = SubsystemCategory.RESEARCH_ECOLOGY,
            maturity = TechnologyMaturity.RESEARCH_PILOT,
            honestyNote = "Research / Pilot only — draws ~2.0 MW auxiliary power; contributes 0 MW and 0 MGD to Phase-1 headline output.",
            flowStage = 2,
            phase1Capacity = "Pilot Scale (1.5–3.0 MW research load)",
            blueprintSummary = "Experimental marine cloud brightening / vapor plume facility studying local albedo and boundary-layer microphysics.",
            realisticEngineeringNotes = "Strictly an atmospheric research pilot (~2.0 MW load for high-pressure seawater atomizers and LiDAR telemetry). Excluded from municipal water guarantees and headline energy output.",
            metrics = listOf(
                SpecMetric("Maturity", "Research / Pilot (TRL 3–4)"),
                SpecMetric("Nominal Draw", "2.0 MW optional load"),
                SpecMetric("Aerosol Medium", "Filtered seawater mist"),
                SpecMetric("Guaranteed Yield", "0 MGD (experimental only)"),
            ),
            hotspotX = 0.47f,
            hotspotY = 0.27f,
        ),
        SubsystemSpec(
            id = "desalination",
            title = "RO Desalination Plant",
            shortTitle = "Desal",
            category = SubsystemCategory.WATER_HYDROGEN,
            maturity = TechnologyMaturity.PROVEN,
            honestyNote = "Modeled at 3.50 kWh/m³ all-in plant power (vs. 2.40 kWh/m³ ARPA-E membrane target).",
            flowStage = 3,
            phase1Capacity = "50–200 Million Gallons/Day (MGD)",
            blueprintSummary = "Seawater reverse osmosis (SWRO) powered by coastal renewables with isobaric pressure-exchanger energy recovery.",
            realisticEngineeringNotes = "Modeled all-in plant energy (intake + pretreatment + RO + ERD + brine + distribution) is 3.50 kWh/m³ (0.552 MW/MGD; 55.2 MW at 100.0 MGD). ARPA-E membrane target is 2.40 kWh/m³ (~37.9 MW at 100.0 MGD). Recovery ratio 50% (Intake = Product + Brine).",
            metrics = listOf(
                SpecMetric("All-In Modeled SEC", "3.50 kWh/m³ (0.552 MW/MGD)"),
                SpecMetric("ARPA-E Target SEC", "2.40 kWh/m³ (target, ~37.9 MW)"),
                SpecMetric("Recovery Ratio", "50% fresh / 50% brine"),
                SpecMetric("Demand Basis", "300 gal/home/day incl. losses"),
            ),
            hotspotX = 0.63f,
            hotspotY = 0.34f,
        ),
        SubsystemSpec(
            id = "hydrogen",
            title = "Green Hydrogen Electrolysis",
            shortTitle = "Hydrogen",
            category = SubsystemCategory.WATER_HYDROGEN,
            maturity = TechnologyMaturity.PROVEN,
            honestyNote = "Includes 350-bar compression (54 kWh/kg); liquefaction excluded. Consumes ~0.06 MGD stoichiometric water.",
            flowStage = 4,
            phase1Capacity = "10,000–50,000 kg/day Green H₂ + O₂",
            blueprintSummary = "PEM/Alkaline electrolyzers converting purified RO permeate and renewable electricity into green H₂ and pure O₂.",
            realisticEngineeringNotes = "System-level electrolysis + 350-bar compression uses 54 kWh/kg H₂ (22.5 MW per 10,000 kg/day; 56.3 MW at 25,000 kg/day). Liquefaction excluded. Consumes ~9 L purified (~10.5 L raw permeate incl. DI polishing) per kg H₂ and yields 7.94 kg O₂/kg H₂.",
            metrics = listOf(
                SpecMetric("System Energy", "54 kWh/kg (incl. 350-bar comp.)"),
                SpecMetric("Process Water", "9 L stoich. / 10.5 L w/ DI loss"),
                SpecMetric("O₂ Byproduct", "7.94 kg O₂ / kg H₂"),
                SpecMetric("25.0 t/d Draw", "56.3 MW continuous"),
            ),
            hotspotX = 0.68f,
            hotspotY = 0.47f,
        ),
        SubsystemSpec(
            id = "upper_reservoir",
            title = "Upper Reservoir (Gravity Storage)",
            shortTitle = "Upper Res.",
            category = SubsystemCategory.STORAGE,
            maturity = TechnologyMaturity.INTEGRATED_PILOT,
            honestyNote = "Fuel-free pumped storage — not free energy (78% round-trip efficiency; must be charged by wind/solar/OTEC).",
            flowStage = 4,
            phase1Capacity = "500 MWh – 5 GWh site-dependent",
            blueprintSummary = "Lined elevated coastal basin storing pumped seawater during renewable surpluses for calm-night & peak dispatch.",
            realisticEngineeringNotes = "At 300 m elevation head, storing 2,000 MWh (2.00 GWh) requires ~2.68M m³ active seawater volume with impermeable HDPE double-lining and leak detection to protect coastal aquifers.",
            metrics = listOf(
                SpecMetric("Storage Energy", "0.5–5.0 GWh"),
                SpecMetric("Round-Trip Eff.", "78% (88% pump × 89% turb)"),
                SpecMetric("Vol @ 300 m Head", "~1.34M m³ per GWh"),
                SpecMetric("Honest Basis", "Fuel-free, not free energy"),
            ),
            hotspotX = 0.89f,
            hotspotY = 0.14f,
        ),
        SubsystemSpec(
            id = "powerhouse",
            title = "Powerhouse (Gravity Turbines)",
            shortTitle = "Turbines",
            category = SubsystemCategory.STORAGE,
            maturity = TechnologyMaturity.INTEGRATED_PILOT,
            honestyNote = "Fuel-free mechanical dispatch (89% generating / 88% pumping); duplex stainless/titanium wetted parts.",
            flowStage = 4,
            phase1Capacity = "150–400 MW reversible Francis pump-turbines",
            blueprintSummary = "High-head penstocks and variable-speed turbine hall dispatching power during wind/solar lulls and evening peaks.",
            realisticEngineeringNotes = "Reversible variable-speed pump-turbines absorb sub-minute wind/solar ramps and provide synchronous inertia for coastal grid stability. Requires duplex stainless steel and titanium corrosion protection.",
            metrics = listOf(
                SpecMetric("Turbine Efficiency", "89% generating"),
                SpecMetric("Pump Efficiency", "88% charging"),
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
            maturity = TechnologyMaturity.INTEGRATED_PILOT,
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
            maturity = TechnologyMaturity.INTEGRATED_PILOT,
            honestyNote = "Subsea multi-port diffuser mandatory where OTEC return flow is absent to hold ΔS <= +1.0 ppt.",
            flowStage = 5,
            phase1Capacity = "Blended deep OTEC + RO diffuser plume",
            blueprintSummary = "Submerged multi-port diffuser returning cool, nutrient-rich deep water blended with RO brine to boost kelp and marine life.",
            realisticEngineeringNotes = "Mixing ~4.4 m³/s of 70 ppt RO brine (100.0 MGD) into ~320 m³/s of OTEC deep discharge dilutes the salinity anomaly to < 0.5 ppt above ambient seawater while moderating plume temperature.",
            metrics = listOf(
                SpecMetric("Salinity Anomaly", "< 0.5 ppt w/ OTEC mix"),
                SpecMetric("Nutrient Profile", "Deep nitrate & phosphate"),
                SpecMetric("Discharge Method", "Multi-port subsea diffuser"),
            ),
            hotspotX = 0.83f,
            hotspotY = 0.56f,
        ),
    )

    val flowStages: List<SystemFlowStage> = listOf(
        SystemFlowStage(
            stepNumber = 1,
            title = "1. Renewable Harvest",
            summary = "Wind (100–500 MW), Floating Solar (100–300 MW), Wave (10–50 MW), and 24/7 OTEC Net Baseload (50–200 MW).",
            subsystemIds = listOf("offshore_wind", "solar_array", "wave_energy", "otec"),
        ),
        SystemFlowStage(
            stepNumber = 2,
            title = "2. Zero-Sum Dispatch",
            summary = "Microgrid allocates every MW across Grid, SWRO All-In, Green H₂, Hydro Charge, Aux/Losses, and Export (Residual = 0.0 MW).",
            subsystemIds = listOf("cloud_tower", "desalination", "hydrogen", "powerhouse"),
        ),
        SystemFlowStage(
            stepNumber = 3,
            title = "3. Water Mass Balance",
            summary = "Intake = Product + Brine (50% SWRO recovery); deep & surface intakes feed OTEC and lower retention basin.",
            subsystemIds = listOf("otec", "desalination", "lower_reservoir"),
        ),
        SystemFlowStage(
            stepNumber = 4,
            title = "4. Multi-Modal Storage",
            summary = "Fuel-free Pumped Hydro (0.5–5 GWh, 78% RTE) and storable Green Hydrogen (10–50 t/day + 7.94x O₂).",
            subsystemIds = listOf("upper_reservoir", "powerhouse", "hydrogen"),
        ),
        SystemFlowStage(
            stepNumber = 5,
            title = "5. Verified Outputs",
            summary = "Delivers clean grid power, freshwater (MGD), green H₂ + O₂, and NPDES-compliant diluted subsea outflow.",
            subsystemIds = listOf("desalination", "hydrogen", "cloud_tower", "nutrient_outflow"),
        ),
    )

    val siteComparisonRows: List<SiteComparisonRow> = listOf(
        SiteComparisonRow(
            field = "Bathymetry & 800 m Intake",
            konaValue = "Steep volcanic shelf; 3.2 km offshore to 800 m depth",
            laJollaValue = "Wide continental shelf; ~18.0 km to 800 m (La Jolla Canyon ~12 km)",
        ),
        SiteComparisonRow(
            field = "Modeled OTEC ΔT & Net Output",
            konaValue = "21.5°C modeled ΔT → ~100 MW net (after 38 MW pump load)",
            laJollaValue = "13.5°C modeled ΔT → ~0–18 MW net; excluded from Phase-1 baseload",
        ),
        SiteComparisonRow(
            field = "Wind & Solar Resource",
            konaValue = "9.5 m/s trade-wind corridor • 720 W/m² • 2.1 m swell",
            laJollaValue = "7.6 m/s coastal breeze • 680 W/m² • 1.8 m Pacific swell",
        ),
        SiteComparisonRow(
            field = "Water Demand & Brine Method",
            konaValue = "High tourist/ag draw; RO brine blended 1:12 in OTEC outfall (<0.5 ppt)",
            laJollaValue = "Severe municipal water stress; multi-port benthic diffuser required",
        ),
        SiteComparisonRow(
            field = "Permitting Path & Status",
            konaValue = "Hawaii CZM, EPA NPDES 316(b), FERC, BOEM (Pre-filing/Scoping)",
            laJollaValue = "CA Coastal Comm., SWRCB Ocean Plan, NOAANMS/Scripps (Pre-scoping)",
        ),
        SiteComparisonRow(
            field = "Offtake Categories",
            konaValue = "HELCO island utility PPA, County DWS potable, maritime H₂ port",
            laJollaValue = "San Diego CWA municipal water, CAISO evening peak, Port H₂ heavy duty",
        ),
        SiteComparisonRow(
            field = "Unverified Field Surveys",
            konaValue = "Geotech core logs & 12-mo ADCP current mooring: Not yet surveyed",
            laJollaValue = "Canyon slope stability & benthic EIS baseline: Not yet surveyed",
        ),
    )

    val phase1CapexBreakdown: List<Phase1CapexSlice> = listOf(
        Phase1CapexSlice("Offshore Floating Wind (300 MW)", "$1.05B – $1.25B", "~$3.8M/MW installed (mooring + export cable)"),
        Phase1CapexSlice("Floating Solar + Wave (200 + 30 MW)", "$0.34B – $0.46B", "$1.15M/MW PV + $5.5M/MW wave (integrated pilot)"),
        Phase1CapexSlice("OTEC Loop & 800 m Pipe (100 MW net)", "$0.85B – $1.10B", "$9.2M/MW net (Kona only; excluded at SoCal)"),
        Phase1CapexSlice("Gravity Pumped Hydro (2.0 GWh / 300 m)", "$0.32B – $0.44B", "$180/kWh lined coastal basins + Francis hall"),
        Phase1CapexSlice("SWRO Desal + Brine Diffuser (100 MGD)", "$1.20B – $1.50B", "$13.5M/MGD incl. intake screens & multi-port diffuser"),
        Phase1CapexSlice("Green H₂ Electrolyzer + 350 bar (56 MW)", "$0.06B – $0.09B", "$1.25M/MW PEM + balance of plant (excl. liquefier)"),
    )

    val funderQaMatrix: List<FunderQaItem> = listOf(
        FunderQaItem(
            question = "1. What does Phase 1 cost, and what does this raise buy?",
            destination = "Advisor & One-Pager",
            answer = "Modeled full Phase-1 island capex is $3.6B–$4.8B (pre-30% ITC); initial seed/Series-A funds front-end engineering (FEED), ADCP/geotech surveys, and NEPA/NPDES permitting — exact allocation is in the Funding One-Pager.",
        ),
        FunderQaItem(
            question = "2. What do power, water, and hydrogen cost per unit?",
            destination = "Simulator & Finance Studio",
            answer = "Modeled benchmarks at Kona defaults: ~$90–125/MWh LCOE, ~$1.35–1.75/m³ LCOW (at 3.50 kWh/m³), and ~$4.20–5.80/kg LCOH before 45V PTC; pilot O&M validation is pending field data.",
        ),
        FunderQaItem(
            question = "3. What is proven vs. research?",
            destination = "Blueprint (Maturity Tags)",
            answer = "Wind, Floating Solar, SWRO, and PEM Electrolysis are Proven (TRL 9). Wave, OTEC, Pumped Seawater Hydro, and Outflow are Integrated Pilot (TRL 6–7). Cloud Tower is strictly Research/Pilot (0 MW / 0 MGD credit).",
        ),
        FunderQaItem(
            question = "4. Permits, site control, and environmental review?",
            destination = "Site & Plume Permitting",
            answer = "Tracked per agency (NEPA EIS, EPA NPDES 316(b), BOEM, FERC, NOAA). Subsea geotech cores and benthic EIS baselines are explicitly marked 'Not yet surveyed' as the initial work plan.",
        ),
        FunderQaItem(
            question = "5. Who buys the outputs?",
            destination = "Site Comparison Matrix",
            answer = "Target offtake categories: island/coastal utility PPA (Evening Peak), municipal water agencies (potable MGD), and port maritime/industrial H₂ + medical O₂ buyers. Commercial LOIs are tracked separately in the data room.",
        ),
        FunderQaItem(
            question = "6. What breaks first (single-point failure audit)?",
            destination = "SCADA Fault Lab",
            answer = "Highest sensitivity risks: cold-water pipe biofouling/storm loading, brine dilution without OTEC flow, turbine seawater corrosion, and wind-lull storage duration (all stress-tested live in the Fault Lab).",
        ),
    )

    val benefits: List<BenefitCardData> = listOf(
        BenefitCardData(
            id = "clean_energy",
            title = "Clean Baseload & Variable Power",
            metricHighlight = "200–800 MW Installed",
            summary = "Combines bankable offshore wind and marine-cooled solar with 24/7 OTEC thermal net baseload where ΔT ≥ 20°C.",
        ),
        BenefitCardData(
            id = "fresh_water",
            title = "Fresh Water Security",
            metricHighlight = "50.0–200.0 MGD",
            summary = "Renewable-powered RO desalination modeled at 3.50 kWh/m³ all-in (2.40 kWh/m³ ARPA-E target) with balanced 50% recovery.",
        ),
        BenefitCardData(
            id = "green_hydrogen",
            title = "Green Hydrogen & Pure Oxygen",
            metricHighlight = "10.0–50.0 t/d H₂",
            summary = "Flexible PEM electrolysis (54 kWh/kg incl. 350-bar compression) yields 7.94× mass pure O₂ and consumes ~0.06 MGD at 25 t/d.",
        ),
        BenefitCardData(
            id = "grid_stability",
            title = "Gravity Storage Grid Stability",
            metricHighlight = "0.5–5.0 GWh • 78% RTE",
            summary = "Fuel-free seawater pumped hydro (not free energy) provides multi-hour evening peak and calm-night desalination carry.",
        ),
        BenefitCardData(
            id = "marine_restoration",
            title = "Brine Dilution & Marine Outflow",
            metricHighlight = "< 0.5 ppt ΔS",
            summary = "High-volume OTEC deep discharge or multi-port diffusers dilute 70 ppt RO brine below the EPA +1.0 ppt mixing threshold.",
        ),
        BenefitCardData(
            id = "drought_resilience",
            title = "Drought & Climate Resilience",
            metricHighlight = "Weather-Decoupled",
            summary = "Ocean-sourced potable supply remains insulated from terrestrial aquifer depletion and multi-year watershed droughts.",
        ),
        BenefitCardData(
            id = "climate_research",
            title = "Atmospheric Cloud Research Pilot",
            metricHighlight = "Research Only (0 Yield)",
            summary = "Instrumented 2.0 MW Cloud Tower studies boundary-layer microphysics; excluded from Phase-1 water/power guarantees.",
        ),
        BenefitCardData(
            id = "local_jobs",
            title = "Coastal Jobs & Port Infrastructure",
            metricHighlight = "Multi-Sector",
            summary = "Drives marine engineering, port fabrication, subsea cable O&M, aquaculture, and maritime hydrogen logistics.",
        ),
    )

    val considerations: List<ConsiderationItem> = listOf(
        ConsiderationItem(
            title = "OTEC Requires Steep Shelf & ΔT ≥ 20°C",
            category = "Thermodynamics & Bathymetry",
            detail = "Net OTEC power drops sharply below ΔT = 18°C due to ~28% cold-water pumping loads. Viable sites need 600–1,000 m water within 2–10 km of shore (Kona: 3.2 km, 21.5°C; La Jolla: 18 km, 13.5°C -> excluded).",
        ),
        ConsiderationItem(
            title = "Phased Development With Proven Tech First",
            category = "Capital & Execution Risk",
            detail = "Offshore wind, floating solar, SWRO desalination, and PEM electrolysis are TRL 9 technologies. Deploy those in Phase 1A before scaling utility-scale OTEC (TRL 6–7) and wave converters.",
        ),
        ConsiderationItem(
            title = "Seawater Pumped-Hydro Corrosion & Lining",
            category = "Civil Engineering",
            detail = "Fuel-free pumped storage (78% RTE) requires double-HDPE basin liners, leak detection, and duplex stainless/titanium turbines to protect coastal freshwater aquifers.",
        ),
        ConsiderationItem(
            title = "Cloud Tower Is Strictly Experimental",
            category = "Atmospheric Science",
            detail = "Draws 2.0 MW optional research load only; contributes zero MW and zero MGD to Phase-1 headline output and is never relied upon for municipal water guarantees.",
        ),
        ConsiderationItem(
            title = "Multi-Agency Marine Permitting",
            category = "Environmental Compliance",
            detail = "Subsea intake screens (<0.15 m/s velocity) and NPDES brine diffusers (<= +1.0 ppt at 50 m) require site-specific benthic EIS and cetacean surveys prior to construction.",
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
            faultMode = ScadaFaultMode.NONE,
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
            faultMode = ScadaFaultMode.NONE,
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
            faultMode = ScadaFaultMode.NONE,
        )
        SimulationPreset.CALM_DROUGHT_STRESS -> SimulationInputs(
            preset = preset,
            windSpeedMs = 4.5f,
            solarIrradianceWm2 = 680f,
            waveHeightM = 0.8f,
            surfaceTempC = 26.8f,
            deepTempC = 5.0f,
            reservoirHeadM = 280f,
            initialStoragePct = 55f,
            gridDemandMw = 150f,
            targetDesalMgd = 160f,
            targetHydrogenKgDay = 12000f,
            cloudResearchEnabled = true,
            faultMode = ScadaFaultMode.NONE,
        )
        SimulationPreset.WINTER_SWELL -> SimulationInputs(
            preset = preset,
            windSpeedMs = 13.5f,
            solarIrradianceWm2 = 420f,
            waveHeightM = 3.8f,
            surfaceTempC = 21.5f,
            deepTempC = 5.5f,
            reservoirHeadM = 300f,
            initialStoragePct = 65f,
            gridDemandMw = 210f,
            targetDesalMgd = 100f,
            targetHydrogenKgDay = 25000f,
            cloudResearchEnabled = false,
            faultMode = ScadaFaultMode.NONE,
        )
        SimulationPreset.STORM_SURVIVAL -> SimulationInputs(
            preset = preset,
            windSpeedMs = 25.5f,
            solarIrradianceWm2 = 180f,
            waveHeightM = 5.6f,
            surfaceTempC = 25.5f,
            deepTempC = 5.0f,
            reservoirHeadM = 300f,
            initialStoragePct = 80f,
            gridDemandMw = 140f,
            targetDesalMgd = 90f,
            targetHydrogenKgDay = 10000f,
            cloudResearchEnabled = false,
            faultMode = ScadaFaultMode.STORM_CUTOUT,
        )
        SimulationPreset.CUSTOM -> SimulationInputs(preset = SimulationPreset.CUSTOM)
    }

    fun presetSite(preset: CoastalSitePreset): FeasibilityInputs = when (preset) {
        CoastalSitePreset.HAWAII_KONA -> FeasibilityInputs(
            sitePreset = preset,
            distanceTo800mDepthKm = 3.2f,
            annualMeanDeltaTC = 21.5f,
            cliffElevationM = 290f,
            meanOffshoreWindMs = 9.5f,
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

    fun physicalSimulationOverridesForSite(
        site: FeasibilityInputs,
        current: SimulationInputs,
    ): SimulationInputs = when (site.sitePreset) {
        CoastalSitePreset.HAWAII_KONA -> current.copy(
            preset = SimulationPreset.CUSTOM,
            windSpeedMs = 9.5f,
            solarIrradianceWm2 = 720f,
            waveHeightM = 2.1f,
            surfaceTempC = 26.5f,
            deepTempC = 5.0f,
            otecInstalledMw = 100f,
            reservoirHeadM = site.cliffElevationM,
        )
        CoastalSitePreset.SOCAL_BIGHT -> current.copy(
            preset = SimulationPreset.CUSTOM,
            windSpeedMs = 7.6f,
            solarIrradianceWm2 = 680f,
            waveHeightM = 1.8f,
            surfaceTempC = 19.7f,
            deepTempC = 6.2f, // 13.5°C ΔT -> OTEC excluded from Phase 1
            otecInstalledMw = 0f,
            reservoirHeadM = site.cliffElevationM,
        )
        CoastalSitePreset.ATACAMA_CHILE -> current.copy(
            preset = SimulationPreset.CUSTOM,
            windSpeedMs = 8.9f,
            solarIrradianceWm2 = 920f,
            waveHeightM = 2.8f,
            surfaceTempC = 20.9f,
            deepTempC = 5.4f, // 15.5°C ΔT -> marginal OTEC
            otecInstalledMw = 50f,
            reservoirHeadM = site.cliffElevationM,
        )
        CoastalSitePreset.CANARY_ISLANDS -> current.copy(
            preset = SimulationPreset.CUSTOM,
            windSpeedMs = 9.4f,
            solarIrradianceWm2 = 780f,
            waveHeightM = 2.4f,
            surfaceTempC = 24.5f,
            deepTempC = 7.0f, // 17.5°C ΔT
            otecInstalledMw = 60f,
            reservoirHeadM = site.cliffElevationM,
        )
        CoastalSitePreset.CUSTOM -> current.copy(
            preset = SimulationPreset.CUSTOM,
            windSpeedMs = site.meanOffshoreWindMs,
            surfaceTempC = (5.5f + site.annualMeanDeltaTC).coerceIn(14f, 31f),
            deepTempC = 5.5f,
            reservoirHeadM = site.cliffElevationM,
        )
    }
}

