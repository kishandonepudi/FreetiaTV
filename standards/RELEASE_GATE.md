# Release gate and checkpoints

Version 1.1 (6 Dec 2026). No APK or AAB leaves a developer machine or CI unless every checkpoint below passes. 1.1 adds scoped and incremental reviews, content-hash checkpoints, edit-time checks and the automated D-pad smoke run (see AGENT_TEAM.md §4).

## When to run it
| Event | What runs |
|---|---|
| Every edit (Claude Code) | `.claude/hooks/edit-guard.js`, automatically |
| Every change you're about to hand back (AI agents included) | `scripts/quality-gate.ps1 -Fast`; UI changes also run `scripts/tv-smoke.ps1`; high-risk paths also run `code-security-reviewer` |
| Before any release APK or AAB, PR to `main`, or tag | `/release-gate` in Claude Code |
| CI on every push | `scripts/quality-gate.sh` |

## Checkpoints
| ID | Checkpoint | Checked by |
|---|---|---|
| C1 | Debug build compiles for `foss` and `store` | script |
| C2 | Unit tests pass | script |
| C3 | Lint reports 0 errors | script |
| C4 | `store` flavor has no default playlist URL | script |
| C5 | Brand assets present; adaptive icon uses the brand background and foreground; in-app header uses `ic_brand_mark` | script, then `brand-ux-reviewer` |
| C6 | No secrets, keystores or URL logging in source | edit-guard, script (grep), then `code-security-reviewer` |
| C7 | Manifest: `allowBackup=false`; exported components justified; no new permissions without a reason | edit-guard, script, then `code-security-reviewer` |
| C8 | Brand kit checklist B1–B8 | `brand-ux-reviewer` |
| C9 | Engineering checklist E1–E8 and security checklist S1–S12 | `code-security-reviewer` |
| C10 | Memory rules M1–M9 and performance targets not regressed | `performance-reviewer` |
| C11 | Release build (R8) compiles; release APK < 15 MB | script (full mode) |
| C12 | D-pad pass on the TV emulator for UI changes | `tv-qa-tester` via `scripts/tv-smoke.ps1` |

## Agentic workflow (what `/release-gate` does)
1. **Scope.** `node scripts/change-scope.js` lists the files changed since the last passing checkpoint (`base`) and maps each one to the reviewers that own it. With no checkpoint, everything under `app/src` counts as changed.
2. **Script.** Run `scripts/quality-gate.ps1` (C1–C7, C11). Stop on failure and fix it first.
3. **Reviews.** Start only the reviewers with files, **in parallel**, plus `tv-qa-tester` when `tvQa` is true. Each returns `PASS` or `FAIL` with findings tied to checkpoint IDs. A reviewer with no files is recorded as `N/A`.
4. **Fixes.** Any `FAIL`: fix it, rerun the script and the affected reviewers. Never mark a finding "won't fix" without the owner's approval.
5. **Checkpoint.** All pass: write `.claude/checkpoints/release-gate.json` with:
   - `time`, `commit`, `base`
   - `fingerprint` (from change-scope)
   - the script results and the reviewer verdicts
6. **Hook.** The `apk-gate` hook allows release builds only while:
   - the fingerprint still matches the gated inputs (app/src, Gradle files, standards and scripts; versionCode/versionName lines are ignored)
   - every reviewer that change-scope requires for `base` recorded `PASS`

## Escalation
- A failing checkpoint that you believe is wrong: change the standard in the same PR, explain why, and get the owner's approval.
- A high-severity security finding: stop. No release until it's fixed, whatever the deadline.
