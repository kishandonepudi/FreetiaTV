# Agent team and operating model

Version 1.1 (6 Dec 2026). This file says who does what, what runs without asking, how releases ship and how the team keeps time and tokens down. It's the team's bible: it applies to every Claude Code session and every agent on a Freetia repo.

1.1 adds §7, the release policy (a plan and a branch for every version, the in-app version stamp and store updates), and §8, the token protocol every agent follows.

## 1. Org chart
The **main session is the tech lead**. It plans, implements small changes itself, delegates the rest and talks to the owner. Every other role is a subagent in `.claude/agents/`.

| Role | Agent | Model | Edits code? | Owns | Runs when |
|---|---|---|---|---|---|
| Tech lead | main session | session model | yes | plan, implementation, integration, commits | always |
| Engineer | `android-engineer` | sonnet | yes, in a worktree | one self-contained feature or fix | a change splits into independent parts (§3, L2) |
| Brand/UX | `brand-ux-reviewer` | sonnet | no | BRAND_KIT B1–B8, C5, C8 | change-scope lists it (§4) |
| Code/security | `code-security-reviewer` | opus | no | E1–E8, S1–S12, C6, C7, C9 | change-scope lists it; immediately for high-risk paths (§3) |
| Performance | `performance-reviewer` | sonnet | no | M1–M9, perf targets, C10 | change-scope lists it |
| TV QA | `tv-qa-tester` | sonnet | no | C12 D-pad pass on `Television_4K` | change-scope says `tvQa: true` |
| Release | `release-manager` | sonnet | version + changelog only | version bump, changelog, signed AAB, upload plan | `/tester-release` |
| Support | `support-triage` | haiku | no | triage of tester/user reports, reply drafts | `/support` |

Opus goes only where a miss is expensive (security). Pattern-matching work runs on sonnet and the most routine work on haiku.

## 2. Autonomy: what needs the owner
| Level | Actions | Enforced by |
|---|---|---|
| **Auto** (no prompt) | read, search, edit project files; debug/test/lint Gradle tasks; the quality gate and smoke scripts; `adb`/emulator; local git (status, diff, log, add, commit, branch, switch, stash); web search and docs | `.claude/settings.json` `allow` |
| **Gated** (auto once the gate passes) | release/bundle Gradle tasks | `.claude/hooks/apk-gate.js` |
| **Confirm** (owner says yes each time) | `git push`, `git tag`, `gh pr create/merge`, `gh release`, uploading to Play/Amazon, rolling out, replying publicly to a user, changing a standard's rule; editing the gate machinery (`.claude/hooks`, `.claude/settings.json`, `.claude/skills/release-gate`, `.claude/agents`, `scripts/`) or writing a gate checkpoint | `ask` rules + this table |
| **Never** | force-push, `reset --hard` on shared branches, reading or printing keystores/signing passwords, adding a default playlist to `store`, analytics/ads SDKs, dismissing a reviewer finding without the owner | `deny` rules, hooks, gate |

## 3. Lanes: route every request to the cheapest lane that is safe
| Lane | Examples | Flow | Done when |
|---|---|---|---|
| **L0 Docs** | README, store notes, claude-history, plan | edit, then commit | committed |
| **L1 Change** | bug fix, copy tweak, small feature | implement → edit-guard fixes → `quality-gate.ps1 -Fast` → (UI) `tv-smoke.ps1` keys for the touched screen | fast gate green; smoke green for UI |
| **L2 Feature** | new screen, multi-layer feature | tech lead plans; split into **at most 2** independent parts for `android-engineer` agents in parallel worktrees (one agent if the parts share files or the whole change is under ~300 lines); tech lead integrates → L1 checks | as L1, plus tests for new logic |
| **L3 Release** | "ship it", "send to testers" | `/tester-release` = `/release-gate` → `release-manager` → owner confirms → upload | build live on Closed testing - Alpha |
| **Support** | tester email, Play review, crash report | `/support` → triage → L1/L2 fix or reply draft | reply drafted, fix lane chosen |

**High-risk paths run `code-security-reviewer` at hand-back in L1/L2**, not only at release:
- `core/security`, `core/safety`, `data/secure`, `data/parser`
- `data/backup`, `receiver/`, `AndroidManifest.xml`, `res/xml/`
- Gradle dependency changes

Everything else is reviewed once per release batch by `/release-gate`.

## 4. Time and token rules
1. **Route, don't fan out.** `node scripts/change-scope.js` lists the reviewers each changed file needs. A reviewer with no files isn't started, and the checkpoint records it as `N/A`. The `apk-gate` hook re-derives the list, so a needed review can't be skipped.
2. **Incremental gates.** Reviews cover only the files changed since the last passing checkpoint (`base`). They don't re-review the whole app.
3. **Content-hash staleness.** The checkpoint stores a fingerprint of the gated inputs. These don't invalidate it:
   - touching a file without changing it
   - a version-only bump in `app/build.gradle.kts`

   Any real edit does.
4. **Catch early, for free.** `.claude/hooks/edit-guard.js` flags `!!`, `GlobalScope`, raw colours, tiny text, URL/PIN logging, hard-coded secrets, new exported components and provider names the moment a file is written.
5. **Text before pixels.** `scripts/tv-smoke.ps1` reports the focused element after each key press as text. Screenshots are taken only for the final state of a changed screen, or when focus is lost.
6. **Brief like a peer, once.** Give subagents:
   - the file list from change-scope
   - a one-line summary
   - only the standards sections they need

   Never paste file contents into a prompt; agents read files themselves.
7. **Don't repeat work.**
   - Don't re-read a file you just edited.
   - Run the fast gate once at hand-back, not after every edit.
   - Use `Grep`/`Read` directly when you know the target. Use `Explore` only for real sweeps.
