# Changelog

Changes to the Iron Protocol Android app, newest first.

## 2026-12-20

From the "Iron protocol updates" list.

- **Pushups replace DB Floor Press (Thursday PM):** swapped `thu_pm_floorpress` for `thu_pm_pushup` (`Pushups`, `3×8–12`, `optionalWeight: true`, 1s deep bottom pause on stands) using a new ID so lift history stays clean, removed unused `floor_press` SVG/animation, and flipped Thursday Express so it runs `Decline Pushups` after AM `Tempo Pushups` and flat `Pushups` when morning work wasn't done.
- **Recovery-day Greasing the Groove (GtG):** added an optional tap-to-count check-in row on **Wednesday** (`Pull-up practice (GtG)`, 4–5 × 3 crisp reps, 2+ hr apart) and **Sunday** (`Pushup practice (GtG)`, 4–5 × 8–10 crisp reps, 2+ hr apart) with automatic lighter-week and low-readiness (`≤ 5/9`) skip hints, History day logging, Guide notes, and AI review visibility — without adding CNS lifting strain or marking Recovery days incomplete when skipped.
- **Recovery-day GtG notifications (every session):** added per-set Android notifications (`Set 1 of 5` through `Set 5 of 5`, spaced 2 hours apart from a configurable start time — default `09:00` in **Settings → Reminder times**) on Wednesday (`Pull-up GtG`) and Sunday (`Pushup GtG`), complete with a one-tap **Log set** action button, **Snooze 10 min**, 1 gentle re-ping, reboot rescheduling, and automatic skip/cancel on lighter weeks, low readiness (`≤ 5/9`), dynamic rest days, or once `5/5` sets are logged.
- **Goal & nutrition alignment:** updated target weight from `68.6 kg` to `70 kg` (~12% body fat, 0.20–0.30 kg/week lean gain) and protein target from `100–125 g` to `115–135 g` across Guide and the AI review payload.

## 2026-12-18

From the "Iron protocol updates" list.

- **Express exercise selection & biomechanics order:** removed high-concentration / low-ROI exercises under fast fatigue (Single-Leg RDLs, Ab Rollouts, Barbell Hip Thrusts, and Overhead DB Tricep Extensions) and reordered each day so the hardest / most stabilizer-sensitive lifts run fresh:
  - **Mon:** `Pullup → (O) Barbell Rows → Hanging Leg Raises` (~11 min), or `Chin Ups → (O) Barbell Rows` (~8 min) after AM pull-up/core work.
  - **Tue:** `Bulgarian Split Squats → Squats` (~11 min — harder unilateral quad/glute lift fresh, bilateral squats finisher).
  - **Thu:** `Barbell OHP → Decline Pushups` (or `DB Floor Press` after AM Tempo Pushups) `→ DB Lateral Raises → Bodyweight Tricep Extensions` (~14 min).
  - **Fri:** `Pullup → Squats → (U) Barbell Rows` (~12 min), or `Squats → (U) Barbell Rows → Barbell Bicep Curls` (~11 min) after the AM Pull-Up Pyramid.
  - **Sat:** `Tempo Pushups → Lean-Away 1-Arm DB Lateral Raise → Supinated Alternating DB Curls → Bodyweight Tricep Extensions` (~13 min).
- **Express preview:** added a `Pyramid` (`1-2-3-max`) badge for `Bodyweight Tricep Extensions` in the Express preview card.
- **Persistent AI review history & continuity:** generating a new AI review now appends to a saved history per month (backward-compatible with earlier single-review entries and backups) instead of overwriting, adds a collapsible **Previous reviews** drawer inside Report, and feeds both the previous month's report summary and prior saved reviews (up to 4 earlier months + up to 2 earlier reviews from the same month) into Gemini so each review builds on past coaching advice.

## 2026-12-14

From the "Iron protocol updates" list.

