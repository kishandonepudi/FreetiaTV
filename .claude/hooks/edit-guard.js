#!/usr/bin/env node
// PostToolUse hook on Edit|Write|MultiEdit (standards/AGENT_TEAM.md §4): cheap, deterministic checks on the file just
// written, so brand and security slips are fixed at once instead of costing a reviewer round-trip later.
// Advisory: on a hit it returns decision "block" (the reason is fed back to Claude); on any internal error it
// stays silent, because the release gate is the real enforcement point.
const fs = require('fs');
const path = require('path');

const root = process.env.CLAUDE_PROJECT_DIR || path.resolve(__dirname, '..', '..');
// Keep in sync with standards/SECURITY_STANDARDS.md S5 and scripts/quality-gate.*.
const EXPORTED_OK = ['.ui.MainActivity', '.playback.PlaybackService', '.receiver.BootReceiver'];
const PROVIDERS = /\b(iptv-org|tata ?play|airtel ?(xstream|digital)|jio ?(tv|cinema)|hotstar|sony ?liv|zee5|netflix|prime video|yupp ?tv)\b/i;

function lineOf(text, index) {
  return text.slice(0, index).split('\n').length;
}

function scan(rel, text) {
  const hits = [];
  const each = (re, msg) => {
    for (const m of text.matchAll(re)) hits.push(`${rel}:${lineOf(text, m.index)} ${msg}`);
  };
  const isMainKt = rel.startsWith('app/src/main/') && rel.endsWith('.kt');
  if (isMainKt) {
    each(/[\w)\]]!!/g, '[E2] `!!` in app code: use ?:, requireNotNull("why") or redesign');
    each(/\b(GlobalScope|runBlocking)\b/g, '[E2] GlobalScope/runBlocking: use appScope, lifecycleScope or viewModelScope');
    if (!rel.includes('/ui/theme/')) {
      each(/Color\(0x[0-9A-Fa-f]+\)|"#[0-9A-Fa-f]{6,8}"/g, '[B2] raw colour: use a brand token from ui/theme (BRAND_KIT §3)');
    }
    each(/fontSize\s*=\s*[0-9](\.\d+)?\.sp/g, '[B3] text below 10 sp: minimum is 12 sp (10 sp only for badges), BRAND_KIT §4');
    each(/\b(Log\.(?:[dewiv]|wtf)|println|Timber\.\w+)\s*\([^;\n]*\b(url|uri|token|pin|password)\b/gi,
      '[S2] possible URL/token/PIN logging: never log these');
    each(/\bWebView\b/g, '[S9] WebView: not allowed without a security review (SECURITY_STANDARDS S9)');
  }
  if (/\.(kt|kts)$/.test(rel)) {
    each(/\b(password|secret|api[_-]?key|token)\s*=\s*"[^"$]{6,}"/gi, '[S1] hard-coded secret?');
  }
  if (rel === 'app/src/main/AndroidManifest.xml') {
    for (const m of text.matchAll(/<(activity|activity-alias|service|receiver|provider)\b[^>]*>/g)) {
      const tag = m[0];
      if (!/android:exported\s*=\s*"true"/.test(tag)) continue;
      const name = ((tag.match(/android:name\s*=\s*"([^"]+)"/) || [])[1] || '').replace(/^com\.freetia\.tv/, '');
      if (!EXPORTED_OK.includes(name)) {
        hits.push(`${rel}:${lineOf(text, m.index)} [S5] new exported component ${name}: needs a reason and the allowlist in SECURITY_STANDARDS S5 + quality-gate scripts`);
      }
    }
  }
  const userCopy = /^app\/src\/main\/res\/values[^/]*\/strings\.xml$/.test(rel) ||
    /^fastlane\/metadata\/.*\.txt$/.test(rel) || /^store\/.*LISTING.*\.md$/.test(rel);
  if (userCopy) each(new RegExp(PROVIDERS.source, 'gi'), '[B7] provider/brand name in user-facing copy: never name channel providers');
  return hits;
}

let input = '';
process.stdin.on('data', (c) => (input += c));
process.stdin.on('end', () => {
  try {
    const { tool_input: ti } = JSON.parse(input);
    const file = ti && (ti.file_path || ti.path);
    if (!file) return;
    const rel = path.relative(root, path.resolve(file)).replace(/\\/g, '/');
    if (rel.startsWith('..') || !fs.existsSync(file)) return;
    const hits = scan(rel, fs.readFileSync(file, 'utf8'));
    if (hits.length === 0) return;
    process.stdout.write(JSON.stringify({
      decision: 'block',
      reason: `edit-guard found ${hits.length} issue(s); fix them now or say why the rule doesn't apply:\n- ${hits.slice(0, 15).join('\n- ')}`,
    }));
  } catch (e) {
    // Advisory hook: never break the edit flow.
  }
});
