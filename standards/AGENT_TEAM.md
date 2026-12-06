# Agent team and operating model

Version 1.0 (6 Dec 2026). This file says who does what, what runs without asking, and how the team keeps time and tokens down. It applies to every Claude Code session on a Freetia repo.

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
| **Confirm** (owner says yes each time) | `git push`, `git tag`, `gh pr create/merge`, `gh release`, uploading to Play/Amazon, rolling out, replying publicly to a user, changing a standard's rule | `ask` rules + this table |
| **Never** | force-push, `reset --hard` on shared branches, reading or printing keystores/signing passwords, adding a default playlist to `store`, analytics/ads SDKs, dismissing a reviewer finding without the owner | `deny` rules, hooks, gate |

## 3. Lanes: route every request to the cheapest lane that is safe
| Lane | Examples | Flow | Done when |
|---|---|---|---|
| **L0 Docs** | README, store notes, claude-history, plan | edit, then commit | committed |
| **L1 Change** | bug fix, copy tweak, small feature | implement → edit-guard fixes → `quality-gate.ps1 -Fast` → (UI) `tv-smoke.ps1` keys for the touched screen | fast gate green; smoke green for UI |
| **L2 Feature** | new screen, multi-layer feature | tech lead plans; independent parts go to `android-engineer` agents **in parallel worktrees**; tech lead integrates → L1 checks | as L1, plus tests for new logic |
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

## 5. Definition of done (every change)
- [ ] Fast gate green (report the line `Gate PASSED (n checks)`)
- [ ] edit-guard findings fixed or justified
- [ ] UI change: smoke run on the touched screen with no focus loss; final screenshot checked
- [ ] High-risk path: `code-security-reviewer` PASS
- [ ] Committed locally with a why-message. Pushing is a separate, confirmed step.

## 6. Changing this model
This file is a standard (see README). Edit it and bump the version in the same change. A change to an autonomy level needs the owner's explicit approval in the conversation.
