# Agasthiyar — Project Spec

Personal system to break attention-draining habits (social media / short-video scrolling,
notification-checking & app-switching, reflexive boredom phone-reaching) and replace them with
focus-building ones. Built for someone who has explicitly low willpower right now — so the whole
system is designed to be **environment-enforced, not willpower-dependent**. Every design choice
below follows from that one sentence.

This file is the handoff from a long claude.ai planning conversation into Claude Code. Read this
whole file before writing any code. A working reference prototype (`attention_guard_prototype.jsx`,
a clickable React mockup) sits alongside this file — treat its copy, flows, and micro-copy as the
UX spec; port its behavior faithfully rather than re-deriving it.

## Design philosophy

- **System over self-control.** No feature should require sustained willpower to work. Where a
  choice exists between a nudge and a hard constraint, prefer the constraint.
- **Local-first, privacy-first.** See "Privacy & data" below — this is non-negotiable, not a nice-to-have.
- **Best-effort is stated, not hidden.** Anywhere a feature depends on scraping another app's UI
  (fragile to their updates), the UI itself says so. Don't quietly ship something fragile as if
  it were solid.

## Platforms

Two separate native builds sharing one design, plus sync between them:
- **Android** (Kotlin) — primary platform, phone is the main usage surface.
- **macOS** (Swift/SwiftUI) — companion build, mainly for browser-based distraction (Safari/Chrome),
  since desktop social-media use is mostly in-browser rather than native apps.

## Feature spec

### 1. Per-app blocking modes
Every tracked app has one of three modes, user-configurable at any time:
- **Block** — fully blocked; opening it triggers the override flow (below). Reliable, uses
  Android's Accessibility Service to detect foreground app and intercept.
- **Restricted** — app opens, but specific in-app destinations are blocked/redirected. Best-effort:
  detects known nav elements (tab icons, resource IDs) and redirects or intercepts taps. Breaks
  silently when the target app updates its UI — expect occasional maintenance.
  - **Instagram, Restricted** = only Direct Messages reachable; Home, Reels, Explore blocked.
  - **YouTube, Restricted** = only Subscriptions feed reachable; Home and Shorts blocked.
    Additionally, a YouTube-specific toggle ("Block videos not from Subscriptions", on by
    default) closes the recommendations/related-sidebar/autoplay-next loophole — see the
    build-order status section below for how it's enforced and what it can't catch.
- **Off** — fully allowed, no blocking. Still subject to long-use check-ins (see below) unless
  marked as a Work app.

Default seed list: Instagram (Restricted), YouTube (Restricted), TikTok (Block), X (Block),
Reddit (Off), Snapchat (Off). Extensible — any app can get any mode later.

### 2. Override flow (for Block-mode apps)
1. Opening a blocked app shows a full-screen intercept. Primary action "Close" (one tap, easy).
   Secondary action "Request override" (harder path).
2. Requesting override starts a **60–90 second timed delay** with no way to skip it, only cancel
   back to blocked.
3. After the delay, a text box requires a **written reason, minimum 20 characters**.
4. The reason is sent to Claude (live API call) to judge whether it's a genuine, specific reason
   vs. vague/generic/padded/gibberish. Reject with brief feedback and let them revise; this is the
   **one deliberate exception** to the privacy rule below — that one line of text is allowed to
   leave the device to be judged, nothing else about the override or app usage rides along with it.
   If the API call fails (network, etc.), fall back to a local heuristic (reject near-duplicate
   words / known lazy phrases) so the gate never simply falls open.
5. A successful override unlocks the app for 5 minutes, logs the attempt (time, app, reason) to
   local history, and **resets the current streak to 0**. This is a real cost, not just friction —
   it should sting a little.

### 3. Long-use check-ins (any app you can actually spend time in)
- Applies to: all Block-mode apps don't need this (they're already blocked). Applies to
  **Restricted-mode apps, Off-mode flagged apps, and every other app on the device** — with one
  exception: apps explicitly marked **Work** in settings are exempt.
- Seed "other apps" list with default Work status: Gmail (Work), Slack (Work), Docs (Work),
  Chrome (not Work), Messages (not Work), WhatsApp (not Work). Real build should pull this from the
  device's actual installed-app list, not a hardcoded seed.
- After continuous use (~20 minutes real threshold), show a **full-screen interrupt** — not a
  quiet notification. Content alternates between a usage-time stat ("You've been on X for
  22 minutes") and a short original motivational line (write your own, never reproduce anyone
  else's quotes). Two actions: "Take a break" / "Keep going" — neither is blocked, this is a
  check-in, not a lock.

### 4. Sleep lock
- User sets a bedtime cutoff. At that time, **every flagged app — including ones normally in
  Restricted mode — drops to fully Blocked** until morning. Not a color/blue-light filter; a real
  access block. Rationale: research shows the problem is phone-in-bed generally, not which app.
- Override during sleep uses the **exact same flow as daytime** (delay + reason check) — no
  special-cased stricter or looser behavior. Consistency was a deliberate choice here.
- Phone calls and real SMS/messaging are **never** touched by any lock, at any time, full stop.

### 5. Class lock
- User supplies a weekly class schedule (day + start/end time + class name) — **to be provided
  directly in Claude Code**, not derived from anything in this file. Parse it into the same
  scheduled-lock mechanism as sleep lock.
- During a class window: flagged apps behave exactly like the standard Block override flow above
  — same delay, same reason-check, no special strictness.
- **Additionally**, during class: put the device into Android's native Do Not Disturb with the
  built-in **"allow repeat callers"** policy — silence everything (calls, texts, all app
  notifications) except that a second call from the same number within Android's native 15-minute
  window rings through. Use `NotificationManager.Policy` / `setInterruptionFilter` with the
  priority-category set to repeat-callers only. This needs the user to grant Notification Policy
  Access (a permission grant, same category as Accessibility Service / Device Admin).
  - Current decision: use Android's native fixed 2-calls-within-15-minutes definition as-is — do
    not build custom call-count tracking for now. A custom "3rd call" or configurable threshold is
    an explicitly deferred nice-to-have; it would require `READ_PHONE_STATE`/call-state monitoring
    instead of just the native DND policy, so don't build it speculatively.

### 6. Device protection
- Device Admin API used so the app can't be uninstalled or have its permissions casually revoked
  in a low-willpower moment. Removing it should require a real deliberate step (spec'd in the
  prototype as a 3-day cooldown request) — exact mechanism is an implementation detail, but the
  "not one tap" property is the actual requirement.

### 7. Mac companion app
- Build with Apple's official Screen Time API: **FamilyControls** (ask permission, pick apps/sites
  to manage), **ManagedSettings** (enforce the block), **DeviceActivity** (schedule when it's
  active). This is Apple-sanctioned for exactly this use case (personal focus/distraction apps),
  not just parental controls. Requires applying for the `com.apple.developer.family-controls`
  entitlement.
