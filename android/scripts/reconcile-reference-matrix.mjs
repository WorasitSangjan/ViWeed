import fs from 'node:fs';
import { fileURLToPath } from 'node:url';

if (process.argv[2] !== '--confirm-label-review') {
  console.error('Review the exact labels first. Usage: node scripts/reconcile-reference-matrix.mjs --confirm-label-review');
  process.exit(1);
}
const assets = fileURLToPath(new URL('../../shared/reference-data/', import.meta.url));
const catalog = JSON.parse(fs.readFileSync(`${assets}product_references.json`, 'utf8'));
const matrix = JSON.parse(fs.readFileSync(`${assets}herbicide_rules.json`, 'utf8'));
const byIngredient = new Map();
for (const product of catalog.products) {
  if (!product.activeIngredientKey) throw new Error(`Missing ingredient key: ${product.id}`);
  const entries = byIngredient.get(product.activeIngredientKey) ?? [];
  entries.push(product);
  byIngredient.set(product.activeIngredientKey, entries);
}
const sourceKeys = matrix.activeIngredientMatrix.map(entry => entry.activeIngredient);
if (new Set(sourceKeys).size !== sourceKeys.length || sourceKeys.length !== byIngredient.size ||
    sourceKeys.some(key => !byIngredient.has(key))) throw new Error('Incomplete or mismatched ingredient coverage');

catalog.ingredientCoverage = sourceKeys.map(key => ({
  activeIngredient: key,
  productIds: byIngredient.get(key).map(product => product.id),
}));
matrix.activeIngredientMatrix = matrix.activeIngredientMatrix.map(entry => {
  const products = byIngredient.get(entry.activeIngredient);
  const uses = products.flatMap(product => product.uses);
  return {
    ...entry,
    exampleProduct: products.map(product => product.name).join(' / '),
    weedUseCase: [...new Set(products.map(product => product.weedGroup))].join(' / '),
    timing: [...new Set(uses.map(use => use.purpose))].join(' / '),
    keyNotes: [...new Set(uses.flatMap(use => use.applicationNotes.map(note => note.text)))].join(' '),
    restrictionsSafetyFlags: [...new Set(uses.flatMap(use => use.scenarioRules.map(rule => rule.message)))].join(' '),
    databaseStatus: 'Exact label reference only; current container and local registration remain unverified. Not approval, a rate or a treatment trigger.',
    primarySources: 'Reviewed EPA product-label snapshots; see product_references.json for scoped rules and evidence sections',
    sourceUrls: products.map(product => product.labelUrl),
    productReferenceIds: products.map(product => product.id),
  };
});
fs.writeFileSync(`${assets}herbicide_rules.json`, `${JSON.stringify(matrix, null, 2)}\n`);
fs.writeFileSync(`${assets}product_references.json`, `${JSON.stringify(catalog, null, 2)}\n`);
console.log(`Reconciled ${sourceKeys.length} ingredient entries. Seal the catalog and run tests before release.`);
