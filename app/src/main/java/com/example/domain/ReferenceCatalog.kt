package com.example.domain

import androidx.annotation.DrawableRes
import com.example.R

data class CityOption(
    val countryCode: String,
    val countryName: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val authorityLabel: String,
    val plantingSeason: String
)

enum class SpaceCategory(val label: String) {
    SMALL("Small"),
    MEDIUM("Medium"),
    LARGE("Large")
}

data class TreeSpecies(
    val id: String,
    val commonName: String,
    val localName: String,
    val scientificName: String,
    val countryCode: String,
    val space: SpaceCategory,
    val nativeStatus: String,
    val matureHeightMeters: String,
    val canopyShape: String,
    val waterNeeds: String,
    val rootBehavior: String,
    val growthRate: String,
    val maintenanceNote: String,
    @DrawableRes val imageRes: Int
)

data class LearningGuide(
    val id: String,
    val title: String,
    val category: String,
    val readTimeMinutes: Int,
    val summary: String,
    val keyPoints: List<String>
)

object ReferenceCatalog {
    val cities: List<CityOption> = listOf(
        CityOption("IN", "India", "Pune", 18.5204, 73.8567, "Nagar Nigam / Ward", "Monsoon (Jun–Sep)"),
        CityOption("IN", "India", "Bengaluru", 12.9716, 77.5946, "BBMP Ward", "Monsoon (Jun–Oct)"),
        CityOption("IN", "India", "New Delhi", 28.6139, 77.2090, "MCD / NDMC Ward", "Monsoon (Jul–Sep)"),
        CityOption("IN", "India", "Mumbai", 19.0760, 72.8777, "BMC Ward", "Monsoon (Jun–Sep)"),
        CityOption("IN", "India", "Jaipur", 26.9124, 75.7873, "Nagar Nigam Ward", "Monsoon (Jul–Sep)"),
        CityOption("GB", "United Kingdom", "London", 51.5072, -0.1276, "Borough Council", "Autumn–Winter (Nov–Mar)"),
        CityOption("US", "United States", "Portland", 45.5152, -122.6784, "City Urban Forestry", "Autumn–Spring (Oct–Apr)"),
        CityOption("DE", "Germany", "Berlin", 52.5200, 13.4050, "District Green Office", "Autumn–Spring (Oct–Mar)"),
        CityOption("JP", "Japan", "Kyoto", 35.0116, 135.7681, "City Ward Office", "Spring / Autumn"),
        CityOption("BR", "Brazil", "Curitiba", -25.4284, -49.2733, "Municipal Secretariat", "Wet Season (Oct–Mar)")
    )

    fun findCity(city: String): CityOption =
        cities.firstOrNull { it.city.equals(city, ignoreCase = true) } ?: cities.first()

