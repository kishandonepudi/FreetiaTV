# Freetia standards

These documents are the rules for every app released under the Freetia brand. They apply to people and to AI coding agents alike. If a rule here conflicts with code, the rule wins: fix the code or change the rule in the same change.

| Document | Read it before you… |
|---|---|
| [BRAND_KIT.md](BRAND_KIT.md) | touch any screen, icon, colour, text style, store asset or copy |
| [ENGINEERING_STANDARDS.md](ENGINEERING_STANDARDS.md) | write or change Kotlin, Gradle, resources or tests |
| [SECURITY_STANDARDS.md](SECURITY_STANDARDS.md) | handle URLs, credentials, storage, network, logging, permissions or exports |
| [RELEASE_GATE.md](RELEASE_GATE.md) | build an APK/AAB, open a PR or tag a release |
| [AGENT_TEAM.md](AGENT_TEAM.md) | start any task: roles, lanes, what's auto-approved, time and token rules |
| [SUPPORT_PLAYBOOK.md](SUPPORT_PLAYBOOK.md) | answer a tester, a review or a crash report |

## How the gate works
1. **Deterministic checks:** `scripts/quality-gate.ps1` (Windows) or `scripts/quality-gate.sh` (CI and Linux/macOS). These run unit tests, lint, the brand asset checks and the security greps.
2. **Agent review:** reviewer agents in `.claude/agents/`:
   - `brand-ux-reviewer`
   - `code-security-reviewer`
   - `performance-reviewer`
   - `tv-qa-tester`

   The `/release-gate` skill runs only the reviewers that `scripts/change-scope.js` selects, in parallel, on what changed since the last gate.
3. **Checkpoint file:** a passing gate writes `.claude/checkpoints/release-gate.json`, which includes a content fingerprint.
4. **Hooks:**
   - `.claude/hooks/apk-gate.js` blocks release and bundle builds unless the fingerprint matches and every required reviewer passed.
   - `.claude/hooks/edit-guard.js` flags brand and security slips on every edit.

CI runs step 1 on every push. Steps 2 and 3 run locally before any release build.

## Changing a standard
Edit the document and bump its "Version" line in the same change. Then rerun the gate, because a stricter rule can make existing code fail.