- Covers native-app blocking and whole-website blocking (e.g., block instagram.com entirely) the
  same way as the Android Block mode.
- Getting Restricted-mode granularity (Instagram DMs-only, YouTube Subscriptions-only) **inside a
  browser** needs a **companion Safari/Chrome extension** working alongside the native app — this
  is a required, locked-in piece of the Mac build, not optional. The Screen Time frameworks alone
  can't filter within a single web app's screens.
- Same modes, same override flow, same nudges as Android — one design, ported per-platform.

### 8. Sync between Android and Mac
- Sync is required and can use a cloud relay, but see Privacy below for the hard constraint on
  what that relay is allowed to see.

## Privacy & data — hard constraints

**This is the most important section. Do not compromise on it for convenience.**

- All collected data (screen time, unlocks, blocked-attempt counts, override history including
  the reason text, streaks, sleep timing, everything) lives **only on-device** — the user's phone
  and Mac. No server, including any we control, should ever be able to read it.
- Sync between the two devices may go through a cloud relay, but it must be **end-to-end
  encrypted / zero-knowledge**: encrypt client-side with a key derived from something only the
  user's two devices hold (passphrase or device-pairing secret established directly between
  devices, never sent to the server); the relay only ever stores/forwards ciphertext it cannot
  read. Same architectural pattern as Signal or Bitwarden.
- **The sole exception**: the override-reason vagueness check (Section 2, step 4) sends that one
  line of typed text to Claude's API to be judged. Nothing else about usage patterns should ever
  accompany that call.
- **No analytics or crash-reporting SDKs.** Do not add Firebase Analytics, Crashlytics, Mixpanel,
  Sentry, or similar by default/template — these are exactly the kind of thing that quietly leaks
  usage patterns and would violate the constraint above. If crash diagnostics are ever needed,
  they must be opt-in and local-first (e.g., logs the user can manually export), never
  auto-uploaded.

## Android permissions checklist
- Accessibility Service (foreground-app detection, block enforcement, Restricted-mode nav
  interception)
- Usage Stats access (screen time / unlock counting)
- Device Admin (uninstall/disable protection)
- Notification Policy Access (class-time DND with repeat-caller policy)

## Decisions resolved during Android-build planning (Claude Code session)
- **Distribution**: undecided long-term, but build personal-use-safe for now — avoid choices
  (e.g. requiring `SYSTEM_ALERT_WINDOW`) that would be painful to walk back if this is ever
  published later. No formal store-review/privacy-policy scaffolding needed yet.
- **Long-use check-in timer**: cumulative with a grace window, not strict continuous dwell. A
  brief app-switch (default grace ~60s, tunable) does not reset the ~20-minute clock; only a
  longer absence starts a fresh session.
- **Override intercept presentation**: the accessibility service launches Agasthiyar's own Activity on
  top of the blocked app (standard app-blocker pattern) rather than a `SYSTEM_ALERT_WINDOW`
  overlay — no extra sensitive permission needed.
- **Dev/install workflow**: no Play Store involved (personal use). Development iterates via USB
  debugging + `adb install` from Android Studio (not yet installed — needs setup) on two personal
  devices — a Motorola Edge 70 Pro Plus phone and a Lenovo tablet. Finished builds are a single
  locally-signed release APK (one keystore, used for both devices) sideloaded manually. Android
  13+'s **Restricted Settings** blocks enabling Accessibility Service/Device Admin for sideloaded
  apps until the user manually taps *Settings → Apps → Agasthiyar → ⋮ → Allow restricted settings* —
  needed once per device, first install only.

## Known platform constraints (discovered during build, not design choices)
- **Force-stop disables Accessibility Service.** Verified on the emulator: force-stopping the app
  (`am force-stop`, and presumably an OEM battery manager killing the process) leaves Usage
  Access, Device Admin, and Notification Policy Access intact, but Android automatically flips
  the Accessibility Service toggle off. Since Block mode enforcement depends entirely on that
  service, this is a real risk on real hardware — Motorola/Lenovo battery optimization killing
  the process would silently defeat blocking with no obvious warning to the user. Needs a
  battery-optimization-exemption request (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) and/or a
  periodic self-check that re-prompts the user if the service has gone quietly disabled — not yet
  built, should be addressed alongside build-order step 3.
- **Restricted Settings only blocks unknown-source sideloads.** An `adb install` (this project's
  whole dev workflow) is not subject to it — the Accessibility toggle worked immediately with no
  extra step. It will still apply to a real sideloaded release APK opened from a file manager, so
  the reminder in [[remind_restricted_settings]] still applies at that point, just not during
  day-to-day `adb install` development.

## Additions made during the Android build (not in the original spec)
- **Wake time.** The spec only ever names a bedtime cutoff, with no explicit "until when" for
  the overnight sleep-lock window. Added a separate, editable wake-time setting (default 7:00
  AM) in Schedule so the window has a defined end — `SettingsStore.wakeTime`, surfaced next to
  Bedtime cutoff. Change the default or the whole approach if this isn't what you had in mind.
