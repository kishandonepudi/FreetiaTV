# Support playbook

Version 1.0 (6 Dec 2026). Used by the `support-triage` agent and the `/support` skill to handle tester emails, Play/Amazon reviews, Google Group posts and crash reports. Answer from this page first. Read code only when no entry fits.

## 1. Ground rules
- **Privacy first.**
  - Never ask for a playlist link, login or PIN.
  - If a user pastes one, tell them to remove it and to change the password with their provider.
  - Never repeat it in a reply, an issue or a commit.
- **We are a player, not a provider.**
  - We don't supply, recommend or fix channels or playlist sources.
  - Never name a provider (BRAND_KIT §8).
- **Voice:** plain, short and friendly (BRAND_KIT §8). Say what to press next, with remote keys written as ↑ ↓ ← → OK Back.
- **Only claim features that are built.** Use `fastlane/metadata/android/en-US/full_description.txt` as the truth.
- **Replies are drafts.** The owner sends them. Public replies (store reviews, the Google Group) need the owner's confirmation.

## 2. Triage categories
| Code | Category | Signals | Next step |
|---|---|---|---|
| T1 | Source problem (not our bug) | one or a few channels fail; works elsewhere for nobody; "no channels" right after adding a link | Canned reply §3, no code work |
| T2 | How-to | "how do I…", feature exists | Canned reply or steps from the screen's hint bar |
| T3 | App bug | crash, freeze, focus stuck, wrong data, same on a known-good playlist | Repro steps → L1/L2 fix (AGENT_TEAM §3), add a test |
| T4 | Device-specific | only one TV model or OS version; low-RAM symptoms (slow, killed in background) | Check MemoryGuard paths; performance-reviewer if code changes |
| T5 | Feature request | asks for something not built | Log in the request list (§5); thank them; no promise of dates |
| T6 | Policy/security | store notice, privacy concern, leaked credential, child-safety bypass | Escalate to owner at once; security bugs are **S12/S-level, release blocker** |

## 3. Canned replies (adapt; keep under 80 words)
**R1: A channel won't play (T1)**
> Thanks for letting us know. Freetia TV plays the links in your playlist, so when one channel stops it's usually the source that's down or has moved. Try it again later, or press ↑ or ↓ for another channel. If every channel stops on more than one playlist, reply with your TV model and we'll look into it.

**R2: Playlist shows no channels (T1/T2)**
> Please check that the link opens an M3U or M3U8 file and that it's typed exactly, including http or https. Then go to Settings, then Playlists and EPG, and choose Refresh playlists now. If it still shows nothing, Settings, then Diagnostics shows what went wrong without sharing your link.

**R3: Forgot PIN (T2)**
> On the PIN screen, choose "Forgot PIN?" and enter your recovery code or answer your security question. We can't reset it for you, because your PIN never leaves your device.

**R4: No programme guide (T2)**
> The guide appears when your playlist includes programme information, or when you add a guide address in Settings, under Playlists and EPG, then choose Refresh guide. Not every playlist has one.

**R5: Asked for channels or a playlist (T1)**
> Freetia TV doesn't include or recommend any channels. It plays playlists you already have from a service you subscribe to.

**R6: Bug acknowledged (T3/T4)**
> Thank you, we can see the problem and we're fixing it. The fix will reach testers in an update. You don't need to do anything.

**R7: Feature request (T5)**
> Thanks for the idea, we've added it to our list.

## 4. What to collect for T3/T4 (ask only for what's missing)
- device model and Android/Fire OS version
- app version and build: the faint `v1.0.4 (5)` in the bottom-right corner of any screen (or Settings, then About). Also ask whether "Update available" appeared, and whether they updated
- what they pressed, what they expected and what happened
- Settings, then Diagnostics shared by the user (it holds no links)

Never ask for:
- playlist links
- screenshots that show a link

## 5. Records
- Each triaged item gets one line in `support/LOG.md`: date, channel (email/Play/Amazon/group), category, a summary with no personal data, the outcome and the fix version.
- Feature requests also go to `support/REQUESTS.md`, with a count of how many people asked.
- **Don't store names, emails or links in the repo.** Refer to people as "tester" or "Play reviewer".
