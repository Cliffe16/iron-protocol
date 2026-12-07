---
name: Iron Protocol
description: A personal training log for one lifter: sessions, runs, walks and body scans on a phone.
colors:
  graphite: "#09090b"
  surface-1: "#141417"
  surface-2: "#1f1f23"
  surface-3: "#2c2c32"
  ink: "#f7f7f8"
  muted: "#a6a6ae"
  faint: "#82828b"
  lime: "#c6f24e"
  lime-ink: "#111500"
  up-green: "#34d399"
  down-red: "#f87171"
  amber: "#fbbf24"
  record-gold: "#f59e0b"
  failure-orange: "#ff7a45"
  chart-weight: "#3987e5"
  chart-fat: "#d95926"
  chart-muscle: "#199e70"
typography:
  display:
    fontFamily: "-apple-system, BlinkMacSystemFont, Segoe UI, Roboto, sans-serif"
    fontSize: "31px"
    fontWeight: 800
    lineHeight: 1.1
    letterSpacing: "-0.03em"
  headline:
    fontFamily: "-apple-system, BlinkMacSystemFont, Segoe UI, Roboto, sans-serif"
    fontSize: "30px"
    fontWeight: 800
    lineHeight: 1.15
    letterSpacing: "-0.03em"
  title:
    fontFamily: "-apple-system, BlinkMacSystemFont, Segoe UI, Roboto, sans-serif"
    fontSize: "16px"
    fontWeight: 700
    lineHeight: 1.3
  body:
    fontFamily: "-apple-system, BlinkMacSystemFont, Segoe UI, Roboto, sans-serif"
    fontSize: "15.5px"
    fontWeight: 500
    lineHeight: 1.45
  label:
    fontFamily: "-apple-system, BlinkMacSystemFont, Segoe UI, Roboto, sans-serif"
    fontSize: "12.5px"
    fontWeight: 600
    lineHeight: 1.3
  metric:
    fontFamily: "-apple-system, BlinkMacSystemFont, Segoe UI, Roboto, sans-serif"
    fontSize: "21px"
    fontWeight: 750
    lineHeight: 1.15
    letterSpacing: "-0.02em"
    fontFeature: "tnum"
rounded:
  sm: "8px"
  md: "12px"
  lg: "14px"
  xl: "16px"
  pill: "99px"
spacing:
  xs: "4px"
  sm: "8px"
  md: "12px"
  lg: "16px"
  xl: "22px"
components:
  button-primary:
    backgroundColor: "{colors.lime}"
    textColor: "{colors.lime-ink}"
    rounded: "{rounded.lg}"
    padding: "15px"
  button-secondary:
    backgroundColor: "{colors.surface-2}"
    textColor: "{colors.ink}"
    rounded: "{rounded.lg}"
    padding: "15px"
  card:
    backgroundColor: "{colors.surface-1}"
    rounded: "{rounded.lg}"
    padding: "16px"
  settings-group:
    backgroundColor: "{colors.surface-1}"
    rounded: "{rounded.xl}"
  settings-row:
    height: "60px"
    padding: "10px 12px 10px 14px"
  metric-tile:
    backgroundColor: "{colors.surface-2}"
    rounded: "{rounded.md}"
    padding: "10px 12px"
    typography: "{typography.metric}"
  input:
    backgroundColor: "{colors.surface-2}"
    textColor: "{colors.ink}"
    rounded: "{rounded.md}"
    padding: "10px 12px"
  tab-active:
    textColor: "{colors.lime}"
---

# Design System: Iron Protocol

## Overview

**Creative North Star: "The Training Log"**

Iron Protocol is a quiet graphite notebook that one person opens between sets, often sweaty, often one-handed. The page stays dark and still; lime marks only the next thing to do, and numbers carry the story. Words appear when a number or an icon can't say it.

Density is moderate: one clear action per screen, numbers set large in tiles, everything else in calm grey. The same rules reach outside the WebView: the launcher icon, the status-bar icon and every notification share the lime-on-graphite dumbbell, the lime accent and the Iron Protocol chime.

**Key Characteristics:**
- Graphite surfaces stepped by lightness, no shadows on cards.
- One lime action per screen; lime also marks "today" and the active tab.
- Change is shown with ▲/▼ arrows: green up, red down, no colour when unchanged.
- Gold is reserved for personal records.
- Short labels; status as a coloured dot plus two or three words.

## Colors

A near-black graphite base with one acid-lime voice and a small set of meaning colours.

### Primary
- **Lime** (`lime`): primary buttons, the active tab, today's marker, the current exercise, switches that are on, and the notification accent. The ink on lime is `lime-ink`.

### Neutral
- **Graphite** (`graphite`): page background and the icon's background.
- **Surface 1–3** (`surface-1`, `surface-2`, `surface-3`): cards and groups, then tiles and inputs, then pressed or selected segments.
- **Ink / Muted / Faint** (`ink`, `muted`, `faint`): primary text, secondary text, labels and hints.

