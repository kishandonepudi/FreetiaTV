# {{PROJECT_NAME}} — Quick Reference for Agents

**60-second rules, paths, and commands you'll use constantly.**

---

## 🔴 Never forget these

- **No push without approval** → Commit locally, never push to main
- **No "Generated with Claude"** → Commits are written as developers would, with no AI attribution
- **Read CLAUDE.md first** → Tech lead manual overrides everything
- **Run the fast gate** → After every code change, before hand-back
- **Brand {{PROJECT_NAME}} everywhere** → Never copy names from other projects
- **Test on the actual device** → D-pad / TV / mobile smoke tests before release

---

## ✅ Code rules (60 seconds)

| Do | Don't |
|---|---|
| Use `{{ASYNC_PATTERN}}` for all I/O | Use `{{ASYNC_ANTIPATTERN}}` or blocking calls |
| Stream large data; batch inserts | Load entire file/dataset into memory |
| One unit test per logic branch | No tests for "simple" code (test it) |
| Handle error at system boundary | Null-bang or unchecked exceptions |
| Comment the WHY, not the WHAT | "this is a string" or "loop counter" |
| Duplicate twice, abstract on 3rd | Premature abstraction or over-engineered |

---

## 🎨 UI rules (60 seconds)

| Do | Don't |
|---|---|
| Use {{UI_FRAMEWORK}} for new screens | Mix old and new frameworks |
| Test D-pad/focus on {{DEVICE_TYPE}} | Assume keyboard-only or mouse-only |
| Virtualize long lists (key every item) | Load 1000 rows into memory |
| Use BRAND_KIT colors (not hex guesses) | Invent colors; ask a designer first |
| Faint version stamp (bottom-right corner) | Hide or remove version marker |
| Support {{SUPPORTED_LAYOUTS}} | Single layout; break on other screens |

---

## 🔐 Security rules (60 seconds)

| Never | Why |
|---|---|
| Log URLs, tokens, PINs, secrets | Logs are readable; might end up on user device or in crash reports |
| Add {{RESTRICTED_SDKS}} | Violates project values; Play will reject |
| Hardcode API keys or credentials | Decompile APK = stolen secrets |
| Parse untrusted input without validation | {{SQL_INJECTION_EQUIVALENT}}, XSS, etc. |
| Ship with default {{RESOURCE_TYPE}} | Breaks user expectation of control |

---

## 🏷️ Brand rules (60 seconds)

**Primary color:** `{{PRIMARY_COLOR_HEX}}`  
**Accent color:** `{{ACCENT_COLOR_HEX}}`  
**Typography:** {{TYPOGRAPHY_RULE}}

| Do | Don't |
|---|---|
| Use BRAND_KIT colors and fonts | Guess Pantone from screenshot |
| Show `ic_brand_mark` on main screen | Use old logo or competitor branding |
| Write in {{BRAND_VOICE}} ({{VOICE_EXAMPLE}}) | Copy competitor copy or robotic tone |
| Match Play/Amazon store copy to UI | Overpromise features not shipped yet |

---

## 💾 Common paths

```
app/src/main/java/{{PACKAGE_PATH}}/
├── ui/
│   ├── screens/     # {{SCREEN_TYPE}} screens
│   ├── components/  # Reusable components
│   └── theme/       # Colors, typography
├── data/
│   ├── repository/  # {{DATA_ACCESS_LAYER}}
│   ├── local/       # Room database
│   └── remote/      # Network clients
├── logic/
│   ├── viewmodel/   # State & logic per screen
│   └── [domain/]    # Business logic (optional)
└── [other modules]

.claude/
├── agents/          # Role definitions
├── skills/          # Workflows
└── settings.json    # Permissions & hooks
```

---

## ⚙️ Commands (copy-paste ready)

**Build & test:**
```bash
{{BUILD_COMMAND}}
{{TEST_COMMAND}}
{{LINT_COMMAND}}
```

**Fast gate (after every code change):**
```bash
{{FAST_GATE_COMMAND}}
```

