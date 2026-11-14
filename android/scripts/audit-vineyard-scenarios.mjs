import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const path = fileURLToPath(new URL('../../shared/reference-data/vineyard_scenarios.json', import.meta.url));
const data = JSON.parse(readFileSync(path, 'utf8'));
const canonical = value => Array.isArray(value) ? `[${value.map(canonical).join(',')}]`
  : value && typeof value === 'object' ? `{${Object.keys(value).sort().map(k => `${JSON.stringify(k)}:${canonical(value[k])}`).join(',')}}`
  : JSON.stringify(value);
const fingerprint = value => {
  const { reviewedCatalogSha256, ...reviewed } = value;
  return createHash('sha256').update(canonical(reviewed)).digest('hex');
};
assert.equal(data.schemaVersion, 1);
assert.equal(data.rules.length, 30);
const sourceIds = new Set(data.sources.map(s => s.id));
assert.equal(sourceIds.size, data.sources.length);
for (const rule of [...data.rules, ...data.unresolvedFacts]) {
  assert.ok(rule.text.trim() && rule.sourceIds.length > 0);
  assert.ok(rule.sourceIds.every(id => sourceIds.has(id)));
}
const topics = ['Age', 'Stage', 'Harvest', 'Weed', 'Location'];
const observed = new Set();
let combinations = 0;
for (const age of data.inputChoices.VineAge) for (const stage of data.inputChoices.VineStage)
  for (const harvest of data.inputChoices.Harvest) for (const profile of data.inputChoices.WeedProfile)
    for (const [Country, Region] of [['US','CA'], ['US','ID'], ['US','MI'], ['US','NY'], ['US','OR'], ['US','PA'], ['US','WA'], ['US','Unknown'],
      ['US','OutsideScope'], ['Missing','Unknown'], ['Other','Unknown']]) {
      const facts = { VineAge:age, VineStage:stage, Harvest:harvest, WeedProfile:profile, Country, Region };
      for (const topic of topics) {
        const matches = data.rules.filter(r => r.topic === topic && Object.entries(r.whenAll)
          .every(([field, values]) => values.includes(facts[field])));
        const highest = Math.max(...matches.map(r => r.priority));
        const selected = matches.filter(r => r.priority === highest);
        assert.equal(selected.length, 1, `Scenario gap/ambiguity: ${JSON.stringify(facts)}/${topic}`);
        observed.add(selected[0].id);
      }
      combinations++;
    }
assert.equal(observed.size, data.rules.length, 'Every rule must be reachable');
if (process.argv.includes('--seal-reviewed-data')) {
  data.reviewedCatalogSha256 = fingerprint(data);
  writeFileSync(path, JSON.stringify(data, null, 2) + '\n');
} else {
  assert.equal(data.reviewedCatalogSha256, fingerprint(data), 'Reviewed source-data fingerprint mismatch');
}
console.log(`${data.rules.length} sourced rules; ${data.sources.length} sources; ${combinations} normalized combinations; no gaps or ambiguous choices.`);
