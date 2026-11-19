import fs from 'node:fs';
import crypto from 'node:crypto';
import assert from 'node:assert/strict';
import test from 'node:test';

const read = path => JSON.parse(fs.readFileSync(new URL(`../${path}`, import.meta.url), 'utf8'));
const catalog = read('../shared/reference-data/product_references.json');
const matrix = read('../shared/reference-data/herbicide_rules.json');
const archive = read('docs/archive/herbicide_rules_v18.json');
const canonical = value => Array.isArray(value) ? `[${value.map(canonical).join(',')}]` :
  value && typeof value === 'object' ? `{${Object.keys(value).sort().map(key => `${JSON.stringify(key)}:${canonical(value[key])}`).join(',')}}` : JSON.stringify(value);
const fingerprint = (value, key) => {
  const copy = {...value};
  delete copy[key];
  return crypto.createHash('sha256').update(canonical(copy)).digest('hex');
};

test('all original ingredients except the deliberately removed diuron have sourced references', () => {
  const everOriginal = archive.activeIngredientMatrix.map(entry => entry.activeIngredient).sort();
  assert.equal(everOriginal.length, 19);
  // Diuron was removed in database version 21: its only EPA label is a 2011 snapshot.
  const original = everOriginal.filter(key => key !== 'diuron');
  assert.deepEqual(catalog.ingredientCoverage.map(entry => entry.activeIngredient).sort(), original);
  assert.deepEqual(matrix.activeIngredientMatrix.map(entry => entry.activeIngredient).sort(), original);
  assert.equal(catalog.products.length, 18);
  assert.equal(catalog.products.flatMap(product => product.uses).length, 19);
  assert.equal(new Set(catalog.products.map(product => product.epaRegistration)).size, 18);
});

test('nested review checksums and exact EPA label identities match', () => {
  assert.equal(catalog.reviewedCatalogSha256, fingerprint(catalog, 'reviewedCatalogSha256'));
  for (const product of catalog.products) {
    assert.equal(product.reviewedProductSha256, fingerprint(product, 'reviewedProductSha256'));
    const url = new URL(product.labelUrl);
    assert.equal(url.hostname, 'www3.epa.gov');
    const match = url.pathname.match(/\/(\d+)-(\d+)-(\d{8})\.pdf$/);
    assert.ok(match);
    assert.equal(`${Number(match[1])}-${Number(match[2])}`, product.epaRegistration);
    assert.equal(match[3], product.labelAcceptedOn.replaceAll('-', ''));
    for (const use of product.uses) {
      assert.equal(use.reviewedDataSha256, fingerprint(use, 'reviewedDataSha256'));
      assert.ok(use.scenarioRules.length > 0 && use.applicationNotes.length > 0);
      assert.ok(use.scenarioRules.every(rule => rule.sourceSection && ['Check', 'Conflict', 'Review'].includes(rule.effect)));
    }
  }
});

test('marketed-label gaps require review and retain the federal reference for traceability', () => {
  for (const key of ['glufosinate', '2,4-D', 'oryzalin']) {
    const product = catalog.products.find(product => product.activeIngredientKey === key);
    assert.ok(product.uses.some(use => use.scenarioRules.some(rule => rule.field === 'Always' && rule.effect === 'Review')), key);
    assert.ok(product.labelUrl.startsWith('https://www3.epa.gov/'));
  }
  const glyphosate = catalog.products.find(product => product.activeIngredientKey === 'glyphosate');
  assert.ok(glyphosate.uses[0].scenarioRules.some(rule => rule.effect === 'Review' && rule.values.join() === 'CA'));
  const rules = catalog.products.flatMap(product => product.uses.flatMap(use => use.scenarioRules));
  assert.equal(rules.length, 102);
  assert.ok(rules.find(rule => rule.id === 'application-history').message.includes('14 days'));
  assert.ok(rules.find(rule => rule.id === 'prowl-preemergence').message.includes('30 days'));
  assert.ok(rules.find(rule => rule.id === 'flazasulfuron-soil').message.includes('90 days'));
});