    val indiaSpecies: List<TreeSpecies> = listOf(
        TreeSpecies(
            id = "harsingar",
            commonName = "Harsingar",
            localName = "पारिजात / हरसिंगार",
            scientificName = "Nyctanthes arbor-tristis",
            countryCode = "IN",
            space = SpaceCategory.SMALL,
            nativeStatus = "Native to India",
            matureHeightMeters = "3–5 m",
            canopyShape = "Compact rounded",
            waterNeeds = "Low to moderate once established",
            rootBehavior = "Non-aggressive, suitable near narrow lanes",
            growthRate = "Moderate",
            maintenanceNote = "Fragrant night-blooming shrub-tree; light seasonal pruning keeps crown open.",
            imageRes = R.drawable.img_tree_amaltas
        ),
        TreeSpecies(
            id = "kachnar",
            commonName = "Kachnar",
            localName = "कचनार",
            scientificName = "Bauhinia variegata",
            countryCode = "IN",
            space = SpaceCategory.SMALL,
            nativeStatus = "Native to South Asia",
            matureHeightMeters = "4–8 m",
            canopyShape = "Light spreading umbrella",
            waterNeeds = "Moderate; drought-tolerant when mature",
            rootBehavior = "Moderate root spread; leave 1.2 m tree pit",
            growthRate = "Moderate to fast",
            maintenanceNote = "Fits small to medium urban spaces; bright spring flowers support pollinators.",
            imageRes = R.drawable.img_tree_amaltas
        ),
        TreeSpecies(
            id = "amaltas",
            commonName = "Amaltas",
            localName = "अमलतास (Golden Shower)",
            scientificName = "Cassia fistula",
            countryCode = "IN",
            space = SpaceCategory.MEDIUM,
            nativeStatus = "Native to India",
            matureHeightMeters = "8–12 m",
            canopyShape = "Graceful arching crown",
            waterNeeds = "Low once established",
            rootBehavior = "Generally pavement-friendly with proper pit",
            growthRate = "Moderate",
            maintenanceNote = "Iconic summer bloomer providing dappled shade over parks and footpaths.",
            imageRes = R.drawable.img_tree_amaltas
        ),
        TreeSpecies(
            id = "maulsari",
            commonName = "Maulsari",
            localName = "मौलसरी / बकुल",
            scientificName = "Mimusops elengi",
            countryCode = "IN",
            space = SpaceCategory.MEDIUM,
            nativeStatus = "Native to India",
            matureHeightMeters = "10–14 m",
            canopyShape = "Dense evergreen dome",
            waterNeeds = "Moderate during dry summers",
            rootBehavior = "Steady taproot; good for avenues and plazas",
            growthRate = "Slow to moderate",
            maintenanceNote = "Excellent year-round cooling canopy; fragrant small blossoms.",
            imageRes = R.drawable.img_tree_neem
        ),
        TreeSpecies(
            id = "neem",
            commonName = "Neem",
            localName = "नीम",
            scientificName = "Azadirachta indica",
            countryCode = "IN",
            space = SpaceCategory.LARGE,
            nativeStatus = "Native to Indian subcontinent",
            matureHeightMeters = "12–18 m",
            canopyShape = "Wide dense shade canopy",
            waterNeeds = "Very low once established",
            rootBehavior = "Deep & wide; requires generous unpaved soil area",
            growthRate = "Fast",
            maintenanceNote = "Hardy urban shade anchor; protect young saplings from grazing during year 1.",
            imageRes = R.drawable.img_tree_neem
        ),
        TreeSpecies(
            id = "arjun",
            commonName = "Arjun",
            localName = "अर्जुन",
            scientificName = "Terminalia arjuna",
            countryCode = "IN",
            space = SpaceCategory.LARGE,
            nativeStatus = "Native to India",
            matureHeightMeters = "15–22 m",
            canopyShape = "Broad stately spreading crown",
            waterNeeds = "Moderate; prefers deep soil",
            rootBehavior = "Strong buttressing roots; plant well away from walls",
            growthRate = "Moderate",
            maintenanceNote = "Thrives near parks, water edges, and wide boulevards.",
            imageRes = R.drawable.img_tree_neem
        ),
        TreeSpecies(
            id = "jamun",
            commonName = "Jamun",
            localName = "जामुन",
            scientificName = "Syzygium cumini",
            countryCode = "IN",
            space = SpaceCategory.LARGE,
            nativeStatus = "Native to India",
            matureHeightMeters = "14–20 m",
            canopyShape = "Thick evergreen cooling canopy",
            waterNeeds = "Moderate; loves monsoon moisture",
            rootBehavior = "Extensive root system; best in parks and schoolyards",
            growthRate = "Moderate",
            maintenanceNote = "Supports urban birds and provides dense shade; avoid directly over fragile roofs.",
            imageRes = R.drawable.img_hero_canopy
        )
    )

    val learningGuides: List<LearningGuide> = listOf(
        LearningGuide(
            id = "urban_forestry",
            title = "Why Shade Gaps Matter",
            category = "Urban Forestry",
            readTimeMinutes = 4,
            summary = "Understand how prioritizing shade at bus stops, schools, and vendor zones protects the most heat-exposed people first.",
            keyPoints = listOf(
                "Exposure matters most: places serving children, older adults, patients, and street vendors are prioritized first.",
                "Separate need from readiness: lack of water does not lower environmental priority—it informs your planting plan.",
                "Right tree, right place: match mature canopy and root spread to the unpaved space available."
            )
        ),
        LearningGuide(
            id = "monsoon_care",
            title = "First-Year Sapling Care",
            category = "Tree Care",
            readTimeMinutes = 3,
            summary = "Most planted saplings fail in their first dry season without watering schedules, mulch rings, and community caretakers.",
            keyPoints = listOf(
                "Keep a shallow mulch ring clear of the bark to retain soil moisture.",
                "Water deeply rather than sprinkling lightly, adjusted to local rainfall and species needs.",
                "Log every watering and inspection in the tree's digital passport to track survival honestly."
            )
        ),
        LearningGuide(
            id = "privacy_reporting",
            title = "Responsible Field Reporting",
            category = "Community",
            readTimeMinutes = 2,
            summary = "Submit useful, accurate environmental reports while respecting public privacy and local regulations.",
            keyPoints = listOf(
                "Avoid photographing faces, minors, or vehicle number plates.",
                "Always confirm underground utilities and municipal permission before digging.",
                "Keep drafts saved locally when offline and publish only when back on a reliable connection."
            )
        )
    )
}
