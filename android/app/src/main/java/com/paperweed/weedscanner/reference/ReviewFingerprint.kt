package com.paperweed.weedscanner.reference

import java.security.MessageDigest
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import org.json.JSONArray
import org.json.JSONObject

/*
 * Review fingerprints of the reference files (shared/reference-data). Each reviewed object stores the SHA-256 of its
 * canonical JSON (keys sorted, compact) without the fingerprint field; any later hand edit changes it and the file is
 * refused. Sealed by android/scripts/seal-*.mjs, which uses the same canonical form (JSON.stringify rules).
 * A fingerprint detects edits; it is not proof that the content is correct.
 */

/** SHA-256 of [json] without [fingerprintKey], in the canonical form the seal scripts use. */
internal fun reviewFingerprint(json: JSONObject, fingerprintKey: String): String {
    val copy = JSONObject(json.toString()).apply { remove(fingerprintKey) }
    return MessageDigest.getInstance("SHA-256").digest(canonicalJson(copy).toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
}

/**
 * Checks the header shared by herbicide_rules.json and guidance_summaries.json: schemaVersion 1, review dates at most
 * 90 days apart, who checked it, and the file fingerprint (reviewedFileSha256).
 */
internal fun requireCheckedFileHeader(json: JSONObject, file: String) {
    require(json.optInt("schemaVersion") == 1) { "$file: unsupported schemaVersion" }
    val reviewed = LocalDate.parse(json.getString("reviewedOn"))
    val reviewAfter = LocalDate.parse(json.getString("reviewAfter"))
    require(ChronoUnit.DAYS.between(reviewed, reviewAfter) in 1..90) { "$file: review dates out of range" }
    require(json.optString("reviewedBy").isNotBlank()) { "$file: reviewedBy is required" }
    require(json.getString("reviewedFileSha256") == reviewFingerprint(json, "reviewedFileSha256")) {
        "$file: review fingerprint mismatch (edited after review)"
    }
}

private fun canonicalJson(value: Any?): String = when (value) {
    null, JSONObject.NULL -> "null"
    is JSONObject -> value.keys().asSequence().sorted().joinToString(",", "{", "}") {
        "${canonicalString(it)}:${canonicalJson(value.get(it))}"
    }
    is JSONArray -> (0 until value.length()).joinToString(",", "[", "]") { canonicalJson(value.get(it)) }
    is String -> canonicalString(value)
    is Int, is Long, is Boolean -> value.toString()
    // JSON.stringify writes whole numbers without ".0" and plain decimals as Kotlin does for 0.001 <= |x| < 1e7.
    is Double -> when {
        value == Math.floor(value) && kotlin.math.abs(value) < 1e15 -> value.toLong().toString()
        kotlin.math.abs(value) >= 1e-3 && kotlin.math.abs(value) < 1e7 -> value.toString()
        else -> error("Unsupported reference number $value")
    }
    else -> error("Unsupported reference value")
}

// Android quotes forward slashes; JSON.stringify does not. Both encode the same string.
private fun canonicalString(value: String): String = JSONObject.quote(value).replace("\\/", "/")