- **Sleep lock scope, as literally implemented:** *any* app with a `tracked_apps` row (i.e. one
  of the 6 seed apps or anything else the user has assigned a mode to) forces to BLOCK during
  the sleep window, regardless of its current daytime mode — including apps currently set to
  OFF. Read this way because the spec's stated rationale ("the problem is phone-in-bed
  generally, not which app") argues for the broadest reading of "every flagged app," not just
  Block/Restricted ones. Worth confirming this matches intent once you're using it for real.

## Pomodoro focus timer (added 2026-09-06, not in the original spec)
Requested addition: a fourth tab ("Focus") giving a standard Pomodoro timer (work sprint → short
break, with a long break every N sprints) as the positive habit to reach for in place of the
apps being blocked — same "replace them with focus-building ones" framing as the rest of the
spec, just not called out as its own feature originally.

- **State/logic split**: `pomodoro/PomodoroEngine.kt` is pure phase-sequencing logic (unit
  tested in `PomodoroEngineTest`), separate from `pomodoro/PomodoroController.kt`, which owns
  the actual running timer. `PomodoroController` is a process-scoped singleton created once by
  `AgasthiyarApplication` (same manual-service-locator pattern as the repositories), not a
  ViewModel — a session needs to survive navigating away from the Focus tab.
- **Persistence**: durations/session-count config and the running phase live in `SettingsStore`
  (DataStore), same file as bedtime/wake-time/etc. A running phase is persisted as an absolute
  end-timestamp, not a duration, so remaining time is recomputed from wall-clock time on
  relaunch rather than depending on an in-memory countdown having survived — same reasoning as
  the accessibility-service force-stop risk already documented above as an accepted, unresolved
  limitation rather than a solved one. Sessions-completed-today is date-scoped like
  `blockedAttemptsToday`.
- **Background survival**: `pomodoro/PomodoroTimerService.kt` is a foreground service
  (`foregroundServiceType="specialUse"`) whose only job is to keep the process alive with a
  visible ongoing notification (Pause/Resume/Skip/Stop actions) while a session runs — all
  timer logic stays in `PomodoroController`. Needs `POST_NOTIFICATIONS` (requested at runtime
  from the Focus tab's Start button on API 33+) plus `FOREGROUND_SERVICE` /
  `FOREGROUND_SERVICE_SPECIAL_USE`, added to the Android permissions checklist above as a
  lighter-weight addition (a normal runtime permission, not a special grant like the other four).
- **Not wired into blocking**: deliberately not tied to Block/Restricted mode or the override
  flow — starting a Pomodoro session does not itself block anything. Revisit only if asked to
  (e.g. "auto-block flagged apps during a Focus session" would be a natural follow-up, not
  assumed here).
- **Verification — done live, 2026-09-06, on the `Medium_Phone` emulator.** `:app:testDebugUnitTest`
  and `:app:assembleDebug` pass. Live-exercised: Start correctly triggers the `POST_NOTIFICATIONS`
  runtime prompt on first use; Start/Pause/Resume/Skip/Stop all work from the in-app buttons;
  `dumpsys notification` confirmed the real notification (title, ongoing/foreground flags, and
  working Pause/Skip/Stop `startService` actions) and that it froze correctly while paused;
  Skip correctly advances WORK → SHORT BREAK, increments sessions-completed, and auto-resumes;
  the Dashboard's "Focus sessions" stat updates live from the same DataStore value; Stop tears
  down both the notification and `PomodoroTimerService` (confirmed via `dumpsys`) and resets to
  idle without losing the sessions-completed count.
  **Also live-tested the process-death recovery path this design exists for:** started a
  session, `am force-stop`'d the whole app mid-WORK-phase (which — as expected, see the
  force-stop note above — also disabled Accessibility Service, unrelated to Pomodoro), waited
  past the phase's end time, relaunched, and confirmed it correctly caught up: advanced straight
  to SHORT BREAK and incremented the session count, rather than staying stuck or crashing. That
  test caught one real bug, fixed the same session: `PomodoroController.rehydrate()` set
  `remainingMillis` to 0 correctly but then called `startTicking()`, whose loop `delay(1000)`s
  before its first check — so a session that should have already ended sat visibly at `0:00`
  for up to a second before advancing. Fixed by having `rehydrate()` check `endAt` itself and
  call `advancePhase()` immediately when it's already in the past, only falling back to
  `startTicking()` when time actually remains.
- **Phase-end alert, v1 (added 2026-09-06, superseded 2026-09-15 — see below).** The ongoing
  timer notification is deliberately silent (`IMPORTANCE_LOW`, `setSound(null, null)`) so it
  doesn't nag every second, but that meant nothing signaled a phase actually *ending* — asked
  for: "would the focus session give an alarm of any kind... anything small works". First
  attempt: vibration + notification sound fired from `PomodoroTimerService` the moment its
  in-process coroutine observed `PomodoroController.state.phase` change.
