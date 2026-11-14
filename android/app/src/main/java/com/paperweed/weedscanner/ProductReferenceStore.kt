package com.paperweed.weedscanner

import android.content.Context
import java.net.URI
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject

internal class ProductReferenceStore(context: Context) {
    val catalog: ProductReferenceCatalog? = runCatching {
        context.assets.open("product_references.json").bufferedReader().use { parseProductReferenceCatalog(it.readText()) }
    }.getOrNull()
}

internal fun parseProductReferenceCatalog(text: String): ProductReferenceCatalog {
    val json = JSONObject(text)
    require(json.getInt("schemaVersion") == 2)
    require(json.getString("reviewedCatalogSha256") == reviewedCatalogFingerprint(json)) { "Catalog review fingerprint mismatch" }
    val reviewed = LocalDate.parse(json.getString("reviewedOn"))
    val reviewAfter = LocalDate.parse(json.getString("reviewAfter"))
    require(ChronoUnit.DAYS.between(reviewed, reviewAfter) in 1..90)
    val ids = mutableSetOf<String>()
    val registrations = mutableSetOf<String>()
    val targets = json.getJSONArray("targetStates").stringSet()
    require(targets.isNotEmpty() && targets.all { usStateCode(it) == it })
    val items = json.getJSONArray("products")
    require(items.length() > 0)
    val products = (0 until items.length()).map { index ->
        val item = items.getJSONObject(index)
        require(item.getString("reviewedProductSha256") == reviewedProductFingerprint(item)) { "Product review fingerprint mismatch: $index" }
        val id = item.requiredText("id")
        val registration = item.requiredText("epaRegistration")
        require(ids.add(id) && registrations.add(registration))
        require(registration.matches(Regex("[0-9]+-[0-9]+(-[0-9]+)?")))
        val accepted = LocalDate.parse(item.getString("labelAcceptedOn"))
        require(!accepted.isAfter(reviewed))
        val labelUrl = item.sourceUrl("labelUrl")
        val labelFile = URI(labelUrl).path.substringAfterLast('/')
        val identity = Regex("([0-9]+)-([0-9]+)-([0-9]{8})\\.pdf").matchEntire(labelFile)
            ?: error("An exact EPA label document is required.")
        require(URI(labelUrl).host == "www3.epa.gov")
        require(registration == "${identity.groupValues[1].toInt()}-${identity.groupValues[2].toInt()}")
        require(accepted.toString().replace("-", "") == identity.groupValues[3])
        val usesJson = item.getJSONArray("uses")
        val useTypes = mutableSetOf<ReferenceUse>()
        val group = ReferenceWeedGroup.valueOf(item.getString("weedGroup"))
        require(usesJson.length() > 0)
        val uses = (0 until usesJson.length()).map { useIndex ->
            val use = usesJson.getJSONObject(useIndex)
            val type = ReferenceUse.valueOf(use.getString("type"))
            require(useTypes.add(type))
            require(use.getString("reviewedDataSha256") == reviewedUseFingerprint(use)) { "Use review fingerprint mismatch: $id/$type" }
            val statesJson = use.getJSONArray("labelStates")
            val states = (0 until statesJson.length()).map { statesJson.getString(it) }.toSet()
            require(states.all { usStateCode(it) == it })
            val minimum = use.nullableInt("minimumEstablishedYears")
            val phi = use.nullableInt("preharvestDays")
            val ruleIds = mutableSetOf<String>()
            val rulesJson = use.getJSONArray("scenarioRules")
            require(rulesJson.length() > 0)
            val rules = (0 until rulesJson.length()).map { ruleIndex ->
                val rule = rulesJson.getJSONObject(ruleIndex)
                val ruleId = rule.requiredText("id")
                require(ruleIds.add(ruleId))
                val fieldName = rule.requiredText("field")
                val field = if (fieldName == "Always") null else ScenarioField.valueOf(fieldName)
                val operator = ScenarioOperator.valueOf(rule.requiredText("operator"))
                val values = rule.getJSONArray("values").stringSet()
                val allowed = when (field) {
                    null -> emptySet()
                    ScenarioField.VineAge -> VineAge.entries.map { it.name }.toSet()
                    ScenarioField.VineStage -> VineGrowthStage.entries.map { it.name }.toSet()
                    ScenarioField.Harvest -> HarvestExpectation.entries.map { it.name }.toSet()
                    ScenarioField.State -> values.filter { it == "Unknown" || usStateCode(it) == it }.toSet()
                    ScenarioField.Soil -> SoilType.entries.map { it.name }.toSet()
                    ScenarioField.Sleeve -> VineSleeve.entries.map { it.name }.toSet() + "NotApplicable"
                    ScenarioField.GrapeType -> GrapeType.entries.map { it.name }.toSet()
                    ScenarioField.WeedHeight -> WeedHeight.entries.map { it.name }.toSet()
                }
                require(if (field == null) values.isEmpty() && operator == ScenarioOperator.In
                    else values.isNotEmpty() && allowed.containsAll(values))
                ProductScenarioRule(ruleId, field, operator, values, ScenarioEffect.valueOf(rule.requiredText("effect")),
                    rule.requiredText("message"), rule.requiredText("sourceSection"))
            }
            val notes = use.getJSONArray("applicationNotes")
            require(notes.length() > 0)
            ProductUseReference(type, use.requiredText("title"), use.requiredText("labelSection"), minimum, phi, states,
                ReferencePurpose.valueOf(use.requiredText("purpose")), rules,
                (0 until notes.length()).map { noteIndex -> notes.getJSONObject(noteIndex).let { note ->
                    LabelUseNote(note.requiredText("text"), note.requiredText("sourceSection"))
                } }, use.nullableInt("restrictedEntryHours"),
                if (use.has("labelRates") && !use.isNull("labelRates")) parseLabelRates(use.getJSONObject("labelRates")) else null)
        }
        ProductReference(id, item.requiredText("name"), registration, item.requiredText("ingredient"),
            item.requiredText("formulation"), group, accepted, labelUrl,
            item.sourceUrl("productUrl"), LabelCurrency.valueOf(item.getString("currency")), uses,
            item.requiredText("activeIngredientKey"),
            if (item.has("unregisteredStates")) item.getJSONArray("unregisteredStates").stringSet().also { unregistered ->
                require(unregistered.all { it in targets }) { "An unregistered state must be one the catalog covers" }
            } else emptySet())
    }
    val coverage = json.getJSONArray("ingredientCoverage")
    val coveredIngredients = mutableSetOf<String>()
    val coveredProducts = mutableSetOf<String>()
    require(coverage.length() > 0)
    for (index in 0 until coverage.length()) {
        val entry = coverage.getJSONObject(index)
        val ingredient = entry.requiredText("activeIngredient")
        require(coveredIngredients.add(ingredient))
        val productIds = entry.getJSONArray("productIds").stringSet()
        require(productIds.isNotEmpty())
        productIds.forEach { productId ->
            require(coveredProducts.add(productId))
            require(products.singleOrNull { it.id == productId }?.activeIngredientKey == ingredient)
        }
    }
    require(coveredProducts == products.map { it.id }.toSet())
    return ProductReferenceCatalog(json.requiredText("version"), reviewed, reviewAfter, products, targets)
}