- **Hidden Express (compressed) workouts:** kept Today strictly `Morning | Evening` so Express never distracts from the full workout. Express is tucked inside the **Start Session** flow — offered quietly via **Short on time?** on the Readiness screen (or top-right of Step 1 when Readiness is already done), opening a clean preview sheet (`~8–15 min` on lifting days, `~4 min` on recovery days) before you switch.
- **Strict primary focus + myo-rep conversion:** every day's Express plan sticks strictly to its 2–3 core focus movements (e.g. Tuesday Legs = Squats, Single-Leg RDLs and Bulgarian Split Squats only — zero arms or delts) and converts straight sets into myo-reps (1 activation set + 3 failure mini-sets with 15s breaths and 1 fast 65% × 6 warm-up) while keeping working weights, PRs, progression and separate mode rep defaults intact.
- **Morning-aware adaptation:** checks morning exercises already completed today and avoids repeating them — swapping Pull-Ups for Chin-Ups and dropping Ab Rollouts on Monday after morning pull-up/core work, swapping Decline Pushups for DB Floor Press on Thursday after morning Tempo Pushups, swapping Friday Pull-Ups for Barbell Hip Thrusts after the morning Pull-Up Pyramid, and picking remaining undone holds on Wednesday/Sunday recovery days.

## 2026-12-12

From the "Iron protocol updates" list.

- **Fix: manual weight entry on every exercise.** Warm-up weights can now be tapped and keyed in directly (as well as stepped with − / +), weight inputs across active sets, warm-ups and History edits use Android-friendly decimal input so any decimal weight can be typed cleanly, and bodyweight strength moves (Tempo Pushups, Pike Pushups, Single-Leg Glute Bridges, Hanging Leg Raises) support optional added weight.
- **Band External Rotations:** Thursday morning external rotations switched from dumbbells to a resistance band (`Band` kit, no kg load), with an updated band-tension focus animation.
- **Bodyweight Tricep Extensions spacing:** replaced Side Plank Hip Lifts with the 1-2-3-max Bodyweight Tricep Extension pyramid on Tuesday and Friday mornings (removing Saturday AM → PM overlap and the evening pyramid slots).
- **Tuesday balance & Suitcase March:** moved Offset DB Suitcase March from Tuesday evening to Tuesday morning (paired with Dead Bugs) to keep lateral-core work consistent and trim Tuesday evening to ~38 min; replaced Single Leg Calf Raises with DB Lateral Raises on Tuesday evening (after the 2:30 leg rest post-Squats).
- **Chest & quad progression:** added DB Floor Press (`3×8–12`) to Thursday evening alongside deficit pec-stretch cues on Decline & Tempo Pushups, and added Barbell Squats (`3×10–15`) to Friday evening for 2×/week quad stimulus.
- **Calf & Achilles durability:** updated Wednesday and Sunday Downward Dog cues, animation, and Saturday run guidance to emphasize slow alternating 2s heel presses.
- **Renames:** "Floor/Wall Scapular Slides" is now "Wall Scapular Slides"; "Weighted/Tempo Pushups" is now "Tempo Pushups".

## 2026-12-09

- **Fix: partial Health Connect permissions.** If exercise/distance permissions are granted without weight/body fat permissions, Settings now shows a partial-sync status and keeps the manual Sync button enabled instead of hiding it.
- **Fix: cold-start `+15s` rest sync.** Reopening the app after a process kill now forwards any active extended rest alarm (`window.onRestEnd`) once the page finishes loading.
- **Hardening:** `RescheduleReceiver` now checks `intent.action` against expected system broadcasts before rescheduling alarms.
- **Docs:** added `README.md` and aligned notification sub-text wording in `DESIGN.md` with `IronNotifications.kt`.

## 2026-12-07

From the "Iron protocol updates" list.

- **Exercise focus animations:** every exercise in Session mode (including warm-ups and mobility holds) now shows a small animated diagram and optimal-gains focus cue highlighting the exact movement path, tempo, pause or brace to focus on. Respects reduced-motion settings.
- **Fix: History tab day selector.** All day tiles now render as full-width buttons in the 28-day grid (preventing clickable tiles from shrinking or misaligning), touch taps keep the lime selection ring instead of losing it to `:hover`, edits and tab switches keep the selected day in sync with fresh archive data, partially finished days no longer show as complete, empty days confirm selection cleanly, and `‹` / `›` buttons let you page through earlier 28-day windows.
- **Failure rep colours:** sets done to failure (myo-rep mini-sets and pyramid max rungs) now display their rep counter, caption, steppers, rest-screen "Up next" preview, summary, History log reps and edit labels in coral-orange (`#ff7a45`) so they stand out immediately from targeted/set reps.

