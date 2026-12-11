# {{PROJECT_NAME}} — Project Briefing for Agents

**Last updated:** {{TODAY}}  
**Current version:** {{CURRENT_VERSION}}  
**Status:** {{PROJECT_STATUS}}

---

## What is {{PROJECT_NAME}}?

{{PROJECT_LONG_DESCRIPTION}}

**Package name / Identifier:** `{{PACKAGE_NAME}}`  
**Repository:** {{GITHUB_REPO_URL}}  
**Deployment platforms:** {{DEPLOYMENT_PLATFORMS}}

## Core features (v{{MAJOR_VERSION}} scope)

{{FEATURE_LIST_AS_CHECKBOXES}}

**Decision:** {{SCOPE_DECISION}} (e.g., "Every spec feature ships in v1.0. No features are deferred.")

## Tech stack

| Layer | Technology |
|---|---|
| **UI/Frontend** | {{UI_FRAMEWORK}} |
| **Backend/Logic** | {{BACKEND_FRAMEWORK}} |
| **Database** | {{DATABASE}} |
| **Network** | {{NETWORK_LIBRARY}} |
| **Testing** | {{TEST_FRAMEWORK}} |
| **Build** | {{BUILD_SYSTEM}} |
| **Deployment** | {{DEPLOYMENT_TOOLS}} |

**Minimum version:** {{MIN_VERSION}}  
**Target version:** {{TARGET_VERSION}}  
**Key constraint:** {{KEY_CONSTRAINT}} (e.g., "1 GB memory budget on legacy devices")

## Branding

**Primary colors** (from `standards/BRAND_KIT.md`):
- Primary: `{{PRIMARY_COLOR_HEX}}`
- Accent: `{{ACCENT_COLOR_HEX}}`
- Text (dark): `{{TEXT_DARK_HEX}}`
- Text (light): `{{TEXT_LIGHT_HEX}}`
- Background: `{{BACKGROUND_HEX}}`

**Copy voice:** {{BRAND_VOICE_DESCRIPTION}}

**Logo placement:** {{LOGO_PLACEMENT_RULES}}

## Development environment

**Repository location:** {{REPO_PATH}}  
**Build command:** `{{BUILD_COMMAND}}`  
**Run/test command:** `{{RUN_TEST_COMMAND}}`  
**Emulator/simulator:** {{EMULATOR_NAME}} at {{EMULATOR_PATH}}

**Prerequisites:**
- {{PREREQUISITE_1}}
- {{PREREQUISITE_2}}
- {{PREREQUISITE_3}}

## Repository structure

```
{{PROJECT_NAME}}/
├── app/src/main/
│   ├── java/{{PACKAGE_PATH}}/   # Main application code
│   ├── res/                     # UI resources (layouts, strings, drawables)
│   └── AndroidManifest.xml      # App manifest
├── .claude/                     # Claude Code configuration
│   ├── agents/                  # Agent definitions
│   ├── skills/                  # Workflows
│   └── settings.json            # Permissions
├── standards/                   # Project standards
│   ├── BRAND_KIT.md
│   ├── ENGINEERING_STANDARDS.md
│   └── SECURITY_STANDARDS.md
├── plan/                        # Architecture and release plans
├── scripts/                     # Automation (lint, test, build, check)
├── build.gradle.kts (or pom.xml, etc.)
└── README.md
```

## Code style and patterns

**Language:** {{LANGUAGE}} (e.g., Kotlin, TypeScript, Python)

### Key conventions
- {{CONVENTION_1}} (e.g., "Use `suspend` for all I/O on `Dispatchers.IO`")
- {{CONVENTION_2}} (e.g., "No `GlobalScope`, `runBlocking` or null-bang operators")
- {{CONVENTION_3}} (e.g., "Stream large data; never load it all in memory")
- {{CONVENTION_4}} (e.g., "One unit test per new logic branch; no network calls")

### Abstraction rules
- {{ABSTRACTION_RULE_1}} (e.g., "Duplicate twice, abstract on the third use")
- {{ABSTRACTION_RULE_2}} (e.g., "Trust internal contracts; validate only at system boundaries")
- {{ABSTRACTION_RULE_3}} (e.g., "No premature optimization; prefer clarity")

