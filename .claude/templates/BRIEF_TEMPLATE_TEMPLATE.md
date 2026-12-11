# Task Brief Template — How to Hand Off to Agents

**Use this template to brief subagents.** A good brief saves time and tokens by giving agents the goal, files, and reply shape upfront.

---

## Anatomy of a Good Brief

A brief has **four parts:**

1. **Goal** — What should the agent do? (1 sentence, imperative)
2. **Files** — Which files does the agent need to touch? (list, narrow)
3. **Base** — What commit are you starting from? (sha or branch name)
4. **Reply shape** — What should the agent hand back? (bulleted list of what to include)

**Why this structure?**
- Goal = clear success condition
- Files = agent doesn't waste time searching or reading unrelated code
- Base = reproducible (agent checks out the right commit)
- Reply shape = agent knows what to include (not "whatever you find")

---

## L1 Brief Template (Single Change)

**When to use:** One file, one clear fix, runs fast gate yourself.

```
Brief for: {{AGENT_NAME}}
Goal: {{VERB_IMPERATIVE}} [specific task]

Files to touch:
- {{PATH}}/{{FILE}}.{{EXT}}
- {{PATH}}/{{FILE}}.{{EXT}}

Base: {{BRANCH_NAME}} or {{COMMIT_SHA}}

Expected reply:
- Link to code diff (or paste the change if small)
- Quote from quality-gate output (did it pass?)
- Any gotchas (edge cases, related files you didn't touch)
```

### L1 Example: Bug fix

```
Brief for: android-engineer
Goal: Fix D-pad focus loss on the playlist screen (focus gets stuck on play button after backing out)

Files to touch:
- app/src/main/java/{{PACKAGE_PATH}}/ui/screens/PlaylistScreen.kt
- app/src/main/java/{{PACKAGE_PATH}}/ui/components/PlayButton.kt

Base: main (or commit abc1234)

Expected reply:
- Paste the fixed Composable code (the whole PlaylistScreen)
- Run: powershell -ExecutionPolicy Bypass -File scripts/quality-gate.ps1 -Fast
- Quote the last line from quality-gate output
- Did you test on TV emulator? (yes/no) — if yes, what did you test?
```

---

## L2 Brief Template (Feature with Parallel Parts)

**When to use:** A feature splits into 2–3 independent parts. You brief multiple agents, they work in parallel, then you integrate.

```
Brief for: {{AGENT_NAME_1}}, {{AGENT_NAME_2}}, {{AGENT_NAME_3}}
(sending as separate messages; each runs in its own worktree)

PART A: {{PART_A_DESCRIPTION}}
Goal: {{GOAL_1}}
Files: {{FILES_1}}
Base: main
Reply shape:
- Code diff
- Quality gate output
- Any dependencies on Part B or C (if blocking)

PART B: {{PART_B_DESCRIPTION}}
Goal: {{GOAL_2}}
Files: {{FILES_2}}
Base: main
Reply shape:
- Code diff
- Quality gate output
- Any dependencies on Part A or C (if blocking)

PART C: {{PART_C_DESCRIPTION}}
Goal: {{GOAL_3}}
Files: {{FILES_3}}
Base: main
Reply shape:
- Code diff
- Quality gate output
- Any dependencies on Part A or B (if blocking)

After parts complete: Tech lead merges locally and re-runs full gate.
```

### L2 Example: Feature with UI + logic + DB

```
Brief for: android-engineer (Part A), android-engineer (Part B), android-engineer (Part C)

PART A: Playlist import UI screen
Goal: Implement the playlist import dialog (file picker, URL input, paste options)
Files:
- app/src/main/java/{{PACKAGE_PATH}}/ui/screens/PlaylistImportScreen.kt
- app/src/main/java/{{PACKAGE_PATH}}/ui/components/PlaylistInputField.kt
Base: main
Reply shape:
- Full screen Composable code
- Quality gate output
- Screenshots of the screen (if possible)

PART B: Playlist import logic
Goal: Implement M3U/M3U8 parsing and validation (from URL or file, with error handling)
Files:
- app/src/main/java/{{PACKAGE_PATH}}/data/remote/PlaylistParser.kt
- app/src/main/java/{{PACKAGE_PATH}}/data/models/Playlist.kt
Base: main
Reply shape:
- Parser implementation + data models
- Unit tests (at least 3 test cases: valid M3U, invalid URL, file I/O error)
- Quality gate output

PART C: Playlist import DB + repository
Goal: Implement room DAO + repository for saving imported playlists
Files:
- app/src/main/java/{{PACKAGE_PATH}}/data/local/PlaylistDao.kt
- app/src/main/java/{{PACKAGE_PATH}}/data/repository/PlaylistRepository.kt
Base: main
Reply shape:
- DAO + repository code
- Unit test for save/load
- Quality gate output

After all parts: Tech lead pulls each worktree, merges to main, runs full smoke tests.
```

---

## Common Mistakes to Avoid

**❌ Mistake: Pasting entire files**
```
"Here's the whole app module:"
<entire 500-line file>
```
**✅ Fix:** "Files to touch: `PlaylistScreen.kt`, `PlaylistRepository.kt`" (agent reads them)

---

**❌ Mistake: Vague goal**
```
"Make the UI better. It's laggy sometimes."
```
**✅ Fix:** "Fix frame drops on the playlist screen (60+ fps target). Start by profiling; likely culprit is list rendering without keys."

---

**❌ Mistake: No reply shape**
```
"Do whatever you think is best."
```
**✅ Fix:** "Expected reply: paste the fixed Composable, quality gate output, any edge cases you found."

---

**❌ Mistake: Too many files**
```
"Rewrite the entire data layer."
```
**✅ Fix:** Split into parts: A) DAO, B) repository, C) sync logic. Brief each part separately.

---

**❌ Mistake: Unclear base**
```
"Use the latest code."
```
**✅ Fix:** "Base: main (or commit abc1234)" — agents check out the exact version you mean.

---

## Review Checklist (Before You Hand Off)

```
☐ Goal is one sentence, imperative, and testable
☐ Files list includes only what agent needs to touch (not entire codebase)
☐ Base is specific (branch name or commit SHA, not "latest")
☐ Reply shape lists 3–4 bulleted items (never "whatever you think")
☐ Example is realistic and from your actual project
☐ I didn't paste entire files in the brief (agent can read them)
☐ Expectations are clear: "run quality gate", "test on emulator", "5 unit tests", etc.
☐ Dependencies are noted if any (Part A before Part B)
```

---

## Template for Your Project

**Copy and customize this template for your project:**

```
Brief for: {{YOUR_AGENT}}
Goal: {{IMPERATIVE_VERB}} [specific task]

Files to touch:
- {{PROJECT_PATH}}/{{FILE_1}}.{{EXT}}
- {{PROJECT_PATH}}/{{FILE_2}}.{{EXT}}

Base: {{BRANCH_OR_COMMIT}}

Expected reply:
- {{REPLY_ITEM_1}}
- {{REPLY_ITEM_2}}
- {{REPLY_ITEM_3}}
```

---

## When to Use This Template

✅ **Use it for:**
- Handing off work to agents (android-engineer, reviewers, etc.)
- Delegating features or bug fixes
- Running smoke tests in parallel
- Preparing for review gates

❌ **Don't use it for:**
- Research tasks (agent asks questions and explores)
- Review tasks (agent reads and judges; you give findings)
- Support triage (agent classifies and suggests; owner decides)

---

**Next:** Read [INDEX_TEMPLATE.md](INDEX_TEMPLATE.md) to understand the full navigation model.
