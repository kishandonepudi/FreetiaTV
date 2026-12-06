---
name: release-gate
description: Run the Freetia release gate (standards/RELEASE_GATE.md) - deterministic checks, then only the reviewer agents the change needs (scripts/change-scope.js), in parallel - and write the checkpoint that unlocks release APK/AAB builds. Use before building any release APK/AAB, opening a PR to main, or tagging; also when the user asks to "check everything" or "run the gate".
---

# Release gate

Follow `standards/RELEASE_GATE.md`. Keep it cheap: route, don't fan out (`standards/AGENT_TEAM.md` §4).

1. **Scope.** Run `node scripts/change-scope.js`. Keep:
   - `base`
   - `files`
   - `reviewers` (the file list for each reviewer)
   - `tvQa`
   - `fingerprint`

   The base is the newest commit in `.claude/checkpoints/ledger.jsonl`, so reviews cover only what's new. With an empty ledger, the first run is a full review. If the user asks for a full review, pass `--base` with an empty value (`--base ""`) so every file under `app/src` counts.
2. **Deterministic checks.** Run `powershell -ExecutionPolicy Bypass -File scripts/quality-gate.ps1`. Add `-Fast` only if the user asked for a quick pass. On failure, fix the cause and rerun. Don't continue while it's red.
3. **Reviews, in parallel, in one message.** Start an Agent call only for each reviewer with a non-empty file list:
   - `brand-ux-reviewer`
   - `code-security-reviewer`
   - `performance-reviewer`
   - `tv-qa-tester`, if `tvQa` is true. Give it the changed `ui/` files and the screens they render.

   Each brief is only:
   - the base commit
   - that reviewer's file list
   - a one-line summary of the change

   Don't paste diffs or standards; the agents read them themselves. A reviewer with no files is recorded as `N/A` and isn't started.
4. **Resolve.**
   - For every FAIL finding, verify it against the code, then fix it.
   - Rerun step 2 (`-Fast` is enough unless Gradle or the manifest changed), then only the reviewers whose files you touched.
   - Ask the user before dismissing any finding.
5. **Checkpoint.** When everything passes, rerun `node scripts/change-scope.js --base <same base>` to get the final `fingerprint`, then write `.claude/checkpoints/release-gate.json`:
   ```json
   {"time": "<ISO-8601>", "mode": "full|fast", "commit": "<git rev-parse HEAD>", "base": "<base or null>",
    "fingerprint": "<from change-scope>", "script": "<pass/checks from build/quality-gate.json>",
    "reviews": {"brand-ux": "PASS|N/A", "code-security": "PASS|N/A", "performance": "PASS|N/A"},
    "c12": "PASS|N/A: <tv-qa summary>", "changeSet": ["..."]}
   ```
   Then append one line, `{"commit": "<same commit>", "fingerprint": "<same>", "time": "<same>"}`, to `.claude/checkpoints/ledger.jsonl`. The next gate uses it as `base`. Both writes ask the user for permission; that prompt is the human sign-off on the gate.

   The `apk-gate` hook:
   - rejects a `base` that isn't a full SHA, isn't an ancestor of HEAD, or isn't in the ledger
   - re-derives the required reviewers from `base`, so `N/A` on a needed reviewer is rejected
   - rejects the checkpoint once any gated file's content changes (a version-only bump is fine)
6. **Report:**
   - a short C1–C12 table
   - which reviewers ran and which were N/A
   - anything that needs a human: a real-device check, the trademark search, or a Play policy re-check
