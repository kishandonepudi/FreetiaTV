# Brief Template for Agent Tasks

Use this template when handing off work to agents. It ensures the agent has everything needed without pasted code or unnecessary detail.

## Anatomy of a good brief

A good brief has 4 parts:

1. **Goal** (one line) — what the agent should build or fix
2. **Files** — exact list of files to touch, from `git diff` or change-scope
3. **Base** — git commit hash to base the work on
4. **Reply shape** — exactly how the agent should respond

**Length:** 10–15 lines. No pasted code, no full standards (agent reads them).

## Template for L1 (single change)

```
## Brief: [STORY-123] Brief title

**Goal:** One-line summary of what to build or fix.

**Files:**
- app/src/main/kotlin/com/freetia/tv/ui/screens/HomeScreen.kt
- app/src/main/kotlin/com/freetia/tv/data/db/PlaylistDao.kt
- app/src/test/kotlin/com/freetia/tv/data/db/PlaylistDaoTest.kt

**Base:** `git rev-parse HEAD` output, e.g. `a1b2c3d`

**Task:**
- Do X (why: Y)
- Do Z (required by rule: ENGINEERING_STANDARDS.md §2.3)
- Add test for the new logic
- Run `quality-gate.ps1 -Fast` at the end

**Reply with:**
- files changed (one line each)
- tests added
- the gate result line (`Gate PASSED (n checks)` or failures)
- for UI: D-pad keys the tech lead should run with `tv-smoke.ps1`
- any risks or follow-ups

Keep under 25 lines.
```

## Template for L2 (feature, parallel parts)

```
## Brief: [STORY-124] Feature name — Part A/C

**Goal:** One-line summary of this part's scope.

**Files:**
[List only files for this part]

**Base:** `a1b2c3d`

**Integration:** Files from other parallel parts that this depends on:
- Part B (android-engineer agent 2) will add HomeScreen.kt changes
- Part C (android-engineer agent 3) will add database changes
- Tech lead will integrate in main session after all parts pass

**Task:**
[Same as L1 template]

**Reply with:**
[Same as L1 template]
```

## Examples

### Example 1: Bug fix (L1)

```
## Brief: [FRT-089] Fix focus loss on D-pad Up from play/pause buttons

**Goal:** Add focus trap on VideoPlayerScreen so D-pad Up from play/pause button goes to the topmost focusable element (play button), not off-screen.

**Files:**
- app/src/main/kotlin/com/freetia/tv/ui/screens/VideoPlayerScreen.kt
- app/src/test/kotlin/com/freetia/tv/ui/screens/VideoPlayerScreenTest.kt

**Base:** 1a2b3c4

**Task:**
- Read ENGINEERING_STANDARDS.md §3 (D-pad rules)
- In VideoPlayerScreen, wrap play/pause button row with focus scope
- Call .focusRequester(topButtonFocusRequester) on play button
- In .onFocusEvent, if focus lost Up from pause: .requestFocus(topButtonFocusRequester)
- Add test: `testFocusLossUpFromPauseButton_focusesPlayButton()`
- Run `quality-gate.ps1 -Fast`
- TV smoke test: 10 key presses Up/Down/Left/Right, no focus loss

**Reply with:**
- files changed
- tests added
- gate result
- TV smoke result (key sequence: Up from pause 5x, Left/Right across buttons, Down to menu)
- any regressions
```

### Example 2: Kotlin style fix (L1)

```
## Brief: [FRT-090] Remove !! operators from PlaylistRepository

**Goal:** Replace 2 `!!` operators with safe casts in PlaylistRepository, per ENGINEERING_STANDARDS.md §1.1.

**Files:**
- app/src/main/kotlin/com/freetia/tv/data/PlaylistRepository.kt
- app/src/test/kotlin/com/freetia/tv/data/PlaylistRepositoryTest.kt

**Base:** 1a2b3c4

**Task:**
- Line 42: change `val id = resultMap["id"]!!` to safe handling (nullability is explicit)
- Line 87: same pattern
- Add test cases for both null scenarios
- Run `quality-gate.ps1 -Fast`

**Reply with:**
- files changed (1 line each)
- tests added (1 line each)
- gate result
- any risks if nullability handling was unclear
```

### Example 3: Feature with parallel parts (L2)

