#!/usr/bin/env node
// Lists remote release branches and the ones past the retention limit (standards/AGENT_TEAM.md §7 R3).
// Read-only: it prints names and never pushes. /tester-release runs the deletion itself, as a `git push`, which needs
// the owner's yes.
//
// CLI:  node scripts/release-branches.js [--keep 10]
// Prints JSON: { keep, branches: [newest first], prune: [names to delete], command }
const { execFileSync } = require('child_process');
const path = require('path');

const ROOT = process.env.CLAUDE_PROJECT_DIR || path.resolve(__dirname, '..');
const NAME = /^release\/v(\d+)\.(\d+)\.(\d+)-b(\d+)$/;

const i = process.argv.indexOf('--keep');
const keep = i > 0 ? Number(process.argv[i + 1]) : 10;
if (!Number.isInteger(keep) || keep < 1) throw new Error('--keep must be a positive integer');

const out = execFileSync('git', ['ls-remote', '--heads', 'origin', 'release/*'], { cwd: ROOT, encoding: 'utf8' });
const branches = out.split('\n').filter(Boolean)
  .map((l) => l.split('\t')[1].replace('refs/heads/', ''))
  .map((name) => ({ name, m: name.match(NAME) }))
  .filter((b) => b.m)
  // The build number (versionCode) only ever increases, so it orders releases exactly.
  .sort((a, b) => Number(b.m[4]) - Number(a.m[4]))
  .map((b) => b.name);

const prune = branches.slice(keep);
process.stdout.write(JSON.stringify({
  keep, branches, prune, command: prune.length ? `git push origin --delete ${prune.join(' ')}` : null,
}, null, 2) + '\n');