private fun parseLabelRates(json: JSONObject): LabelRates {
    fun amount(key: String): Double? {
        if (!json.has(key) || json.isNull(key)) return null
        val value = (json.get(key) as? String)?.toDoubleOrNull() ?: error("Label rate amount must be a decimal string: $key")
        require(value.isFinite() && value > 0.0)
        return value
    }
    val min = amount("ingredientMinPerAcre")
    val max = amount("ingredientMaxPerAcre") ?: error("Missing maximum ingredient amount")
    require(min == null || min <= max)
    val patchAllowed = json.get("patchAllowed") as? Boolean ?: error("patchAllowed must be true or false")
    val patchNote = if (json.isNull("patchNote")) null else json.requiredText("patchNote")
    require(patchAllowed || patchNote != null) { "A use without a weed-patch amount must say why." }
    return LabelRates(json.requiredText("rateText"), json.requiredText("ingredientUnit"), min, max,
        IngredientBasis.valueOf(json.requiredText("ingredientBasis")),
        if (json.isNull("rateNote")) null else json.requiredText("rateNote"),
        json.requiredText("limitsText"), json.requiredText("harvestText"), json.requiredText("entryText"),
        patchAllowed, patchNote, json.requiredText("source"),
        json.getJSONArray("crossChecks").let { checks -> (0 until checks.length()).map { checks.getString(it).also { require(it.isNotBlank()) } } })
}

private fun JSONObject.requiredText(key: String): String = (get(key) as? String)
    ?.also { require(it.isNotBlank()) } ?: error("Missing text: $key")

private fun JSONObject.nullableInt(key: String): Int? {
    require(has(key))
    if (isNull(key)) return null
    val value = get(key)
    require(value is Int && value >= 0)
    return value
}

private fun JSONObject.sourceUrl(key: String): String = requiredText(key).also {
    val uri = URI(it)
    require(uri.scheme == "https" && uri.host in setOf("www3.epa.gov", "www.syngenta-us.com", "nufarm.com",
        "agriculture.basf.us", "www.cropscience.bayer.us", "www.valent.com", "ag.fmc.com",
        "www.upl-ltd.com", "www.corteva.us", "www.adama.com", "www.iskbc.com"))
    require(uri.userInfo == null)
}

private fun JSONArray.stringSet(): Set<String> = (0 until length()).map { index ->
    (get(index) as? String)?.also { require(it.isNotBlank()) } ?: error("Expected a string")
}.also { require(it.distinct().size == it.size) }.toSet()

// Review fingerprint detects unreviewed edits; it is not a signature or label verification.
internal fun reviewedUseFingerprint(use: JSONObject): String {
    val copy = JSONObject(use.toString()).apply { remove("reviewedDataSha256") }
    return referenceFingerprint(copy)
}

internal fun reviewedProductFingerprint(product: JSONObject): String {
    val copy = JSONObject(product.toString()).apply { remove("reviewedProductSha256") }
    return referenceFingerprint(copy)
}

internal fun reviewedCatalogFingerprint(catalog: JSONObject): String {
    val copy = JSONObject(catalog.toString()).apply { remove("reviewedCatalogSha256") }
    return referenceFingerprint(copy)
}

private fun referenceFingerprint(copy: JSONObject): String {
    val canonical = canonicalReferenceJson(copy)
    return MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
}

private fun canonicalReferenceJson(value: Any?): String = when (value) {
    null, JSONObject.NULL -> "null"
    is JSONObject -> value.keys().asSequence().sorted().joinToString(",", "{", "}") {
        "${canonicalReferenceString(it)}:${canonicalReferenceJson(value.get(it))}"
    }
    is JSONArray -> (0 until value.length()).joinToString(",", "[", "]") { canonicalReferenceJson(value.get(it)) }
    is String -> canonicalReferenceString(value)
    is Int, is Long, is Boolean -> value.toString()
    else -> error("Unsupported reference value")
}

// Android quotes forward slashes; JSON.stringify does not. Both encode the same string.
private fun canonicalReferenceString(value: String): String = JSONObject.quote(value).replace("\\/", "/")
