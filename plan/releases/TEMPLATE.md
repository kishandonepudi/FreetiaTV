# Release plan: v<versionName>-b<versionCode>

Branch: `release/v<versionName>-b<versionCode>` · Track: Closed testing - Alpha · Owner sign-off: <date or pending>

## Scope
<!-- git log --oneline <previous tag>..HEAD, grouped into user-facing changes and internal ones -->
- 

## Risk
| Area | Risk (low/med/high) | Why | Mitigation |
|---|---|---|---|

## Test plan
- [ ] Release gate passed (checkpoint time: …; reviewers run: …)
- [ ] D-pad smoke on Television_4K for the changed screens (keys: …)
- [ ] Phone check for touch-only changes
- [ ] Store AAB under 15 MB; SHA-256: …
- [ ] In-app update: the previous build on a tester device shows "Update available" once this build is live

## Rollout
1. Upload to Closed testing - Alpha (after the owner confirms).
2. Watch Android vitals and `support/LOG.md` for 48 h.
3. Promote, or hold. Production stays locked until 12 testers have been opted in for 14 days.

## Rollback
Halt the rollout in Play Console. Then ship a fix as a new build from this branch (`v<versionName>-b<versionCode+1>`). Play never accepts a lower versionCode.

## Results (fill in after the release)
- Uploaded: <date> · Review status: … · Crash/ANR delta: … · Support items: …