```
## Brief: [FRT-091] Parental control lock screen

This feature splits into 3 parallel parts:

### Part A: Data model and storage
**Goal:** Add PIN storage to Room, encrypted, with DAO methods to get/set/validate PIN.

**Files:**
- app/src/main/kotlin/com/freetia/tv/data/db/ParentalControlEntity.kt
- app/src/main/kotlin/com/freetia/tv/data/db/ParentalControlDao.kt
- app/src/test/kotlin/com/freetia/tv/data/db/ParentalControlDaoTest.kt

**Base:** 1a2b3c4

**Task:**
- Entity: PIN field (encrypted with EncryptedSharedPreferences pattern)
- DAO: `suspend fun setPIN(pin: String)`, `suspend fun validatePIN(pin: String): Boolean`
- Room migration (if needed)
- Tests: null PIN (not set), set/validate cycle, encryption

**Reply with:** [Same format]

---

### Part B: Compose UI for PIN entry
**Goal:** Build a PIN entry screen (keypad, 4-digit display) with Compose, reusable for setup and unlock.

**Files:**
- app/src/main/kotlin/com/freetia/tv/ui/components/PINEntryKeypad.kt
- app/src/main/kotlin/com/freetia/tv/ui/screens/ParentalControlSetupScreen.kt
- app/src/test/kotlin/com/freetia/tv/ui/screens/ParentalControlSetupScreenTest.kt

**Base:** 1a2b3c4

**Integration:** Part A adds ParentalControlDao; this part will call it via viewmodel.

**Task:**
- PINEntryKeypad: reusable, 4 dots, keypad 0–9, Back, Enter; brand focus state
- SetupScreen: scaffold with hint bar, PINEntryKeypad, confirm flow
- Tests: focus navigation, D-pad Up/Down/Left/Right, 4-digit input, Back clears

**Reply with:** [Same format, plus D-pad keys for tv-smoke.ps1]

---

### Part C: Locking and unlock flow
**Goal:** Add lock check at app startup; show unlock screen on cold start if PIN is set. Add unlock button in settings.

**Files:**
- app/src/main/kotlin/com/freetia/tv/MainActivity.kt
- app/src/main/kotlin/com/freetia/tv/ui/screens/ParentalControlUnlockScreen.kt
- app/src/main/kotlin/com/freetia/tv/ui/screens/SettingsScreen.kt

**Base:** 1a2b3c4

**Integration:** Part A adds validation logic; Part B adds UI; this part wires it together.

**Task:**
- MainActivity.onCreate: check if PIN is set; if so, navigate to ParentalControlUnlockScreen
- UnlockScreen: PINEntryKeypad (reused from Part B), 3-attempt limit with back-off
- Settings: "Lock screen" toggle (only if PIN is set)
- Tests: cold start with/without PIN, 3-attempt failure, success flow

**Reply with:** [Same format]

---

**Integration (tech lead):**
- Tech lead waits for all 3 parts to pass their fast gates
- Tech lead pulls all branches into a temporary branch, runs full integration tests
- Tech lead runs `quality-gate.ps1 -Fast` again on the full feature
- Tech lead runs `tv-smoke.ps1` on ParentalControlSetupScreen and SettingsScreen
- Tech lead commits to main feature branch and verifies no conflicts
```

## Common mistakes to avoid

| Mistake | Why it fails | Fix |
|---|---|---|
| "Paste the entire file" in the brief | Agent doesn't re-read it; wastes context | Give the file path; agent reads it |
| "Make a new Compose component that does X, Y, Z" with no acceptance criteria | Agent builds too much or misses something | List the exact methods/parameters, 1–2 screens max |
| "Run all the tests" without saying which test | Agent runs unit tests or integration tests, wrong set | Say which test file: `app/src/test/...` or `app/src/androidTest/...` |
| "Fix the lint error" without file/line | Agent searches the whole codebase | Give exact file and line from lint output |
| "Make it faster" without a perf target | Agent guesses; spends time on wrong code | Give the target (e.g. "M6 budget for LazyColumn", "< 100 ms per frame") |
| Asking for a rewrite instead of a fix | Agent may break working code | Be specific: "Replace `GlobalScope.launch` with `suspend`, not a rewrite" |

## Review a brief before sending

- ✅ Goal is one line, clear, testable
- ✅ Files are exact (from `git diff` output)
- ✅ Base commit is specified
- ✅ Task has measurable outcomes (tests, gate pass, D-pad keys)
- ✅ Reply shape is specific (files, tests, gate result, D-pad keys if UI)
- ✅ No pasted code (agent reads files)
- ✅ No full standards (agent reads by section)
- ✅ Under 15 lines (clear and focused)
- ❌ Not "make it better" (vague)
- ❌ Not "fix all lint errors" without scope (unbounded)
- ❌ Not "refactor this" without saying why (exploratory, not a fix)

---

**Version:** 1.0.0 (2026-12-11)
**When to update:** After a task goes wrong due to unclear briefing, or when new agent roles are added
