import fs from 'node:fs';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';

if (process.argv[2] !== '--confirm-label-review') {
  console.error('Run only after reviewing the exact labels, sources and scenario tests. Usage: node scripts/seal-reviewed-product-catalog.mjs --confirm-label-review');
  process.exit(1);
}
const path = fileURLToPath(new URL('../../shared/reference-data/product_references.json', import.meta.url));
const catalog = JSON.parse(fs.readFileSync(path, 'utf8'));
function canonical(value) {
  if (Array.isArray(value)) return `[${value.map(canonical).join(',')}]`;
  if (value && typeof value === 'object') {
    return `{${Object.keys(value).sort().map(key => `${JSON.stringify(key)}:${canonical(value[key])}`).join(',')}}`;
  }
  return JSON.stringify(value);
}
function seal(value, key) {
  delete value[key];
  value[key] = crypto.createHash('sha256').update(canonical(value)).digest('hex');
}
for (const product of catalog.products) {
  for (const use of product.uses) seal(use, 'reviewedDataSha256');
  seal(product, 'reviewedProductSha256');
}
seal(catalog, 'reviewedCatalogSha256');
fs.writeFileSync(path, `${JSON.stringify(catalog, null, 2)}\n`);
console.log('Review fingerprints updated. These are edit-detection checksums, not proof of label correctness or authorization. Run all catalog and scenario tests before release.');