**TV/mobile smoke tests:**
```bash
{{SMOKE_TEST_COMMAND}}
```

**Check what changed (for reviewers):**
```bash
{{CHANGE_SCOPE_COMMAND}}
```

**Git (never push):**
```bash
git add <files>
git commit -m "imperative subject line

Body: why you made this change."
# Never: git push (owner confirms)
```

---

## 🚦 Routing (which lane? which agent?)

**Is this a docs-only change?** → L0: edit, commit, done.

**Is this one file / one clear fix?** → L1: implement, run fast gate, smoke tests, hand back.

**Is this a feature with multiple independent parts?** → L2: split into parts, brief multiple `{{PARALLEL_AGENT}}` agents, integrate locally, run L1 checks.

**Is this a release?** → L3: run `/release-gate`, then `/tester-release`, then owner confirms upload.

**Is this user support (email/review/crash)?** → Support: run `/support`, triage agent drafts reply.

---

## 📄 Change-scope signal

Run this to decide which reviewers to trigger:
```bash
{{CHANGE_SCOPE_COMMAND}}
```

Output tells you:
- `brandReview: true` → Run brand-ux-reviewer
- `codeSecurityReview: true` → Run code-security-reviewer
- `performanceReview: true` → Run performance-reviewer
- `tvQa: true` → Run tv-qa-tester
- File list by category → Pass to each reviewer

---

## 🧠 Memory guidance

**Save to memory when:**
- You learn a user preference or constraint (not in CLAUDE.md yet)
- You discover a gotcha or hidden invariant
- You confirm a non-obvious design decision worked

**Don't save:**
- Code patterns (read the code)
- Git history (use `git log`)
- Temporary task state (this conversation is enough)

**Update memory when:**
- A rule changes (update the existing memory, don't duplicate)
- A blocker gets fixed (update the entry)
- A decision is reversed (delete or archive)

---

## 🐛 Troubleshooting (pick your problem)

| Problem | Likely cause | Fix |
|---------|-------------|-----|
| Build fails; "version mismatch" | SDK versions in gradle don't match emulator | Check `build.gradle.kts` target SDK vs emulator; run `gradlew build --scan` for details |
| Tests flaky; timeout | `Thread.sleep()` or real network call | Mock the network; use `runTest` for async; check emulator RAM |
| D-pad focus breaks | Missing `focusable=true` or dialog consumed focus | Test on TV emulator; check Compose modifiers; run tv-qa-tester |
| App crashes on startup | Parsing error or missing permission | Check logcat; check manifest permissions vs runtime; check test data |
| Release build fails | Keystore or signing config issue | Verify {{SIGNING_TOOL}} paths; check Play/Amazon manifest requirements; bump version code |
| Reviewer gate fails | Code quality or brand violation | Read the finding; fix it; re-run gate; if unclear, ask reviewer |

---

## 📦 File review checklist (before hand-back)

```
☐ Ran fast gate: {{FAST_GATE_COMMAND}}
☐ For UI: ran smoke tests (tv-qa-tester or scripts)
☐ For high-risk: ran code-security-reviewer
☐ Commit message is imperative, explains why
☐ No "Generated with Claude" or Co-Authored-By
☐ No {{RESTRICTED_CONTENT}} added
☐ CLAUDE.md standards followed (read it again if unsure)
☐ No dead code or commented-out blocks (delete instead)
☐ Tests added for new logic branches
```

---

## 🎓 More info

| Topic | File |
|-------|------|
| Full operating model | `../CLAUDE.md` |
| Architecture & where to look | `../plan/ARCHITECTURE.md` |
| Detailed code standards | `../standards/ENGINEERING_STANDARDS.md` |
| Security rules | `../standards/SECURITY_STANDARDS.md` |
| Brand rules | `../standards/BRAND_KIT.md` |
| Support triage | `../standards/SUPPORT_PLAYBOOK.md` |
| Release process | `../RELEASING.md` or agent-team docs |

---

**Keep this tab open.** Bookmark it. Update it when rules change.