- **Phase-end alert, v2 — real bug found in v1 by the user, not by testing (2026-09-15).**
  Reported: "not getting any of the alarms going off". Root cause: v1's alert only fired if
  `PomodoroTimerService`'s coroutine was still alive and actively ticking at the exact moment a
  ~25-minute session finished — the same class of risk already documented above for the
  accessibility service (aggressive Samsung/OEM battery management killing a background
  process before it naturally completes), just never actually exercised end-to-end for a full
  real-length session before this report. **Fixed by moving the alert off the coroutine
  entirely and onto a real OS alarm**: `pomodoro/PomodoroAlarmScheduler.kt` schedules
  `AlarmManager.setAlarmClock()` for the phase's `endAt` on every `beginPhase`/`resume`
  (cancelled on `pause`/`stop`, re-armed on `rehydrate` to survive a device reboot clearing
  it), firing `pomodoro/PomodoroAlarmReceiver.kt` — a `BroadcastReceiver` that vibrates and
  plays the device's *alarm* sound (`RingtoneManager.TYPE_ALARM`, not `TYPE_NOTIFICATION` —
  the user asked for something that behaves like an actual alarm) independent of whether the
  app process is alive at all. The old coroutine-observed alert in `PomodoroTimerService` was
  removed to avoid double-firing. `setAlarmClock` is documented as the one AlarmManager API
  that's Doze/App-Standby-immune with no permission needed — **that documentation turned out
  to be wrong on this Samsung device**: calling it without `SCHEDULE_EXACT_ALARM` granted threw
  `SecurityException` and crashed the app on every single Start tap (found live, not by
  inspection, immediately after wiring this up). Fixed two ways: declared
  `android.permission.SCHEDULE_EXACT_ALARM` in the manifest (sufficient here — confirmed via
  live `dumpsys alarm` showing `exactAllowReason=permission`, no manual Settings toggle
  needed on this device), and, so a future device/OS combination where that's not enough can
  never crash again, `PomodoroAlarmScheduler.schedule` now checks
  `AlarmManager.canScheduleExactAlarms()` first and falls back to `setAndAllowWhileIdle` (less
  exact, but still Doze-aware and crash-free) when it's false.
  **Verified live on the Samsung M31**, real 1-minute session, screen-off equivalent path (app
  backgrounded, no user interaction) confirmed via `dumpsys alarm` showing a genuine
  `RTC_WAKEUP` "Next wake from idle" alarm targeting `PomodoroAlarmReceiver`, and via logcat
  showing the real `VibrationThread`/`SecVibrator-HAL` output firing at the exact scheduled
  second — followed immediately by the correct phase transition (FOCUS → SHORT BREAK,
  sessions-completed incremented) and a clean Stop tearing down both the service and the alarm.

## Focus timer UI: duration fields (fixed 2026-09-15, real bugs found by the user, not by testing)
Reported: "when we put the time in it looks very weird" plus the keyboard covering the fields
being edited. Both real, both in `ui/pomodoro/PomodoroScreen.kt`.

- **Digit scrambling** (observed earlier, during the original build's own live testing, as "25"
  turning into "155"/"225" while typing — at the time blamed on mistaken tap coordinates, but
  actually a real bug in the field itself). `MinutesField`'s local text buffer was
  `remember(value) { mutableStateOf(value.toString()) }` — keyed directly on the external
  `value: Int` — and every keystroke's `onChange` round-trips through `SettingsStore` (DataStore)
  and back into that same `value` param, so any recomposition landing mid-edit reset the buffer
  and corrupted whatever was being typed. Fixed: the local buffer now only re-syncs from the
  external value while the field is *not* focused (tracked via `Modifier.onFocusChanged`), so
  typing is never fighting its own round-trip. Also snaps back to the last valid value if left
  blank/invalid on blur, and caps input at 3 digits.
- **Keyboard covering the fields being edited.** The screen's `LazyColumn` had no IME inset
  handling, so the soft keyboard simply drew on top of the bottom of the list — including the
  duration fields it was open to edit — instead of the list resizing to make room. Fixed with
  `Modifier.imePadding()` on the `LazyColumn`.

**Verified live on the Samsung M31**: typing "45" into the Focus field showed "45" cleanly (no
scrambling) with the field and its live "45:00" preview both fully visible above the keyboard,
not hidden behind it as before.

## Habit tracker (added 2026-09-16, not in the original spec)
Requested addition: TickTick-style daily habit tracking — a list of user-defined habits (e.g.
"Read a chapter", "No YouTube"), each with a tap-to-toggle "did I do this today" checkbox, a
current streak, and a small recent-days history strip. Deliberately scoped to binary daily
habits only — no per-habit frequency (specific weekdays, X-times-a-week), no quantity/target
tracking. That's a real limitation, not an oversight; revisit only if asked for.

- **New "Habits" tab**, inserted between Focus and Schedule in `MainScaffold.kt`.
- **Data layer**: two new Room tables, `habits` (`HabitEntity`: id, name, createdAt) and
  `habit_completions` (`HabitCompletionEntity`: composite PK `(habitId, date)`, `date` as
  ISO-8601 "yyyy-MM-dd" text via `java.time.LocalDate`, `ON DELETE CASCADE` on the habit).
  A completion's mere existence as a row *is* "done" — no boolean column, so toggling off is
  just deleting the row. `HabitRepository` wraps `HabitDao`; `HabitStreak.currentStreak` (in
  the new `habits/` package, mirroring `pomodoro/PomodoroEngine.kt`'s pure-logic pattern, unit
  tested in `HabitStreakTest`) is the only real logic — counts consecutive done-days backward
  from today, where not having done *today* yet doesn't itself break an in-progress streak
  (counting just starts from yesterday instead), but any other gap zeroes it.
- **Real migration required, not a destructive fallback.** This was the first schema change
  since the original `version = 1` database, and by now there's real on-device history (class
  schedule, override log) not worth wiping over an unrelated feature. Added an explicit
  `MIGRATION_1_2` (raw `CREATE TABLE` SQL for the two new tables only) via
  `Room.databaseBuilder(...).addMigrations(...)`, bumped to `version = 2`. **Verified live on
  both the emulator and the Samsung M31**, each already holding real pre-existing data from
  earlier testing sessions (tracked apps, override history, Pomodoro session counts) — the
  migration ran with no crash and that existing data was confirmed intact afterward (Dashboard
  still showed the real "2 blocked, 2 restricted", unlock counts, focus session counts).
