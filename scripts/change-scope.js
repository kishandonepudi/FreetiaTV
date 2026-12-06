#!/usr/bin/env node
// Decides which reviewers a change needs and fingerprints the gated inputs (standards/AGENT_TEAM.md §4).
// Zero-token routing: /release-gate calls this instead of asking every reviewer to read every file, and
// .claude/hooks/apk-gate.js requires it to re-derive the required reviewers, so a checkpoint can't skip one.
//
// CLI:  node scripts/change-scope.js [--base <git-ref>]
//   --base defaults to the newest commit in .claude/checkpoints/ledger.jsonl (written by passing gates) that HEAD
//   contains; with none, or --base "", every gated file counts as changed (full review).
// Prints JSON: { base, files, reviewers: {brand-ux:[...], code-security:[...], performance:[...]}, tvQa, skipped,
//               fingerprint }
const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { execFileSync } = require('child_process');

const ROOT = process.env.CLAUDE_PROJECT_DIR || path.resolve(__dirname, '..');
// Everything that can change what a release build contains or how the gate judges it.
const GATED = [
  'app/src', 'app/schemas', 'app/build.gradle.kts', 'app/proguard-rules.pro', 'build.gradle.kts', 'settings.gradle.kts',
  'gradle.properties', 'gradle', 'gradlew', 'gradlew.bat', 'standards', 'scripts',
  '.claude/hooks', '.claude/settings.json', '.claude/skills/release-gate', '.claude/agents',
];
const isGated = (f) => GATED.some((g) => f === g || f.startsWith(g + '/'));
const GRADLE_APP = 'app/build.gradle.kts';
// Lines release-manager may change after a passing gate without invalidating it. Only exact literal lines: anything
// else on a version line (code, a second statement) counts as a real change.
const VERSION_LINE = /^[ \t]*versionCode[ \t]*=[ \t]*\d+[ \t]*$|^[ \t]*versionName[ \t]*=[ \t]*"[0-9A-Za-z.\-]+"[ \t]*$/gm;
const SHA = /^[0-9a-f]{40}$/;
const LEDGER = path.join(ROOT, '.claude', 'checkpoints', 'ledger.jsonl');

const norm = (p) => p.replace(/\\/g, '/');
const normalizeText = (file, text) => {
  const t = text.replace(/\r\n/g, '\n');
  return norm(file) === GRADLE_APP ? t.replace(VERSION_LINE, '') : t;
};

