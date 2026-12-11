# Freetia TV — Quick Reference Card

Print this, bookmark it, or read it at the start of every task.

## 60-second rules

### Code rules (never forget these)
- ✅ All I/O on `Dispatchers.IO`, UI reads from `Flow`
- ✅ No `GlobalScope`, `runBlocking`, `!!`
- ✅ No URLs, tokens, PINs in logs
- ✅ Comment WHY, never what
- ✅ One test per new logic branch
- ✅ Every screen: D-pad reachable, focus trap, hint bar, version stamp (not full-screen video)

### UI rules (brand, theme, focus)
- ✅ Colours from theme `ui/theme`, never hard-coded hex
- ✅ Every focusable element: brand focus state, D-pad reachable
- ✅ Lazy lists have stable `key`s
- ✅ Heavy features gated by `MemoryGuard` (1 GB TV budget)
- ✅ No new analytics, ads, tracking SDKs
- ❌ Don't add default playlist URL to `store` flavor

### Security rules (data, network)
- ❌ Don't log URLs, tokens, PINs, secrets
- ❌ Don't hard-code API endpoints
- ✅ Timeouts on every network call
- ✅ Retry logic with backoff for transient failures
- ✅ Stream M3U/XMLTV, don't load whole files
- ✅ Batch inserts ≤ 500 items per batch

### Brand rules (copy, logo, icons)
- ✅ Freetia brand only (never mention provider names)
- ✅ Copy voice: clear, friendly, helpful, jargon-free
- ✅ Logo: use `ic_brand_mark.xml` (master in `app/src/main/res/drawable/`)
- ✅ Colours: Primary Blue `#0066CC`, Accent Orange `#FF6600`, Dark `#1A1A1A`, Light `#FFFFFF`
- ❌ Never hard-code old brand colours

### Commit rules (hygiene)
- ✅ Commit message: imperative, one line subject + body
- ✅ Subject says what; body says why
- ✅ Stage only named files (`git add <file>`, not `.`)
- ✅ No `Co-Authored-By` for AI
- ✅ No "Generated with Claude Code"
- ✅ No AI tool or model names in the message
- ❌ Never push without owner confirmation
- ❌ Never merge branches or delete remote branches

### Git rules (branch, push)
- ✅ Always work on `feature/<ID>-<slug>` branches
- ✅ `git commit` to your worktree (fine locally)
- ✅ `git status` before `git add` to verify files
- ❌ Never push, tag, or merge without owner confirmation
- ❌ Never force-push or reset --hard
- ❌ Never read keystores or signing files

### Script rules (gate, smoke, cleanup)
- ✅ Run `scripts/quality-gate.ps1 -Fast` at hand-back; quote the result line
- ✅ For UI changes, run `scripts/tv-smoke.ps1` on changed screens; fix focus loss
- ✅ For high-risk paths, run `code-security-reviewer` before handing back
- ✅ Report only failures from scripts, not full output

## Common paths and files

| What | Where |
|---|---|
| **Compose screens** | `app/src/main/kotlin/com/freetia/tv/ui/<feature>/` |
| **Data models** | `app/src/main/kotlin/com/freetia/tv/data/` |
| **Room DAOs** | `app/src/main/kotlin/com/freetia/tv/data/db/` |
| **Services** | `app/src/main/kotlin/com/freetia/tv/core/` or `service/` |
| **Theme** | `app/src/main/kotlin/com/freetia/tv/ui/theme/` |
| **Drawables/icons** | `app/src/main/res/drawable/` |
| **Strings/copy** | `app/src/main/res/values/strings.xml` (English) |
| **Unit tests** | `app/src/test/kotlin/com/freetia/tv/` |
| **Instrumented tests** | `app/src/androidTest/kotlin/com/freetia/tv/` |
| **Build config** | `app/build.gradle.kts` |
| **Manifest** | `app/src/main/AndroidManifest.xml` |
| **Architecture map** | `plan/ARCHITECTURE.md` |
| **Brand rules** | `standards/BRAND_KIT.md` |
| **Code rules** | `standards/ENGINEERING_STANDARDS.md` |
| **Security rules** | `standards/SECURITY_STANDARDS.md` |
| **Release policy** | `standards/AGENT_TEAM.md` §7 |