8. **Lean context.** CLAUDE.md holds only rules and routing. The architecture map lives in `plan/ARCHITECTURE.md` and is read on demand.
9. **Gradle stays warm.** Build cache is on. Never run `clean` unless a build is provably poisoned.
10. **Few, large splits.** Every `android-engineer` agent starts cold: it reads the architecture and standards files and warms Gradle in its own worktree. Splitting a feature into more agents multiplies that fixed cost. Use one agent by default, two only when the parts are truly independent and each is substantial, and never more than two without the owner's yes.

## 5. Definition of done (every change)
- [ ] Fast gate green (report the line `Gate PASSED (n checks)`)
- [ ] edit-guard findings fixed or justified
- [ ] UI change: smoke run on the touched screen with no focus loss; final screenshot checked
- [ ] High-risk path: `code-security-reviewer` PASS
- [ ] Committed locally with a why-message. Pushing is a separate, confirmed step.

## 6. Changing this model
This file is a standard (see README). Edit it and bump the version in the same change. A change to an autonomy level needs the owner's explicit approval in the conversation.

## 7. Release policy (owner decision, 6 Dec 2026)
Every tester or store release follows all of these. `/tester-release` and `release-manager` do the work.

| # | Rule | Detail |
|---|---|---|
| R1 | **Version scheme** | `versionName` is MAJOR.MINOR.PATCH and `versionCode` is the build number: +1 every release, never reused. The release is named `v<versionName>-b<versionCode>`, e.g. `v1.0.4-b5`. |
| R2 | **Release plan for every version** | `plan/releases/v<name>-b<code>.md`, copied from `plan/releases/TEMPLATE.md`. It holds the scope (commits), risk, test plan, rollout, rollback and post-release checks. It's written before the build and updated with the results after it. |
| R3 | **One branch per release** | `release/v<name>-b<code>` is cut from `main`. The version bump, changelog and plan are committed there, and the AAB is built from it. After the owner confirms the upload: tag `v<name>` on the branch, push the branch and tag, then fast-forward `main`. Hotfixes branch from the release branch and get a new build number. **Retention:** on every release, delete remote release branches older than the newest 10, listed by `node scripts/release-branches.js`. The deletion is a confirmed `git push --delete`. Tags (`v<name>`) are never deleted, so every old version stays reachable. |
| R4 | **Visible build number** | Every screen except full-screen video shows a faint `v<name> (<code>)` in the bottom-right corner (`ui/components/VersionStamp.kt`, BRAND_KIT §7). Support asks users to read it out (SUPPORT_PLAYBOOK §4). |
| R5 | **Store updates reach devices** | The store flavor checks Google Play's in-app update API when the app opens or resumes, and every 30 min while it's open. When a newer build is live, it shows an "Update available" dialog (`ui/system/AppUpdateHost.kt`). **Update now** runs Play's immediate update, which installs and restarts the app; if Play allows only a flexible update, it downloads in the background, then an "Update ready" dialog asks before **Restart now** installs it. **Later** snoozes that version until the next app start. Both dialogs wait during full-screen video and appear as soon as the viewer leaves the player, so pressing OK for the overlay can never start an update by accident. Devices with Play auto-update on also update by themselves. |
| R6 | **What updates can't do** | Play doesn't let an app install itself silently, so the dialog plus Play auto-update is the most that's allowed. The dialog appears only once Play serves the new build to that device: after review, and to testers on the track. Fire TV (Amazon) and foss builds skip the check, because Amazon updates through its own Appstore. |
| R7 | **Rollout** | Closed testing - Alpha first. Promote only after 48 h with no crash or ANR regressions in Android vitals and no T3/T6 support items for the new build. |
| R8 | **Disk hygiene** | Every release starts with `scripts/cleanup.ps1`. It deletes Claude scratch and temp files untouched for 8 h (minimum 2), session transcripts older than 7 days, smoke and build logs, and `dist/` artifacts older than the last 2 versions. Code, plans and compacted history are already in git. It never touches Claude memory, Gradle caches, signing files or anything git tracks. Use `-WhatIf` to preview and `-Deep` to also drop `app/build` (about 1 GB). |

## 8. Token protocol (every agent, every message)
Each agent's definition carries these rules, so no agent has to read this file to follow them.
1. **Read narrow.**
   - Start from `git diff <base> -- <file>`, then read only around the hunks.
   - Read standards by section, never whole.
   - Never read a file just to quote it back.
2. **Search before reading.** Use Grep with a tight pattern and `head_limit`, then Read with `offset`/`limit`.
3. **Pixels last.**
   - Work from text: focus reports, UI dumps, logs.
   - Screenshots are 960×540 by default; open only the ones that decide a verdict, and no more than 3.
4. **Brief tight** (from the tech lead to agents):
   - the goal in one line
   - the file list
   - the base commit
   - the exact reply shape

   No pasted code, diffs or standards; the agent reads them itself.
5. **Reply tight** (from agents back to the tech lead):
   - use the agent's fixed reply shape, with no preamble and no restating the brief
   - one line per finding, as `file:line — problem — fix`
   - PASS replies have no findings section
6. **Don't repeat work.**
   - One agent per job.
   - Batch independent agents in one message.
   - Continue a finished agent with SendMessage rather than starting a new one.
   - Never re-run a check whose inputs haven't changed.
7. **Deterministic first.** If a script, hook or grep can answer the question (change-scope, quality-gate, edit-guard, tv-smoke), use it instead of an LLM call.
8. **Right-size the model.** Use the model column in §1. Never raise a model for convenience.