function git(args) {
  return execFileSync('git', args, { cwd: ROOT, encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore'] });
}

function walk(rel, out) {
  const abs = path.join(ROOT, rel);
  if (!fs.existsSync(abs)) return;
  const st = fs.statSync(abs);
  if (st.isDirectory()) {
    for (const e of fs.readdirSync(abs).sort()) if (e !== 'build' && e !== '.gradle') walk(path.join(rel, e), out);
  } else out.push(norm(rel));
}

/** Content hash of every gated input, ignoring line endings and version lines in app/build.gradle.kts. */
function fingerprint() {
  const files = [];
  GATED.forEach((g) => walk(g, files));
  const h = crypto.createHash('sha256');
  for (const f of files) {
    h.update(f + '\0');
    h.update(normalizeText(f, fs.readFileSync(path.join(ROOT, f), 'latin1')) + '\0');
  }
  return h.digest('hex');
}

function readCheckpoint() {
  const p = path.join(ROOT, '.claude', 'checkpoints', 'release-gate.json');
  if (!fs.existsSync(p)) return null;
  return JSON.parse(fs.readFileSync(p, 'utf8').replace(/^﻿/, ''));
}

/** Commits recorded by earlier passing gates (append-only; written by /release-gate). */
function ledgerCommits() {
  if (!fs.existsSync(LEDGER)) return new Set();
  return new Set(fs.readFileSync(LEDGER, 'utf8').split('\n').filter(Boolean).map((l) => {
    try { return JSON.parse(l).commit; } catch (e) { return null; }
  }).filter(Boolean));
}

/**
 * Why a base can't be trusted, or null when it can. A base must be a full SHA, an ancestor of HEAD, and a commit an
 * earlier passing gate recorded: otherwise a checkpoint could pick a base that hides changes from review.
 */
function baseProblem(base) {
  if (base === null) return null;
  if (typeof base !== 'string' || !SHA.test(base)) return 'base is not a full commit SHA';
  try {
    execFileSync('git', ['merge-base', '--is-ancestor', base, 'HEAD'], { cwd: ROOT, stdio: 'ignore' });
  } catch (e) {
    return 'base is not an ancestor of HEAD';
  }
  if (!ledgerCommits().has(base)) return 'base was not recorded by a passing gate (.claude/checkpoints/ledger.jsonl)';
  return null;
}

/** Files changed since base, committed or not, untracked and git-ignored ones included. null base = full review. */
function changedFiles(base) {
  if (!base) {
    const all = [];
    GATED.forEach((g) => walk(g, all));
    return all;
  }
  const problem = baseProblem(base);
  if (problem) throw new Error(problem);
  const set = new Set();
  const addAll = (out) => out.split('\n').filter(Boolean).forEach((f) => set.add(norm(f)));
  addAll(git(['diff', '--name-only', base, '--']));
  addAll(git(['ls-files', '--others', '--exclude-standard']));
  // Ignored files inside gated paths are fingerprinted, so they must be classified too.
  git(['ls-files', '--others', '--ignored', '--exclude-standard', '--', ...GATED]).split('\n').filter(Boolean)
    .map(norm).filter((f) => !/(^|\/)(build|\.gradle)\//.test(f)).forEach((f) => set.add(f));
  return [...set].sort();
}

function gradleVersionOnly(base) {
  if (!base) return false;
  try {
    const before = git(['show', `${base}:${GRADLE_APP}`]);
    const now = fs.readFileSync(path.join(ROOT, GRADLE_APP), 'latin1');
    return normalizeText(GRADLE_APP, before) === normalizeText(GRADLE_APP, now);
  } catch (e) {
    return false;
  }
}

const KT = 'app/src/main/kotlin/com/freetia/tv/';
const PERF_KT = /^(ui|playback|work|data\/(parser|sync|epg|repository|database)|core\/(cache|util|input))\//;

/** Maps each changed file to the reviewers that own it. Pure apart from the gradle version-only check. */
function classify(files, base) {
  const reviewers = { 'brand-ux': [], 'code-security': [], performance: [] };
  const skipped = [];
  let tvQa = false;
  const add = (r, f) => reviewers[r].push(f);
  for (const f of files) {
    let owned = false;
    const own = (r) => { add(r, f); owned = true; };
    if (f.startsWith(KT)) {
      const sub = f.slice(KT.length);
      own('code-security');
      if (PERF_KT.test(sub)) own('performance');
      if (sub.startsWith('ui/')) { own('brand-ux'); tvQa = true; }
    } else if (f.startsWith('app/src/main/res/')) {
      own('brand-ux');
      if (/\/(xml|raw)\//.test(f)) own('code-security');
      if (/\/(layout|drawable|values)[^/]*\//.test(f)) tvQa = true;
    } else if (f === 'app/src/main/AndroidManifest.xml') {
      own('code-security');
    } else if (f.startsWith('app/src/test/') || f.startsWith('app/src/androidTest/')) {
      own('code-security');
    } else if (f.startsWith('app/src/')) {
      own('code-security');
    } else if (f === GRADLE_APP) {
      if (!gradleVersionOnly(base)) { own('code-security'); own('performance'); }
    } else if (['app/proguard-rules.pro', 'build.gradle.kts', 'settings.gradle.kts', 'gradle.properties',
      'gradle/libs.versions.toml'].includes(f)) {
      own('code-security');
      if (f !== 'settings.gradle.kts') own('performance');
    } else if (/^fastlane\/metadata\/.*\/(title|short_description|full_description)\.txt$/.test(f) ||
      /^store\/.*LISTING.*\.md$/.test(f) || f.startsWith('store/assets/') || f.startsWith('docs/')) {
      own('brand-ux');
    }
    // Fail closed: any other gated input (gate scripts, hooks, wrapper, standards, reviewer prompts) gets a security
    // review, because a weakened check is a security regression.
    if (!owned && isGated(f)) own('code-security');
    if (!owned) skipped.push(f);
  }
  return { reviewers, tvQa, skipped };
}

function scope(base) {
  const files = changedFiles(base);
  return { base: base || null, files, ...classify(files, base), fingerprint: fingerprint() };
}

module.exports = { fingerprint, changedFiles, classify, scope, readCheckpoint, baseProblem, LEDGER };

if (require.main === module) {
  const i = process.argv.indexOf('--base');
  let base = i > 0 ? process.argv[i + 1] : undefined;
  if (base === '') base = null;
  if (base === undefined) {
    // Newest commit an earlier passing gate recorded and HEAD still contains; none means a full review.
    const known = [...ledgerCommits()].reverse();
    base = known.find((c) => baseProblem(c) === null) || null;
  }
  process.stdout.write(JSON.stringify(scope(base), null, 2) + '\n');
}