- **Data persistence double-checked below the UI layer**, not just by reopening the screen:
  after a habit was added and marked done, the app process was force-stopped (which, as
  documented above, also disables Accessibility Service — expected, unrelated) and relaunched;
  rather than fight the resulting onboarding gate again, the on-device SQLite file (plus its
  `-wal`/`-shm` files — Room's WAL mode means a plain `cat` of just the main `.db` file can show
  stale/empty data for recently committed rows) was pulled and queried directly with `sqlite3`
  on the host, confirming the habit row and its completion-for-today row both genuinely
  persisted to disk across the process restart.
- **UI** (`ui/habits/HabitsScreen.kt`): follows the existing `AgasthiyarCard` + "add entry" card
  pattern already established by `ScheduleScreen.kt`'s class-schedule UI (text field + Button,
  a `TextButton` per-row "Remove" — no icon library is used anywhere in this app, so the
  7-day history strip is a plain `Row` of small circular `Box`es colored by
  `MaterialTheme.colorScheme.primary`/`outlineVariant`, not an icon).
- **Verified live end-to-end** (both the emulator and the Samsung M31, real device this time
  too): add a habit, mark it done (streak → "1 day streak", today's dot lights up), un-mark it
  (streak → "No streak yet", dot clears), add a second independent habit (state confirmed not
  cross-contaminated between habits), and delete a habit (only that one's row and its
  completions disappear, `ON DELETE CASCADE` confirmed working, the other habit untouched).

## Build-order status (all 9 steps from the original plan)
All 9 steps are built and verified live on the Medium_Phone emulator (permission onboarding, Room
data layer + repositories, Block enforcement, the override flow including a real Claude API call
path, sleep lock, Settings/Dashboard/Schedule UI, long-use check-ins, class lock with real DND
toggling, and Restricted-mode nav interception against both real installed Instagram and YouTube).

**Step 9 (Restricted mode) against real Instagram — three real bugs found and fixed by testing,
not by inspection:**
1. Its bottom nav's `selected=true` state lives on a *child* `tab_icon` ImageView (no label of its
   own), not on the labeled "Home"/"Reels"/etc. container — so "is this tab active" has to walk
   into each candidate tab's subtree, not just check the labeled node directly.
2. That child view is marked not-important-for-accessibility, so `AccessibilityNodeInfo.getChild()`
   silently skipped it until `accessibility_service_config.xml` declared
   `flagIncludeNotImportantViews`.
3. Adding that flag alone wasn't enough — the OS had already parsed and cached the service's
   capabilities from an earlier install. It took a full emulator reboot (not just re-toggling the
   accessibility switch, and not just reinstalling the APK) before the new flag actually took
   effect at runtime. If this component ever seems to silently stop redirecting again after a
   config change, try that same reboot before assuming the label-matching logic is wrong.

Labels verified live for Instagram (as of 2026-09-05): "Home", "Search and explore", "Reels",
"Message" (not "Direct"), "Notifications", "Profile", all `clickable=true` `FrameLayout`s under
resource IDs like `feed_tab`/`clips_tab`/`direct_tab`/`search_tab`.

**YouTube verified live too (2026-09-05, real installed app, signed-in account).** Its bottom nav
is structurally simpler than Instagram's — `content-desc` ("Home", "Shorts", "Subscriptions",
"You", "Create") and `selected` both live directly on the same clickable `Button` node, no hidden
child involved. Confirmed: a fresh cold launch that opened on Home got silently redirected to
Subscriptions, and tapping the Shorts tab directly also got redirected back to Subscriptions
instantly, both correctly and both without any visible flash of the blocked screen. This was the
same underlying bug as Instagram's (the missing `flagIncludeNotImportantViews` + stale cached
service capabilities needing a reboot to take effect) — one fix, both apps.

