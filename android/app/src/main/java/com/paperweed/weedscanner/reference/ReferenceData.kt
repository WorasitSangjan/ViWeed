package com.paperweed.weedscanner.reference

import android.content.Context
import android.util.Log
import com.paperweed.weedscanner.guidance.*
import com.paperweed.weedscanner.ui.parseGuidanceSummaries

/**
 * The one place the app reads its reference files (shared/reference-data, packaged as app assets).
 * Each file is read and checked once per app start and then kept in memory.
 *
 *  product_references.json  herbicide products and label rules        -> productCatalog()
 *  vineyard_scenarios.json  vineyard checks (vine age, stage, harvest) -> scenarioCatalog()
 *  herbicide_rules.json     herbicide matrix: categories, thresholds   -> herbicideMatrix()
 *  guidance_summaries.json  short bullet versions of long texts        -> guidanceSummaries()
 *
 * A file that is missing or fails its checks is logged; the app then shows that part as unavailable
 * (the herbicide matrix is required by detection, so it throws instead).
 */
internal object ReferenceData {
    private const val Tag = "ReferenceData"

    private val products = Cached("product_references.json", ::parseProductReferenceCatalog)
    private val scenarios = Cached("vineyard_scenarios.json", ::parseVineyardScenarios)
    private val matrix = Cached("herbicide_rules.json", ::HerbicideMatrix)
    private val summaries = Cached("guidance_summaries.json", ::parseGuidanceSummaries)

    fun productCatalog(context: Context): ProductReferenceCatalog? = products.get(context).getOrNull()

    fun scenarioCatalog(context: Context): VineyardScenarioCatalog? = scenarios.get(context).getOrNull()

    fun herbicideMatrix(context: Context): HerbicideMatrix = matrix.get(context).getOrThrow()

    /** Empty when the file cannot be read: screens then show the full saved sentences. */
    fun guidanceSummaries(context: Context): Map<String, List<String>> = summaries.get(context).getOrDefault(emptyMap())

    private class Cached<T>(private val file: String, private val parse: (String) -> T) {
        @Volatile private var loaded: Result<T>? = null

        fun get(context: Context): Result<T> = loaded ?: synchronized(this) {
            loaded ?: runCatching {
                context.applicationContext.assets.open(file).bufferedReader().use { parse(it.readText()) }
            }.onFailure { Log.e(Tag, "Reference file $file could not be used", it) }.also { loaded = it }
        }
    }
}
