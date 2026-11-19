package com.paperweed.weedscanner.guidance

import com.paperweed.weedscanner.reference.*
import org.json.JSONObject

enum class VineAge(val label: String) {
    FirstYear("First year"),
    TwoYears("2 years"),
    ThreeYears("3 years"),
    FourYears("4 years"),
    FiveOrMore("5 years or older"),
    Mixed("Mixed ages"),
    Unknown("Not sure"),
}

enum class VineGrowthStage(val label: String) {
    BeforeBudbreak("Dormant / Before budbreak"),
    BudbreakToFlowering("Budbreak to flowering"),
    FloweringToFruitSet("Flowering to fruit set"),
    FruitDevelopment("Fruit development / Before harvest"),
    AfterHarvest("After harvest"),
    Unknown("Not sure"),
}

enum class HarvestExpectation(val label: String) {
    Yes("Yes"),
    No("No"),
    Unknown("Not sure"),
}

// The locations the catalog's state rules and sources were reviewed for, plus the two cases outside them.
// Stored as the same country and region text the free-text fields used, so older answers still read.
enum class VineyardLocation(val label: String, val country: String, val region: String) {
    California("California", "United States", "California"),
    Idaho("Idaho", "United States", "Idaho"),
    Michigan("Michigan", "United States", "Michigan"),
    NewYork("New York", "United States", "New York"),
    Oregon("Oregon", "United States", "Oregon"),
    Pennsylvania("Pennsylvania", "United States", "Pennsylvania"),
    Washington("Washington", "United States", "Washington"),
    AnotherUsState("Another US state", "United States", "Another US state"),
    OutsideUs("Outside the US", "Outside the US", "");

    companion object {
        fun from(country: String, region: String): VineyardLocation? = when {
            country.isBlank() -> null
            !isUnitedStates(country) -> OutsideUs
            else -> when (usStateCode(region)) {
                "CA" -> California
                "ID" -> Idaho
                "MI" -> Michigan
                "NY" -> NewYork
                "OR" -> Oregon
                "PA" -> Pennsylvania
                "WA" -> Washington
                else -> AnotherUsState
            }
        }
    }
}

enum class SoilType(val label: String) {
    Sandy("Sandy (sand, loamy sand or sandy loam)"),
    Stony("Stony or gravelly (about a fifth or more stones)"),
    LoamOrClay("Loam or clay"),
    Unknown("Not sure"),
}

enum class VineSleeve(val label: String) {
    Yes("Yes"),
    No("No"),
    Unknown("Not sure"),
}

enum class GrapeType(val label: String) {
    Wine("Wine"),
    Raisin("Raisin"),
    Table("Table"),
    Juice("Juice"),
    Unknown("Skip"),
}

enum class WeedHeight(val label: String) {
    Under3("Under 3 in"),
    ThreeToSix("3 to 6 in"),
    Over6("Over 6 in"),
    Unknown("Skip"),
}

// The four newer answers are optional and default to Unknown, so a record saved before they existed still reads back.
data class GrowerContext(
    val vineAge: VineAge,
    val vineStage: VineGrowthStage,
    val harvest: HarvestExpectation,
    val answeredAtMillis: Long,
    val guidanceVersion: Int = 1,
    val vineyardCountry: String = "",
    val vineyardRegion: String = "",
    val soil: SoilType = SoilType.Unknown,
    val sleeve: VineSleeve = VineSleeve.Unknown,
    val grapeType: GrapeType = GrapeType.Unknown,
    val weedHeight: WeedHeight = WeedHeight.Unknown,
)

internal fun GrowerContext?.toStoredGrowerContext(): String {
    if (this == null) return ""
    return JSONObject()
        .put("schemaVersion", 1)
        .put("vineAge", vineAge.name)
        .put("vineStage", vineStage.name)
        .put("harvest", harvest.name)
        .put("answeredAtMillis", answeredAtMillis)
        .put("guidanceVersion", guidanceVersion)
        .put("vineyardCountry", vineyardCountry.trim())
        .put("vineyardRegion", vineyardRegion.trim())
        .put("soil", soil.name)
        .put("sleeve", sleeve.name)
        .put("grapeType", grapeType.name)
        .put("weedHeight", weedHeight.name)
        .toString()
}

internal fun String.fromStoredGrowerContext(): GrowerContext? = runCatching {
    val json = JSONObject(this)
    require(json.getInt("schemaVersion") == 1)
    val timestamp = json.getLong("answeredAtMillis")
    require(timestamp > 0L)
    GrowerContext(
        vineAge = VineAge.valueOf(json.getString("vineAge")),
        vineStage = VineGrowthStage.valueOf(json.getString("vineStage")),
        harvest = HarvestExpectation.valueOf(json.getString("harvest")),
        answeredAtMillis = timestamp,
        guidanceVersion = json.getInt("guidanceVersion"),
        vineyardCountry = (json.opt("vineyardCountry") as? String)?.trim().orEmpty(),
        vineyardRegion = (json.opt("vineyardRegion") as? String)?.trim().orEmpty(),
        soil = json.optEnum("soil", SoilType.Unknown),
        sleeve = json.optEnum("sleeve", VineSleeve.Unknown),
        grapeType = json.optEnum("grapeType", GrapeType.Unknown),
        weedHeight = json.optEnum("weedHeight", WeedHeight.Unknown),
    )
}.getOrNull()

// Older saved records have none of the newer keys; an unrecognized value is treated as unanswered.
private inline fun <reified E : Enum<E>> JSONObject.optEnum(key: String, default: E): E {
    val name = opt(key) as? String ?: return default
    return enumValues<E>().firstOrNull { it.name == name } ?: default
}