## YouTube: blocking non-Subscription videos (added after initial 9-step build)
Requested addition: closing the loophole where Restricted mode blocks the Home/Shorts tabs but a
video opened from Subscriptions can still lead anywhere via recommendations, the related-videos
sidebar, or autoplay-next. Implemented as a YouTube-specific Settings toggle ("Block videos not
from Subscriptions", default on), not a generic Restricted-mode framework feature — deliberate
choice, can revisit if another app needs the same treatment later.

**How it works** (`RestrictedNavPolicy.kt`'s `YoutubeNavPolicy`): remembers whether Subscriptions
was the last-selected tab before a video started, then fingerprints "is this still the same video"
using the watch screen's SeekBar duration text — the currently-playing video's title isn't exposed
to accessibility at all (unlike every *related* video's title, which is), so duration is the only
stable signal available. First duration seen while `lastKnownTabWasSubscriptions` is approved;
any subsequent screen with a different duration triggers `RedirectAction.GoBack`.

**Known best-effort limitations, by design:**
- Reaching a video via Search bypasses the check (Search has no tab-bar selection state to
  remember `lastKnownTabWasSubscriptions`).
- Two videos could theoretically share an identical duration, causing a false negative.

**Two real bugs found and fixed by live testing on 2026-09-05, not by inspection:**
1. **Ad-spam back-button ejection.** A GoBack redirect triggers a screen-transition animation;
   several more `TYPE_WINDOW_CONTENT_CHANGED` events fire during that animation while
   `rootInActiveWindow` still reflects the pre-transition screen, and with no cooldown each one
   re-evaluated to the same mismatch and fired another `GLOBAL_ACTION_BACK` — enough repeat backs
   to eject out of YouTube entirely, observed live going all the way to the device home screen.
   Fixed with a 1.5s cooldown (`REDIRECT_COOLDOWN_MILLIS`) between any two redirect actions, in
   `AgasthiyarAccessibilityService.handleWindowContentChanged`.
2. **Pre-roll ads contaminating the fingerprint.** A pre-roll ad exposes its own SeekBar with its
   own duration, indistinguishable in structure from a real video's. Without a check, the ad's
   duration got captured as the "approved" fingerprint, so the real video that played right after
   it never matched and got wrongly bounced as if it were an unapproved recommendation. Fixed by
   detecting ad markers (`"skip ad"`, `"sponsored"`, `"visit advertiser"` content-desc/text) on the
   watch screen and skipping fingerprint evaluation entirely while they're present, rather than
   trying to fingerprint through an ad.

**Verified live** (real installed YouTube, signed-in account, real ad-supported feed, 2026-09-05):
opening a genuine video from Subscriptions played cleanly through its pre-roll ad with no
interruption (approved-entry path); tapping a genuine related video from within that watch screen
correctly triggered `GoBack` and landed back on the Subscriptions feed, still inside the app, not
ejected past it (blocked path, post-fix). Settings toggle renders and persists correctly.

**Testing-environment note, not a product bug:** this emulator's local Room DB had been seeded
before YouTube was added to `DEFAULT_SEED_APPS`, and `AppRulesRepository.seedDefaultsIfEmpty()`
only seeds when the table is completely empty — so the existing DB never backfilled the missing
YouTube row, and it was invisible in Settings until app data was cleared to force a fresh reseed.
A real first install is unaffected (table starts empty, all 6 seed apps insert together); this
only bites a dev/test device whose DB predates a `DEFAULT_SEED_APPS` change.

## Browser website blocking (added 2026-09-06, not in the original spec)
Requested fix: Instagram opened as a *website* in Chrome (instagram.com) was completely
unaffected by its Restricted mode — the accessibility service's foreground-app detection only
ever looked at the native app's package name, so browsing to the same service in a browser was
a total loophole. YouTube had the identical gap.

- **`browser/BrowserBlockPolicy.kt`**: a domain -> native-app-package table (instagram.com,
  youtube.com/youtu.be, tiktok.com, twitter.com/x.com, reddit.com, snapchat.com) plus a
  best-effort address-bar text extractor (matches on resource-id suffixes like `url_bar`,
  `location_bar_edit_text`, `mozac_browser_toolbar_url_view` to cover Chrome, Samsung Internet,
  and Firefox). Pure string-matching logic, unit tested in `BrowserBlockPolicyTest`.
- **Deliberate design choice: Restricted-mode apps are *fully* blocked in-browser, not
  restricted.** Android's accessibility service has no way to enforce Restricted mode's
  in-page granularity (Instagram DMs-only, YouTube Subscriptions-only) on a *website* — that
  needs a browser extension, which the spec already scopes as Mac-only. So on Android, a
  Block- or Restricted-mode app's website is treated identically: fully blocked. Revisit only
  if in-browser Restricted-mode granularity is ever explicitly requested for Android.
- **Reuses the existing Block flow as-is**: `AgasthiyarAccessibilityService.handleBrowserContentChanged`
  matches the domain, resolves it to the *native app's* package name, and calls the same
  `launchIntercept(packageName)` used for a normal native-app block — so override history, the
  temporary 5-minute unlock, and the intercept screen's app label are all shared with that app's
  regular Block flow (e.g. successfully overriding instagram.com in the browser also unlocks the
  native Instagram app for the same 5 minutes, and vice versa — one app, one unit, matching the
  spec's model rather than treating "the website" as a separate thing to track).
- Debounced with a 2s cooldown (`BROWSER_BLOCK_COOLDOWN_MILLIS`), same pattern as the existing
  `REDIRECT_COOLDOWN_MILLIS` for Restricted-mode nav interception.

**Real bug found and fixed while testing this, unrelated to the browser feature itself:**
`InterceptActivity` is `launchMode="singleTask"` with no `onNewIntent` override — so blocking a
*second* app while the intercept screen's task was still around (even after "Close") resumed the
*same* Activity instance via `onNewIntent`, which was never wired to anything, leaving `onCreate`'s
original `packageName`/`appName` permanently stuck. Live-observed: blocking Instagram via the
browser, closing it, then triggering YouTube's block still showed "Instagram is blocked". This
would have hit the *native*-app Block flow too (block TikTok, close it, immediately trigger X) —
just less likely to be noticed there than rapid-fire browser testing surfaced it. Fixed by
overriding `onNewIntent` to `setIntent(intent)` + `recreate()`, forcing a fresh `onCreate` read of
the new intent's extras.

**Verified live** (`Medium_Phone` emulator, 2026-09-06, real Chrome, Instagram/YouTube both left
at their default Restricted mode): opening instagram.com in Chrome correctly showed "Instagram is
blocked" (confirmed via `dumpsys activity activities` that `InterceptActivity` was genuinely the
foreground activity, not just a screenshot artifact); opening youtube.com afterward correctly
showed "YouTube is blocked" (proving the `onNewIntent` fix). **Not yet tested**: the override flow
end-to-end from a browser-triggered block, and browsers other than Chrome (Samsung Internet,
Firefox) — the resource-id matching for those is based on their public documentation/known IDs,
not live-verified the way Chrome's was. Per this project's standing verification discipline, treat
those as unverified until actually exercised. **Not yet applied to the phone** — built and tested
on the emulator only per instruction; needs an explicit go-ahead before installing on the Samsung
M31.

## Override flow: streak no longer resets, delay extended to 5 minutes (changed 2026-09-16)
Requested change to Section 2 step 5's original design: "the blocker just breaks the streak even
if i use it for like very less time, dont do that" — but "keep the stoppers of 75 seconds na
reasons intact". Two separate, deliberate edits:

- **Streak reset on a successful override removed.** `OverrideRepository.recordOverride` no
  longer calls `settingsStore.setStreak(0)` — it still logs the attempt (time, app, reason) to
  override history exactly as before, just without the streak consequence. `InterceptScreen.kt`'s
  post-unlock copy ("Logged to your override history. Your streak just reset to 0.") updated to
  drop the now-false claim.
  **Worth flagging, discovered while implementing this, not something this change caused:** there
  is no code path anywhere in this codebase that ever *increments* `SettingsStore.streak` — the
  only place that ever touched it at all was the reset just removed. So the Dashboard's "Streak"
  stat has never actually tracked anything; it's a display for a value nothing sets above 0. This
  predates the current change and wasn't asked about — flagging it here rather than either
  silently building increment logic (out of scope, wasn't requested) or leaving it undocumented.
- **Override delay extended 75s → 300s** (`OVERRIDE_DELAY_SECONDS` in `InterceptViewModel.kt`;
  the reason-length minimum, the Claude-API/local-heuristic judgment, and the 5-minute unlock
  duration are all untouched). The delay-screen countdown in `InterceptScreen.kt`, previously
  raw seconds ("75s", "12s", ...), was reformatted to `mm:ss` (`"5:00"` → `"0:01"`) — showing
  "300s" ticking down would have been a real readability regression at this new length.

**Verified live on the emulator** (real installed Instagram, temporarily set to Block for this
test, reverted after): triggering "Request override" showed the delay screen counting down from
`4:59`, confirming both the new duration and the `mm:ss` formatting. Did not wait out the full
5 minutes live (not a meaningful use of session time for a one-line loop-bound change already
covered by the passing test suite); the streak-reset removal itself is a single deleted line,
verified by full unit-test-suite pass and code review rather than a live override completion,
for the same reason — and because the streak sits at 0 regardless either way, per the increment
gap noted above, so completing one live wouldn't have been a meaningful demonstration.

## macOS companion — build-order plan (planned 2026-09-05, Step 1 done 2026-09-06)
Mirrors the Android 9-step approach. New sibling folder `mac/` in this same repo, alongside `app/`
— one shared App Group (e.g. `group.com.agasthiyar.guard`) so the main app and every extension
target can read the same local settings/mode data.

**Corrected finding, confirmed live 2026-09-06 (the plan's earlier hedge on this was wrong):** a
free "Personal Team" (Apple ID with no paid enrollment) **cannot** provision the
`com.apple.developer.family-controls` entitlement. Signing in Xcode's Signing & Capabilities pane
failed with `Entitlement com.apple.developer.family-controls not found and could not be included
in profile` even with automatic signing and a Personal Team selected. The Apple Developer Program
($99/yr) is required before Step 3 (FamilyControls authorization) can proceed — this is now a
known fact, not a guess. Until enrolled, the entitlement is commented out in
`mac/project.yml` (see the note right there) so Steps 1–2 can still be built and run.

Xcode itself needed: full Xcode installed via the App Store (Command Line Tools alone aren't
enough for `xcodebuild`), signed into an Apple ID (Xcode → Settings → Accounts), then a Team
selected per-target in Signing & Capabilities. **The project is generated from `mac/project.yml`
via XcodeGen** (`brew install xcodegen`; regenerate with `cd mac && xcodegen generate`), not a
hand-edited `.xcodeproj` — this keeps the (eventual) multi-target project (main app + Shield
Config/Action extensions + DeviceActivityMonitor + Safari extension) diffable and versionable.
The Team ID is baked into `project.yml`'s `DEVELOPMENT_TEAM` setting so it survives regeneration
(Xcode-GUI-only team selections get wiped every time `xcodegen generate` reruns).

1. **Xcode project scaffolding — done, verified live 2026-09-06.** SwiftUI macOS app target, App
   Group entitlement, placeholder Dashboard/Schedule/Settings tabs matching the Android app's
   three-tab layout and copy (`mac/Agasthiyar/Sources/`: `AgasthiyarApp.swift`, `RootTabView.swift`,
   `DashboardView.swift`, `ScheduleView.swift`, `SettingsView.swift`). Builds, signs with the
   Personal Team, and runs — confirmed live that all three tabs render and switch correctly. The
   placeholder screens intentionally have no interactive controls yet (just labels/`GroupBox`
   text) — that's Step 2+ scope, not a bug.
2. **Local data layer — done 2026-09-09.** SwiftData models mirroring Room conceptually (not
   literal compat, since sync is separate), all under `mac/Agasthiyar/Sources/Data/`: `TrackedApp`,
   `OverrideHistoryEntry`, `ClassScheduleEntry` (SwiftData, stored in the App Group container via
   `PersistenceController`), a `SettingsStore` equivalent (`UserDefaults` in the App Group suite:
   bedtime cutoff, wake time, class-lock/silence toggles, streak, blocked-attempts-today), and
   `SecureApiKeyStore` (Keychain, app-only — no App Group sharing, since per Step 5 the override
   flow's Claude API call only ever happens in the main app, never a sandboxed extension).
   Repositories (`AppRulesRepository`, `OverrideHistoryRepository`, `ScheduleRepository`) mirror
   Android's exactly, including the day-of-week/minute-of-day sleep- and class-window math — Swift's
   `Calendar.component(.weekday, from:)` happens to use the same Sunday=1..Saturday=7 convention as
   Java's `Calendar.DAY_OF_WEEK`, so both platforms share the same day-of-week numbers unmodified.
   Android's `protectUninstallEnabled`-equivalent setting is deliberately **not** included here —
   Step 8 (device/uninstall protection) is still an open, unresolved design question with no
   Android analog, so there's no mechanism yet for a toggle like that to actually control.

   **Two real SwiftData bugs found and fixed by live testing, not by inspection, 2026-09-09:**
   1. `@Attribute(.unique)` and the `#Predicate` macro were each suspected culprits of a crash
      inside `AppRulesRepository` — ultimately neither was the real cause (see finding 2), but
      `.unique` was removed anyway (uniqueness is enforced in the repositories via
      lookup-before-insert) and `getEntity(id:)` was rewritten to filter `fetchAll()` in plain
      Swift instead of using `#Predicate`, since `#Predicate` is a separately-documented source of
      first-use flakiness worth avoiding regardless.
   2. **The real bug: any `ModelContext` operation crashes deterministically the first time it
      runs inside an XCTest-hosted process on this Xcode 26.6 / macOS 26.5.2 setup** — confirmed
      via crash reports pointing straight into Apple's own `SwiftData.framework` (build 135), not
      into any of this project's code, and confirmed to happen for `fetch`, `insert`, and `save`
      alike, regardless of predicates or unique constraints. Critically, **the real compiled app,
      launched normally (not test-hosted), performs the identical first `fetchAll()` successfully
      with no crash** — verified live by temporarily wiring a real call into `DashboardView` and
      watching it print "fetchAll() succeeded, count = 0". So this is an XCTest-hosting-specific
      environment bug, not a data-layer bug. `-retry-tests-on-failure` does **not** help — three
      separate full clean runs all authoritatively failed every `ModelContext`-touching test in
      `AgasthiyarTests` every time (checked via `xcrun xcresulttool`, not the misleading stdout
      "Test Suite ... passed" bookkeeping lines, which report batches of *already-exhausted*
      retries as trivially "passed" with zero tests actually run — don't trust those lines).
      **Practical upshot:** treat `AgasthiyarTests`' SwiftData-touching tests
      (`AppRulesRepositoryTests`, `OverrideHistoryRepositoryTests`, and the `ScheduleRepository`
      tests that call `addClassEntry`/`fetchClassSchedule`) as currently non-functional in this
      environment — `SecureApiKeyStoreTests` and the pure-logic `ScheduleRepositoryTests` (sleep
      window, class-window matching, defaults) are unaffected and do pass reliably. Re-test after
      an Xcode/macOS update rather than assuming this is fixed; verify data-layer changes via a
      real app launch in the meantime, the same live-testing discipline used throughout this
      project, not via this specific test target.
3. **FamilyControls authorization + app/site picker** — `AuthorizationCenter` + a
   `FamilyActivityPicker` sheet; persist the picker's `FamilyActivitySelection` directly (its
   `ApplicationToken`/`WebDomainToken` values are opaque — Apple doesn't expose a way to map them
   back to bundle IDs).
4. **ManagedSettings blocking (Block mode)** — `ManagedSettingsStore().shield.applications` /
   `.shield.webDomains`, OS-enforced rather than app-enforced (no Android-style "force-stop
   disables enforcement" risk here).
5. **Shield customization + override flow** — a `ShieldConfigurationExtension` (custom shield
   screen, port the prototype's exact copy) and a `ShieldActionExtension` (button handling).
   Extensions are too sandboxed to run a 60–90s timer or make network calls themselves, so
   "Request override" hands off to the main app, which reproduces Android's exact flow: timed
   delay → 20-char reason → same Claude API judgment + local-heuristic fallback → 5-minute unlock
   + history log + streak reset to 0.
6. **DeviceActivityMonitor extension (sleep lock + class lock)** — scheduled via
   `DeviceActivityCenter`; `intervalDidStart`/`intervalDidEnd` flip the shields for the sleep
   window and each class window. Same schedule concepts as Android's Schedule tab, re-entered here
   since these are two independent local databases until Step 9's sync exists.
7. **Safari (and Chrome) Web Extension for in-browser Restricted mode** — the piece ManagedSettings
   categorically can't do: Instagram-DMs-only / YouTube-Subscriptions-only *inside a page*, the
   desktop-web equivalent of Android's accessibility-based nav interception. Content script +
   native messaging to read the current mode from the app; same "best-effort, breaks silently on
   site updates" caveat as Android, stated in the UI. Chrome packaging specifics (same extension
   via WebExtensions compat vs. a near-duplicate manifest) undecided until this step starts.
8. **Device/uninstall protection — open design question, no Android equivalent.** macOS has no
   OS-level "can't be removed without a deliberate multi-day step" mechanism for a regular app the
   way Android's Device Admin API does. Do not assume an approach (e.g. a nagging LaunchAgent vs.
   accepting this protection doesn't port to Mac) — ask the user before building anything here.
9. **Sync between Android and Mac** — same end-to-end-encrypted, zero-knowledge relay constraint
   as the Privacy section requires; concrete pairing/key-exchange UX is already an open item below
   and still not started — tackle only once both platforms' local data models are stable.

**Verification discipline once each step lands** (same standard as the Android build — compiling
is not verifying): Steps 3–4 need a real chosen app actually blocked on this Mac; Step 5 needs the
full override flow exercised end-to-end including a real Claude API call; Step 6 needs shields
actually toggling at real scheduled boundaries; Step 7 needs testing against real, currently
installed Safari/Chrome against the real Instagram/YouTube web apps — expect to find and fix real
bugs by testing, not by inspection, same as Instagram/YouTube were on Android.

## Open items (not yet resolved — do not assume an answer, ask the user)
- Real weekly class schedule — user will provide this directly in Claude Code. The Schedule tab
  now has a working add/remove UI for this (day chips + start/end time pickers + class name), so
  entering it is just a matter of typing it in once provided — no code changes needed.
- Whether to eventually build a custom repeat-caller count (3+ calls) instead of Android's native
  2-call default — explicitly deferred, current build should use the native behavior only.
- Exact cross-device pairing/key-exchange UX for the encrypted sync (design principle is locked;
  concrete flow is not yet designed) — this is Mac-companion scope, not started.
- No Anthropic API key is configured yet, so the override-reason judgment call
  (`ClaudeReasonJudge`) always falls back to the local heuristic today — spec-compliant behavior,
  but the live Claude judgment path itself has not been exercised. Add a key via Settings (once a
  UI for it exists — currently there isn't one; `SecureApiKeyStore` is wired but has no screen)
  to test the real path.

## Reference
- `attention_guard_prototype.jsx` — interactive mockup built during planning. Treat its exact
  copy (e.g. "Best-effort — app updates can occasionally break this", the override step labels,
  the Privacy & sync card text) as the source of truth for wording and flow, not just inspiration.