### Database patterns
- {{DB_PATTERN_1}} (e.g., "Use Room ORM with @Entity and @Dao")
- {{DB_PATTERN_2}} (e.g., "Batch inserts of 500 or fewer rows")
- {{DB_PATTERN_3}} (e.g., "Cache read-only lookups; invalidate on change")

### UI patterns
- {{UI_PATTERN_1}} (e.g., "Use Compose for all new screens")
- {{UI_PATTERN_2}} (e.g., "D-pad navigation must work on TV; test with smoke tests")
- {{UI_PATTERN_3}} (e.g., "Lists are virtualised and keyed")

## Recent work status

**Most recent release:** v{{LAST_VERSION}} ({{LAST_RELEASE_DATE}})

**Current branch:** {{CURRENT_BRANCH}}

**In progress:**
- {{CURRENT_TASK_1}}
- {{CURRENT_TASK_2}}

**Known blockers or gotchas:**
- {{BLOCKER_1}}
- {{BLOCKER_2}}

## Release process

**Versioning:** {{VERSION_SCHEME}} (e.g., "Semantic versioning: v{{MAJOR}}.{{MINOR}}.{{PATCH}}-b{{BUILD}}")

**Release flow:**
1. Create a plan file at `plan/releases/v{{VERSION}}-b{{BUILD}}.md`
2. Create a release branch: `release/v{{VERSION}}-b{{BUILD}}`
3. Run `/release-gate` to trigger all reviewers
4. After passing, run `/tester-release` to bump version and build
5. Owner confirms upload to {{DEPLOYMENT_PLATFORMS}}
6. After deployment, merge back to main

**Release checklist:**
- {{RELEASE_CHECK_1}}
- {{RELEASE_CHECK_2}}
- {{RELEASE_CHECK_3}}

**Update mechanism:** {{UPDATE_MECHANISM}} (e.g., "Play in-app updates + manual version checker")

## Common blocker patterns

**Pattern: Build fails**
→ Check `build.gradle.kts` for SDK/dependency mismatches  
→ Run `gradlew clean` only if poisoned (rare); prefer incremental builds  
→ Check emulator SDK version matches target SDK

**Pattern: D-pad/focus navigation broken**
→ Likely forgot `focusable = true` on a Compose element  
→ Or a dialog consumed the focus without returning it  
→ Always test on TV emulator before hand-back; use tv-qa-tester if unsure

**Pattern: Tests flaky or timeout**
→ Check for `Thread.sleep()`, `GlobalScope`, or non-deterministic order  
→ Likely hitting a real network call (mock it instead)  
→ Check emulator RAM and CPU; restart if hung

**Pattern: Release won't build**
→ Check {{SIGNING_TOOL}} config (keystores, keys, passwords)  
→ Verify manifest permissions match Play/Amazon requirements  
→ Check version code is strictly increasing

## Who to ask

| Question | Resource |
|----------|----------|
| "How do I build/test locally?" | `README.md`, then ask in Slack/chat |
| "What's the architecture?" | `plan/ARCHITECTURE.md` |
| "How do I add a feature?" | Brief a subagent; they'll ask if unclear |
| "Should I ship this?" | Tech lead calls that; use a PR |
| "Who approved this?" | Commit log and PR; look for "owner" approval |
| "How do I release?" | `RELEASING.md` or `/tester-release` skill |
| "What's the support policy?" | `standards/SUPPORT_PLAYBOOK.md` |

---

## Customization notes

This briefing is a **template for session context**. When setting up for a new project:
1. Replace all `{{PLACEHOLDER}}` values with real data
2. Keep the structure (What is it? Tech stack, Branding, Environment, etc.)
3. Add or remove sections to match your project (e.g., add "Database schema" if relevant)
4. Keep blocker patterns; add project-specific ones
5. Update the "Who to ask" table

---

**Next:** Read [QUICK_REFERENCE_TEMPLATE.md](QUICK_REFERENCE_TEMPLATE.md) for one-page rules and commands.
