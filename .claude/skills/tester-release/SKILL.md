---
name: tester-release
description: Ship the current main to Freetia TV testers end to end - release gate, release-manager (version bump, changelog, signed store AAB), owner confirmation, Play Console upload to Closed testing - Alpha, then commit/tag/push on confirmation. Use when the user says ship, release, send to testers, or publish a new build.
---

# Tester release (lane L3, `standards/AGENT_TEAM.md`)

0. **Cleanup (R8).** Run `powershell -ExecutionPolicy Bypass -File scripts/cleanup.ps1` and report the "Freed … MB" line. It removes:
   - Claude scratch and temp files untouched for 8 hours
   - session transcripts older than 7 days
   - smoke and build logs
   - `dist/` artifacts older than the last 2 versions

   It never touches memory, Gradle caches, signing files or git. Don't run it while a smoke or QA run is in progress.
1. **Gate** (on `main`; release-manager then cuts `release/v<name>-b<code>`, AGENT_TEAM §7).
   - If `.claude/checkpoints/release-gate.json` exists and its `fingerprint` equals `node -e "console.log(require('./scripts/change-scope.js').fingerprint())"`, the gate is still valid. Skip it.
   - Otherwise run the `release-gate` skill. Don't continue until it passes.
2. **Build.** Run the `release-manager` agent. Its brief is "prepare a tester release" plus a one-line summary of what changed. It returns:
   - the version
   - the changelog
   - the AAB path, size and SHA-256
   - an upload plan
3. **Confirm.**
   - Show the user the version, the changelog text and the AAB size and hash.
   - Ask one question: "Upload to Closed testing - Alpha and roll out?"
   - Stop here until they say yes.
4. **Upload** (only after a yes). Use Claude in Chrome and follow the plan:
   - Switch Chrome to the Play account that owns `com.freetia.tv`.
   - Play Console, then Testing, then Closed testing - Alpha, then Create new release.
   - Upload the AAB from `dist/` to the hidden file input.
   - Put the notes inside the `<en-IN>` tags.
   - Save, Review release, then Start rollout. Then Publishing overview, then Send for review if Play asks.

   If any page differs from the plan, or a tool call fails twice, stop and ask.
5. **Record** (only after the upload succeeds and the user confirms each outward step):
   - On `release/v<name>-b<code>`, fill in the Results section of `plan/releases/v<name>-b<code>.md` and commit it.
   - `git tag v<versionName>` on the release branch.
   - `git push origin release/v<name>-b<code> --tags`.
   - `git switch main && git merge --ff-only release/v<name>-b<code> && git push origin main`. If it can't fast-forward, stop and ask.
   - **Branch retention (R3):** run `node scripts/release-branches.js`. If `prune` isn't empty, show the list and run its `command` (`git push origin --delete …`) after the user confirms. Keep every tag.
   - Update the Play release-status memory with the new versionCode.
   - After 48 h, check the R7 promote criteria and update the plan's Results section.
6. **Report:**
   - the version
   - the track and status (in review or live)
   - the tester opt-in link `https://play.google.com/apps/testing/com.freetia.tv`
   - a reminder that production stays locked until 12 testers have been opted in for 14 days
