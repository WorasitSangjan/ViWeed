// Adds the review header fingerprint to herbicide_rules.json and guidance_summaries.json.
// Run only after the files were checked against their cited sources (see android/docs/REFERENCE_REVIEW_*.md).
// The fingerprint detects later edits; it is not proof that the content is correct.
import fs from 'node:fs';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';

if (process.argv[2] !== '--confirm-source-check') {
  console.error('Usage: node scripts/seal-checked-reference-files.mjs --confirm-source-check');
  process.exit(1);
}
function canonical(value) {
  if (Array.isArray(value)) return `[${value.map(canonical).join(',')}]`;
  if (value && typeof value === 'object') {
    return `{${Object.keys(value).sort().map(key => `${JSON.stringify(key)}:${canonical(value[key])}`).join(',')}}`;
  }
  return JSON.stringify(value);
}
for (const name of ['herbicide_rules.json', 'guidance_summaries.json']) {
  const path = fileURLToPath(new URL(`../../shared/reference-data/${name}`, import.meta.url));
  const data = JSON.parse(fs.readFileSync(path, 'utf8'));
  delete data.reviewedFileSha256;
  data.reviewedFileSha256 = crypto.createHash('sha256').update(canonical(data)).digest('hex');
  fs.writeFileSync(path, `${JSON.stringify(data, null, 2)}\n`);
  console.log(`${name}: ${data.reviewedFileSha256}`);
}