## Commands you'll use most

```bash
# Build
./gradlew.bat build              # Build all flavors
./gradlew.bat assembleStore      # Store flavor only
./gradlew.bat assembleStoreDebug # Debug build for testing

# Test
./gradlew.bat test               # Unit tests
./gradlew.bat connectedAndroidTest  # Instrumented tests

# Quality gate
powershell -ExecutionPolicy Bypass -File scripts/quality-gate.ps1 -Fast

# Smoke (TV UI only)
powershell -ExecutionPolicy Bypass -File scripts/tv-smoke.ps1 -Keys "Up Down Left Right"

# Git
git status
git diff HEAD -- <file>
git add <file>
git commit -m "STORY-123: What changed

Why it changed. Test results: fast gate PASS, smoke PASS on TV screen.
"
# Never: git push, git tag, git merge, git reset --hard, git push --force
```

## Decision tree: Which lane?

```
Is it just docs (README, PLAN, comments)?
├─ YES → L0: edit and commit, done
└─ NO

Is it one or two files, no API contract change, no message code change?
├─ YES → L1: implement → quality-gate → (UI: tv-smoke) → commit → done
└─ NO

Is it a new screen or multi-layer feature?
├─ YES → L2: tech lead plans, split into parts, android-engineer agents in parallel,
│        integrate, run L1 checks, done
└─ NO

Is it a release (ship to testers or production)?
├─ YES → L3: /tester-release (not your job; tech lead runs it)
└─ NO

Is it a tester report, Play review, or crash?
├─ YES → Support: /support (not your job; tech lead runs it)
└─ NO → Ask tech lead what lane this is
```

## Signal: Which files to review?

After editing, run this to see which reviewers your changes need:

```bash
node scripts/change-scope.js
```

It will list:
- Files changed since last release-gate pass
- Which reviewers they need (brand, code, perf, D-pad)
- Exact checkpoint to run next

## Memory: What should I remember?

Save to memory if:
- ✅ You learn a new project blocker or decision
- ✅ You find a codebase pattern that future agents should know
- ✅ The owner corrects your approach or confirms a good one
- ✅ A tester report reveals a new class of bugs
- ✅ You discover an external resource (roadmap, issue tracker, support email)

Don't save to memory if:
- ❌ It's already in git history or code
- ❌ It's a temporary task state (tracked in commits)
- ❌ It's a secret, credential, or private data
- ❌ It's a standard rule (read it fresh from CLAUDE.md or BRAND_KIT.md)

## Token protocol (the fast way)

| Do | Don't |
|---|---|
| Read narrow diffs first | Read whole files |
| Grep for patterns | Scan for context |
| Read standards by section | Quote long standards back |
| Open 1–3 screenshots max | Screenshot every state |
| Reply in fixed format, one line per finding | Narrate your reasoning |
| Batch independent agents | Start agents one by one |
| Run checks once at hand-back | Rerun checks after every edit |

## Troubleshooting

| Problem | Solution |
|---|---|
| "gradle not found" | Use `./gradlew.bat` on Windows, `./gradlew` on Mac/Linux |
| "Build failed with unknown error" | Try `./gradlew.bat clean` only if cache is provably poisoned; otherwise, check logs |
| "Edit-guard rejects my file" | Read the rejection message; usually `!!`, `GlobalScope`, raw colour, or logged URL. Fix and re-commit. |
| "Quality gate fails" | Run `scripts/quality-gate.ps1 -Fast` again and read the full error. Usually lint or test failure. |
| "Can't start emulator" | Ensure `Television_4K` AVD exists; create it in Android Studio if not. Check `D:\Android\avd\`. |
| "Focus test fails on TV" | Run `scripts/tv-smoke.ps1 -Keys "Up Down Left Right"` on the changed screen and fix any focus loss. |
| "Git won't let me push" | Good! Pushing needs owner confirmation. Never push without asking. |
| "What's the current version?" | Check navbar in UI or `app/build.gradle.kts` `versionName`. Current is v1.0.4-b5. |

---

**Last updated:** 2026-12-11  
**Print this after:** Major rule changes, new flavors, new agent roles
