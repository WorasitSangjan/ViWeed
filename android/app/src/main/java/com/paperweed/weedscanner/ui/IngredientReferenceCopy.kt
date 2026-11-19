package com.paperweed.weedscanner.ui

import com.paperweed.weedscanner.reference.*
import com.paperweed.weedscanner.reference.ProductReference

internal val ProductReference.ingredientHeading: String
    get() = activeIngredientKey.ifBlank { ingredient }.replaceFirstChar { it.uppercaseChar() }

// Exact reviewed presentation equivalents only. New or changed source text is never stripped.
internal fun ingredientReferenceText(source: String): String = ingredientReferenceCopy[source] ?: source

private val ingredientReferenceCopy = mapOf(
    // Formulation lines in Details and sources: the catalog names brands and product codes; the app shows none.
    "V-10137 1 EC master reference; emulsifiable concentrate, 0.97 lb active ingredient / gal" to
        "Master-label reference; emulsifiable concentrate, 0.97 lb active ingredient / gal",
    "AIM EW master reference, 1.9 lb active ingredient / gal" to
        "Master-label reference, 1.9 lb active ingredient / gal",
    "MON 301108 master snapshot, 4.8 lb glyphosate acid equivalent / gal" to
        "Master-label snapshot, 4.8 lb glyphosate acid equivalent / gal",
    "Soluble concentrate, 3.0 lb paraquat cation / gal; not Gramoxone SL 2.0" to
        "Soluble concentrate, 3.0 lb paraquat cation / gal; not the 2.0 lb formulation",
    "Valor master-label dry-granule reference; not Chateau EZ liquid" to
        "Master-label dry-granule reference; not a liquid formulation",
    "Water-soluble granule; not the Matrix FNV formulation" to
        "Water-soluble granule; not other rimsulfuron formulations",
    "Water-dispersible granule parent-label reference; Mission distributor label not verified" to
        "Water-dispersible granule parent-label reference; distributor labels not verified",
    // Label-review warnings: one plain action each; the full reasoning stays in the catalog.
    "The grape use in this federal master was not found in the compared marketed-product specimen. This summary is not permission to apply: the exact container label must include the grape use. Another product sharing this registration is not a substitute." to
        "Check that your container's label lists grapes. A sold product under this registration may not include the grape use.",
    "The compared marketed-product specimen has no grape-use directions, although the federal master includes them. This grape reference cannot establish permission for your container. Confirm a current label specifically covering vineyard use before relying on these conditions." to
        "Check that your container's label lists grapes. A sold product under this registration may not include the grape use.",
    "California acceptance of the exact label revision needs confirmation. The compared newer specimen was listed as pending California; a federal label or an older accepted revision does not establish acceptance of a newer one." to
        "In California, check that this label version is accepted there before use.",
    "A current matching marketed-product specimen was not located in this comparison. This historical reference is not verified for your product. Confirm the current container, registration and grape directions; absence from the search does not mean the ingredient is prohibited." to
        "This 2014 label may not match products sold now. Check your container's registration and grape directions.",
    "Match Liberty 280 SL and this label revision to the container; do not substitute a Rely, Liberty ULTRA or other glufosinate label." to
        "Confirm the exact product and label revision on your container. Do not substitute another brand, formulation or glufosinate label.",
    "Confirm the exact Select Max container directions, grass species, additives and application history. A shared master registration does not make every clethodim brand interchangeable." to
        "Confirm the exact container directions, grass species, additives and application history. A shared master registration does not make every clethodim brand interchangeable.",
    "Confirm the exact Select Max container directions, grass species and additives. This nonbearing section requires at least 14 days between applications and no more than 4 applications per acre per year; annual quantity limits also apply. Shared registration does not make brands interchangeable." to
        "Confirm the exact container directions, grass species and additives. This nonbearing section requires at least 14 days between applications and no more than 4 applications per acre per year; annual quantity limits also apply. Shared registration does not make brands interchangeable.",
    "Prevent spray contact with desirable fruit, green stems, leaves and blooms. Confirm listed broadleaf species, coverage, application history and the actual Shark EW container label." to
        "Prevent spray contact with desirable fruit, green stems, leaves and blooms. Confirm listed broadleaf species, coverage, application history and the actual container label.",
    "This is the EPA 524-659 snapshot. The EPA listing records subsequent registration transfers; verify the actual container registration and current directions rather than carrying this snapshot across products." to
        "The reference registration has subsequent transfers. Verify the actual container registration and current directions rather than carrying this snapshot across products.",
    "This is the Valor master snapshot for EPA 59639-99, which lists Chateau SW as an alternate brand. Confirm the actual Chateau SW container directions; do not substitute a liquid formulation." to
        "This reference uses a federal master label. Confirm the actual container directions and brand identity; do not substitute a liquid formulation.",
    "This reference is the ISK parent label, not confirmation of a Mission distributor container, its registration or its directions. Verify the exact product before considering use." to
        "This is a parent-label reference, not confirmation of a distributor product, its registration or its directions. Verify the exact product before considering use.",
    "High-hazard contact-herbicide reference for directed grape applications only. The separate California dormant aerial use is not assessed here. The formulation and safety requirements must not be borrowed from the old SL 2.0 matrix entry." to
        "High-hazard contact-herbicide reference for directed grape applications only. The separate California dormant aerial use is not assessed here. Do not transfer formulation or safety requirements from a different concentration or product.",
    "Established-vine banded soil reference, not permission for immediate treatment of detected weeds. Check the regional timing, activation and application-history requirements. This Karmex XP snapshot does not establish current Karmex DF registration or directions." to
        "Established-vine banded soil reference, not permission for immediate treatment of detected weeds. Check the regional timing, activation and application-history requirements. This historical snapshot does not establish current registration or directions for another product.",
)