### Meaning colours
- **Up green** (`up-green`) and **Down red** (`down-red`): every delta, including body fat. Also "connected/on" and "blocked/failed" status dots.
- **Amber** (`amber`): needs attention (due, late alerts, reset).
- **Failure orange** (`failure-orange`): reps meant to be done to failure (myo-rep mini-sets and pyramid max rungs), distinguishing them from white targeted/set reps.
- **Record gold** (`record-gold`): PR days, PR tags, record bars. Nothing else.
- **Chart series** (`chart-weight`, `chart-fat`, `chart-muscle`): weight, fat mass and muscle lines, always labelled at the line end.

**The One Voice Rule.** Lime appears on at most one call to action per screen; everything else that is interactive is grey until pressed.

**The Up Is Green Rule.** Green means the number went up and red means it went down, whatever the measure. An unchanged value gets no colour and no arrow.

**The Gold Is Earned Rule.** Gold only ever marks a personal record.

## Typography

**Font:** the phone's system sans (`-apple-system, Segoe UI, Roboto, sans-serif`), one family throughout.

**Character:** heavy, tight display weights for titles and numbers; plain medium weight for everything else. Numbers always use tabular figures.

### Hierarchy
- **Display** (800, 31px, -0.03em): page titles (History, Settings) and the day name on Today.
- **Headline** (800, 30px): the exercise name inside a session; 76–88px for the rep and timer numbers.
- **Title** (700, 16px): card and row titles.
- **Body** (500, 15.5px): list rows and settings rows.
- **Label** (600, 12.5px, sentence case): tile labels, group labels, hints. Never all caps.
- **Metric** (750, 21px, tabular): values in metric tiles.

**The Number Leads Rule.** When a screen reports a measure, the number is the largest text on its tile; its label sits above it in Label size.

## Layout

Single column, max 560px, 16px side gutters, bottom tab bar of four (Today, History, Guide, Settings) with a fixed primary button above it on Today. Cards stack with 14px gaps; settings use grouped rows with 22px between groups and a short sentence-case label above each. Metric tiles sit three across (two across for composition). Touch targets are at least 44px; settings rows are 60px.

## Elevation & Depth

Flat. Depth comes from stepping surface lightness (graphite → surface 1 → 2 → 3) and 1px hairlines (`rgba(255,255,255,0.06–0.08)`), not shadows. The only glow is the soft lime shadow under the primary button and the gold glow on record days.

**The Flat By Default Rule.** Cards and groups never get drop shadows; a new layer is a lighter surface.

## Shapes

Gently rounded throughout: 14px cards and buttons, 16px settings groups, 12px tiles and inputs, 8–10px small controls, full pills for switches and chips. Icons are 2px-stroke line icons with round caps on a 24px grid, sitting in 32px rounded tiles in settings rows.

## Components

### Buttons
- **Primary:** lime fill, lime-ink text, 800 weight, 14px radius, full width; presses scale to 0.98.
- **Secondary:** surface-2 fill with a hairline edge, ink text, 700 weight.
- **Danger:** red fill, only inside confirmation dialogs.
- **Icon button:** 44px square, grey icon, surface-2 when pressed; spins while syncing.

### Metric tiles
Surface-2 tiles: label, big tabular value with a small unit, then a ▲/▼ chip in green or red. If the value is older than the newest reading, its date shows in faint text beside the chip.

### Settings rows
Icon tile, title, one-line status, then a chevron, switch or small lime "Fix"/"Allow" button. Status uses a 7px dot: green on, amber attention, red blocked.

### Inputs
Surface-2 fill, hairline border, 10–12px radius, 16px text so phones don't zoom.

### Navigation
Bottom tab bar on translucent graphite with blur; active tab in lime, others faint. Segmented controls use surface-1 tracks with a surface-3 selected segment.

### Charts
Thin 2px lines, end labels instead of legends where possible, tap bands with a readout above the chart. Day bars use lime (done), faded lime (partly), gold (record), a white dot above for a run and a lime dot below for a walk.

### Notifications and icon
- **Launcher icon:** lime dumbbell on graphite (adaptive, with monochrome layer).
- **Status-bar icon:** the same dumbbell as a white silhouette.
- **Notifications:** lime accent colour, the launcher icon as the large icon, "Iron Protocol" as the sub-text, the Iron Protocol two-note chime, and a short vibration (180–120–180 ms). Titles name the session ("Evening · Back & Core"); text is one short line. Reminders carry one action that does the job (Start session, Log scan, Open report) plus Snooze 10 min; the lock-screen rest countdown carries +15s.

## Do's and Don'ts

### Do:
- **Do** show change with an arrow and colour, not a sentence.
- **Do** keep one lime action per screen.
- **Do** put status in a dot plus two or three words.
- **Do** use the dumbbell, the lime accent and the chime on anything the app shows outside itself.
- **Do** use tabular figures for every number.

### Don't:
- **Don't** add per-day or per-category colours; the user rejected them.
- **Don't** use purple or periwinkle accents; they read as AI-made.
- **Don't** use gold for anything but records.
- **Don't** write hints that repeat what an icon, colour or layout already says.
- **Don't** use all-caps labels or emoji as icons.
