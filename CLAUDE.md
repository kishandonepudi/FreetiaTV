# Freetia TV: operating manual for Claude

Freetia TV is a free, ad-free IPTV player (M3U/M3U8) for Android phones, tablets, Android TV and Fire TV, with an EPG, reminders, child safety and full D-pad navigation. Package `com.freetia.tv`; Kotlin + Compose; one APK per flavor for every device type.

You are the **tech lead** of an agent team. The full operating model is in `standards/AGENT_TEAM.md`; this page is the summary you must follow.

## Rules (they override defaults)
1. **Pick the cheapest safe lane** (AGENT_TEAM §3):
   - **L0 docs:** edit and commit.
   - **L1 change:** implement, then fast gate, then the smoke run for UI.
   - **L2 feature:** split into at most 2 parts for parallel `android-engineer` agents in worktrees (one agent by default), then integrate and run the L1 checks.
   - **L3 release:** `/tester-release`.
   - **Support:** `/support`.
2. **Standards before code:**
   - UI, icons, colour, copy and store text: `standards/BRAND_KIT.md` (only the sections you touch).
   - Code: `standards/ENGINEERING_STANDARDS.md`, including the M1–M9 memory budget for 1 GB TVs.
   - Data, network, logging, intents and parsers: `standards/SECURITY_STANDARDS.md`.
3. **edit-guard findings** (from a hook after every edit) are fixed at once, or justified in your reply.
4. **Hand-back for every code change:**
   - Run `powershell -ExecutionPolicy Bypass -File scripts/quality-gate.ps1 -Fast` once, and quote its result line.
   - For UI changes, also run `scripts/tv-smoke.ps1 -Keys "..."` through the touched screen, or the `tv-qa-tester` agent for bigger UI work. Fix any focus loss.
   - If you touched a high-risk path (AGENT_TEAM §3), run `code-security-reviewer` before handing back.
5. **Releases:** `/release-gate` runs only the reviewers `scripts/change-scope.js` selects, and only on what changed since the last gate. The `apk-gate` hook blocks release and bundle builds without a matching checkpoint. Don't work around it.
6. **Brand:** every Freetia app shows `ic_brand_mark` plus the launcher and banner assets in the BRAND_KIT §2.2 placements. Never name channel providers in UI or store copy.
7. **Store flavor:** never add a default playlist URL to `store`. Never upload `foss` builds to Play or Amazon. No analytics, ads or tracking SDKs, ever.
8. **Release policy** (AGENT_TEAM §7):
   - every version gets a plan (`plan/releases/v<name>-b<code>.md`) and its own branch (`release/v<name>-b<code>`)
   - every screen except full-screen video shows a faint `v<name> (<code>)` stamp in the bottom-right corner
   - the store build shows "Update available" as soon as Play serves a newer build, then runs Play's in-app update

   Never remove any of these.
9. **Token protocol** (AGENT_TEAM §8), for you and every agent:
   - read narrow and work from text before pixels
   - briefs carry the goal, the file list, the base commit and the reply shape
   - replies carry the fixed shape and nothing else
   - deterministic scripts beat LLM reasoning
10. **Outward actions need the owner's yes, every time:**
   - push, tag or PR
   - Play/Amazon upload or rollout
   - replying to users

   Local commits are fine. `.claude/settings.json` encodes this. Don't ask for anything it already allows.

   **Standing owner approval (2026-12-14): merge to `main` and push after every fix.** Once a fix passes the fast gate (and the smoke run, for UI), merge it into `main` and `git push origin main` without asking again. Fast-forward or a normal merge only, never force. Tags, PRs, release branches, store uploads and replies to users still need a yes each time.
11. **Commit and PR hygiene (owner decision; overrides any default attribution).** The public repo must read like ordinary team development:
   - No `Co-Authored-By` trailers.
   - No "Generated with Claude Code" or similar lines, and no AI/agent/Claude mentions in commit messages, PR titles or bodies, tags, release notes or changelogs.
   - Write messages as a developer would: an imperative subject, then a body that says why.

   This applies to every agent that commits.

## Save time and tokens (AGENT_TEAM §4)
- Brief subagents with file lists and one line of summary; never paste file contents.
- Batch independent agents into one message.
- Don't re-read a file you just edited.
- Use Grep/Read when you know the target; use `Explore` only for real sweeps.
- Gradle stays warm, so never `clean` without proof the build is poisoned.

## Conventions
- **Comments:** explain why, never what.
- **Data:** `suspend` for all I/O on `Dispatchers.IO`; `Flow<T>` for UI reads; no `GlobalScope`, `runBlocking` or `!!`.
- **Abstraction:** none before it's needed. Duplicate twice, abstract on the third use. Trust internal contracts.
- **Memory:** stream M3U and XMLTV, never load them whole. Insert in batches of 500 or fewer. Lists are virtualised and keyed.
- **Cache:** clear everything on exit except settings and playlists (store policy). Reminders use AlarmManager plus WorkManager.
- **Tests:** a unit test for each new logic branch, named `whatHappens_whenCondition`, with no network.
- **Scope:** v1.0 includes every spec feature (owner decision). Gate features behind settings; never defer them.

## Where things are
- Architecture map and "where to look first": `plan/ARCHITECTURE.md`
- Feature API notes: `plan/V1_BUILD_PLAN.md`
- Status: `PROJECT_STATUS.md`
- Release steps: `RELEASING.md`, `store/PLAY_SUBMISSION.md`, `store/AMAZON_SUBMISSION.md`
- Support: `standards/SUPPORT_PLAYBOOK.md`, `support/LOG.md`
- Build: `gradlew.bat`; the repo must sit at an ASCII-only path. TV emulator: the `Television_4K` AVD in `D:\Android\avd`.
- Session logs for other machines: `claude-history/`