## 2026-12-05

From the "Iron protocol updates" list.

- **Renames:** Rest days are now Recovery days; "Chest & Arms" is now "Chest, Shoulders & Arms".
- **Bodyweight Tricep Extensions:** added as a 1-2-3-max pyramid at the end of both arm evenings (Thursday and Saturday). Forearms start flat, and you press up through the palms until the elbows leave the floor.
- **Overhead press on the barbell:** Thursday's dumbbell press is now the Standing Barbell Overhead Press, with barbell plate steps.
- **Hip thrusts:** Barbell Floor Glute Bridges are now Barbell Hip Thrusts, with the upper back on a bench.
- **Fix: continuing a half-finished exercise.** Ending a session part-way saves the sets done ("1 of 3 sets"), and continuing starts at the next set instead of set 1. Progression waits until the exercise is finished.
- **Warm-up weights can be changed:** − and + on every warm-up set step one plate.
- **Fix: "Lighter today" can be undone** from the notice on Today.
- **Edit logged sessions:** in History, tap a day, then the pencil on an exercise to fix its weight and reps. If it's that exercise's latest entry, the next session starts from the corrected numbers.
- **Fix: notifications no longer show "Iron Protocol" twice** in the header.

## 2026-12-01

From the "Iron protocol updates" list.

- **Icon and design language:** added `DESIGN.md`, the app's design rules ("The Training Log"), covering screens, notifications and the icon. Google Fit still shows a poster icon, because another Play Store app uses the same package name (`com.ironprotocol.app`); the package name was kept on purpose.
- **Notifications:**
  - branded with the lime accent, the app icon and the app's own chime and vibration;
  - session reminders name the session;
  - Start session / Log scan / Open report and Snooze 10 min buttons;
  - ignored reminders ping again at +10, +20 and +30 min;
  - +15s on the lock-screen rest countdown.
- **Walks:** the walk row shows today's distance from Health Connect and ticks itself at 5 km. Unticking it by hand sticks.
- **Fix: workout lost after leaving the app.**
  - The open session is saved after every step and reopens on the same step with the timer running (same day).
  - The app always reopens as a single window.
- **Leg rests:** 2:30 before the next exercise after any leg exercise (was 1:45, or 1:00 in the morning).
- **Barbell squats and calf raises:** squats and single-leg calf raises use the barbell and its plate steps. Squats have no warm-up sets.
- **Calf raise cue:** 2s squeeze at the top, full stretch at the bottom.

## 2026-11-30

- Weigh-ins (weight and body fat) sync from Health Connect, via Google Fit from the OKOK scale.
- Body tab redesign:
  - metric tiles with arrows;
  - 1M / 3M / All chart range;
  - lean, fat and per-month numbers;
  - composition tiles;
  - a compact log.
- Settings redesign:
  - grouped rows with icons;
  - Health Connect status and sync;
  - a notifications switch with reminder times;
  - the AI API key;
  - backup rows.
  - Calendar export removed.
- Report: day bars for the month, the month's body chart, and trend lines for lifts.
- Phone notifications for rest ends and reminders, with on-time alarms and rescheduling after reboot.
- App icon (lime dumbbell) and a UI/UX pass:
  - in-app dialogs;
  - larger touch targets;
  - pressed states;
  - shorter text.
- Fixes:
  - one signing key for every build, so updates install over the app;
  - Health Connect runs re-importing or duplicating;
  - edge-to-edge layout on Android 15;
  - a workout entry in Health Connect losing the first half of a continued session;
  - the backup date set when a save was cancelled;
  - Health Connect errors shown as "unavailable";
  - the back button breaking after leaving the app;
  - backup files greyed out in the picker;
  - "Rest over" staying in the notification shade.