test('matrix entries use the same product identities and sources as detailed rules', () => {
  for (const entry of matrix.activeIngredientMatrix) {
    const products = catalog.products.filter(product => product.activeIngredientKey === entry.activeIngredient);
    assert.ok(products.length);
    assert.deepEqual(entry.productReferenceIds, products.map(product => product.id));
    assert.deepEqual(entry.sourceUrls, products.map(product => product.labelUrl));
    assert.ok(entry.restrictionsSafetyFlags.includes(products[0].uses[0].scenarioRules[0].message));
  }
  assert.equal(matrix.version, 22);
  assert.equal(read('../shared/reference-data/guidance_summaries.json').sourceDatabaseVersion, matrix.version);
});

test('historical source is preserved and narrow/restricted uses do not become general candidates', () => {
  const bytes = fs.readFileSync(new URL('../docs/archive/herbicide_rules_v18.json', import.meta.url));
  assert.equal(crypto.createHash('sha256').update(bytes).digest('hex'), 'd36d66cca6e25d0df1dcd46f716ba2dbecb4def4c0ddb90a316d11f0d9e1341b');
  assert.deepEqual(matrix.rules, archive.rules.map(rule => rule.candidateActiveIngredients ?
    { ...rule, candidateActiveIngredients: rule.candidateActiveIngredients.filter(key => key !== 'diuron') } : rule));
  // Version 22 rewrote the cover texts with sources (docs/REFERENCE_REVIEW_20261116.md); the numbers and tiers stay.
  for (const key of ['metric', 'lowMaximumPercent', 'highMinimumPercent']) {
    assert.equal(matrix.coverageThresholds[key], archive.coverageThresholds[key], key);
  }
  assert.deepEqual(Object.keys(matrix.coverageThresholds.tierExplanations).sort(),
    Object.keys(archive.coverageThresholds.tierExplanations).sort());
  assert.ok(!matrix.rules.find(rule => rule.id === 'dicot').candidateActiveIngredients.includes('2,4-D'));
  for (const ingredient of ['clethodim', 'paraquat', 'oryzalin', 'simazine']) {
    assert.equal(catalog.products.find(product => product.activeIngredientKey === ingredient).uses[0].preharvestDays, null);
  }
});

test('approved label-rate blocks are complete, consistent with the numeric intervals, and exclude held-out rows', () => {
  const withRates = catalog.products.flatMap(product => product.uses.map(use => ({ product, use }))).filter(entry => entry.use.labelRates);
  assert.equal(withRates.length, 18);
  assert.ok(!withRates.some(entry => entry.product.activeIngredientKey === '2,4-D'), '2,4-D rates are held out of this release');
  assert.ok(!withRates.some(entry => entry.product.activeIngredientKey === 'diuron'), 'diuron is not an approved row');
  const keys = ['rateText', 'ingredientUnit', 'ingredientMinPerAcre', 'ingredientMaxPerAcre', 'ingredientBasis', 'rateNote', 'limitsText',
    'harvestText', 'entryText', 'patchAllowed', 'patchNote', 'source', 'crossChecks'];
  for (const { product, use } of withRates) {
    const rates = use.labelRates;
    assert.deepEqual(Object.keys(rates).sort(), [...keys].sort(), product.id);
    assert.ok(['lb ai', 'lb ae', 'lb cation'].includes(rates.ingredientUnit));
    assert.ok(['Label', 'Calculated'].includes(rates.ingredientBasis));
    const max = Number(rates.ingredientMaxPerAcre);
    assert.ok(max > 0, product.id);
    if (rates.ingredientMinPerAcre !== null) assert.ok(Number(rates.ingredientMinPerAcre) > 0 && Number(rates.ingredientMinPerAcre) <= max, product.id);
    if (use.preharvestDays !== null) assert.ok(rates.harvestText.startsWith(`${use.preharvestDays} days`), product.id);
    else assert.ok(!/^\d+ days/.test(rates.harvestText), product.id);
    if (use.restrictedEntryHours !== null) assert.ok(rates.entryText.startsWith(`${use.restrictedEntryHours} hours`), product.id);
    assert.ok(rates.patchAllowed || rates.patchNote, product.id);
    assert.ok(/^PDF pp? /.test(rates.source), product.id);
    assert.ok(Array.isArray(rates.crossChecks) && rates.crossChecks.every(source => typeof source === 'string' && source.length > 0), product.id);
  }
  const indaziflam = withRates.find(entry => entry.product.activeIngredientKey === 'indaziflam');
  assert.equal(indaziflam.use.labelRates.patchAllowed, false);
});
