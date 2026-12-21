---
version: alpha
name: Azure Fanfold
description: "A bright, friendly, almost stationery-clean iOS style: pure white canvas, heavy black SF Pro headlines, and one vivid azure that does all the talking. Notes are white cards that fan out like a hand of index cards, each carrying a tiny azure-to-grey waveform. A full-width azure capsule plus a round '+' button float at the bottom, pointed at by a handwritten caption and a hand-drawn squiggle arrow."
colors:
  primary: "#0A7CFF"
  accent: "#86E3A6"
  light:
    canvas: "#FFFFFF"
    surface: "#FFFFFF"
    tint: "#E4F0FF"
    tint-soft: "#F2F7FF"
    bar-idle: "#CFE3FF"
    field: "#EFEFF1"
    skeleton: "#E6E6E9"
    hairline: "#E2E2E6"
    ink: "#0B0B0D"
    text: "#2C2C30"
    secondary: "#7C7C82"
    tertiary: "#A9A9AF"
    blue: "#0A7CFF"
    blue-deep: "#0667DB"
    mint: "#86E3A6"
    mint-ink: "#0C5B2C"
  dark:
    canvas: "#0B0B0D"
    surface: "#18181B"
    tint: "#10294A"
    tint-soft: "#111A27"
    bar-idle: "#1D3A63"
    field: "#1F1F23"
    skeleton: "#2A2A2F"
    hairline: "#2C2C31"
    ink: "#F5F5F7"
    text: "#DEDEE3"
    secondary: "#98989F"
    tertiary: "#6A6A71"
    blue: "#2B8FFF"
    blue-deep: "#7DB8FF"
    mint: "#1F6B3C"
    mint-ink: "#B5F2CB"
typography:
  display: { fontFamily: SF Pro, fontSize: 34px, fontWeight: 700, lineHeight: 1.1, letterSpacing: -0.9px }
  figure: { fontFamily: SF Pro, fontSize: 50px, fontWeight: 700, lineHeight: 1.0, letterSpacing: -1.8px }
  card-title: { fontFamily: SF Pro, fontSize: 18px, fontWeight: 700, lineHeight: 1.2, letterSpacing: -0.3px }
  section: { fontFamily: SF Pro, fontSize: 15px, fontWeight: 600, lineHeight: 1.2 }
  lede: { fontFamily: SF Pro, fontSize: 16.5px, fontWeight: 400, lineHeight: 1.35 }
  body: { fontFamily: SF Pro, fontSize: 15.5px, fontWeight: 400, lineHeight: 1.4 }
  button: { fontFamily: SF Pro, fontSize: 17px, fontWeight: 600, lineHeight: 1.0 }
  meta: { fontFamily: SF Pro, fontSize: 13.5px, fontWeight: 400, lineHeight: 1.3 }
  chip: { fontFamily: SF Pro, fontSize: 13px, fontWeight: 600, lineHeight: 1.0 }
  script: { fontFamily: Bradley Hand, fontSize: 19px, fontWeight: 700, lineHeight: 1.0 }
rounded:
  upgrade-pill: 9px
  field: 12px
  tile: 18px
  fan-card: 20px
  card: 22px
  chip: 9999px
  button: 9999px
spacing:
  margin: 20px
  card-padding: 18px
  card-gap: 14px
  section-gap: 24px
  button-height: 56px
  button-gap: 10px
  field-height: 40px
  chip-height: 26px
  bottom-inset: 130px
---

## Project overrides

- This is a native Android app. Use Jetpack Compose and Material 3 components, Android system sans typography, and native touch behavior; do not reproduce iOS chrome.
- Support light and dark schemes. Light is the persisted default; users can switch to the supplied Azure Fanfold dark palette in Settings.
- Keep DueSoon's bottom navigation buttons for Assignments, Classes, and Settings in compact layouts. Retain Android adaptive navigation rail on expanded widths.
- Preserve DueSoon's assignment tracking, filters, completion actions, and navigation. Replace the meeting-notes waveform identity with clear deadline and course information.
- Use Android's 48dp minimum touch targets and safe drawing insets.

# Design System: Azure Fanfold (iOS)

All dimensions are iOS points (front matter writes `px`; 1px = 1pt). Reference device: iPhone 17 Pro, 402pt wide. The sample product is "Jotwell", a fictional AI meeting-notes app.

## 1. Visual Theme & Atmosphere

Azure Fanfold feels like a fresh pad of white paper with one blue pen on it. The canvas is **pure white** (`#FFFFFF`) from edge to edge, with no tinted background and no gradient wash. Everything that matters is either black ink (`#0B0B0D`, heavy SF Pro) or **one vivid azure** (`#0A7CFF`). There is no second brand colour; a small mint pill (`#86E3A6`) appears only for good news.

The signature move is **the fan**: notes are white cards with soft, slightly blue-tinted shadows, and on the cover three of them are fanned like a hand of index cards. Two cards sit behind, rotated about −7° and +6°, showing only their titles; the front card is upright and complete. Every note card carries a **miniature waveform**: thin capsule bars that are azure up to the played position and pale grey after it. That waveform is the product's identity mark and replaces any photo or illustration.

The second signature is the **floating action pair**: a full-width azure capsule ("Record a Jot") beside a 56pt azure circle with a `+`. On the cover it is introduced by a handwritten "Tap to record" caption, tilted a few degrees, and a hand-drawn azure squiggle arrow. The handwriting is the only informal element and it is used once.

**Key Characteristics:**
- Pure white canvas `#FFFFFF`; no tinted or grey page background
- One azure `#0A7CFF` for buttons, waveforms, highlighted words and bullets
- Heavy black SF Pro 700 headlines with tight negative tracking; the last words of the cover headline switch to azure
- White note cards, 20–22pt continuous radius, shadow `#1B3A6B 13% / r22 / y12` on the fan, `black 7% / r18 / y8` in lists
- Fanned stack: 3 cards, back cards rotated −7° / +6° and offset, over a blurred pale-azure ellipse
- Mini waveform: 2.5pt capsule bars, 2.5pt gap, azure played / `#E6E6E9` unplayed
- Pale azure chips (`#E4F0FF` fill, `#0667DB` label), full capsule, 26pt tall
- Floating 56pt azure capsule + 56pt azure circle, each with an azure 28% glow shadow
- Handwritten caption + squiggle arrow, once per flow
- Grey rounded search field `#EFEFF1`, 12pt radius, 40pt tall

## 2. Color Palette & Roles

### Ink & action
- **Ink** `#0B0B0D`: titles, card titles, figures, toolbar glyphs.
- **Text** `#2C2C30`: summaries and key points.
- **Secondary** `#7C7C82`: timestamps, durations, ledes, placeholder text.
- **Tertiary** `#A9A9AF`: inactive weekday labels, unchecked task rings, completed task text.
- **Azure** `#0A7CFF`: every primary button, played waveform bars, bullet dots, today's chart bar, checked task circles, the highlighted phrase in a headline.
- **Azure Deep** `#0667DB`: label colour on pale azure chips, for contrast.

### Surfaces
- **Canvas / Surface** `#FFFFFF`: page and cards share the same white; cards separate by shadow and a 0.5pt `#E2E2E6` hairline at 70%.
- **Tint** `#E4F0FF`: chip fills, icon wells, due-date pills.
- **Tint Soft** `#F2F7FF`: stat tiles and the audio player card, which are flat and shadowless.
- **Bar Idle** `#CFE3FF`: non-today chart bars and unplayed bars inside the player.
- **Field** `#EFEFF1`: search field, segmented control track, range picker.
- **Skeleton** `#E6E6E9`: placeholder text lines on the cover card and unplayed list waveforms.

### Accent discipline
- **Mint** `#86E3A6` with `#0C5B2C` label: positive deltas only, one per screen.
- No red, orange or purple. Urgency is expressed with weight and azure, not with warning colours.
- Speaker and category series use azure at 100%, 62%, 36% and 18% opacity instead of new hues.

Contrast: Ink on Canvas 19.6:1; Azure Deep on Tint 4.9:1; white on Azure 3.9:1, so button labels stay at 17pt semibold or larger.

## 3. Typography & Hierarchy

| Role | Font | Size | Weight | Tracking | Use |
|---|---|---|---|---|---|
| Display | SF Pro | 34pt | 700 | −0.9 | Screen titles, cover headline (33pt, centred) |
| Figure | SF Pro | 50pt | 700 | −1.8 | The single hero number on the stats screen |
| Detail Title | SF Pro | 32pt | 700 | −0.9 | Note title on the detail screen |
| Tile Value | SF Pro | 24pt | 700 | −0.6 | Stat tile numbers |
| Card Title | SF Pro | 18pt | 700 | −0.3 | Note card titles, one line |
| Section | SF Pro | 15pt | 600 | 0 | Sentence-case group heads in ink |
| Lede | SF Pro | 16.5pt | 400 | 0 | Cover sub-copy, search placeholder |
| Body | SF Pro | 15–15.5pt | 400 | 0 | Summaries, key points, task titles (500) |
| Button | SF Pro | 17pt | 600 | 0 | Capsule button labels |
| Meta | SF Pro | 13–13.5pt | 400 | 0 | Times, durations, owners |
| Chip | SF Pro | 13pt | 600 | 0 | Tag and filter chips |
| Script | Bradley Hand | 19pt | 700 | 0 | The one handwritten caption |

Principles: only two weights carry the hierarchy, 700 for what a thing is and 400 for what it says. Sentence case everywhere and no all-caps labels. Durations and counts use `.monospacedDigit()`. A headline may colour its final two or three words azure, never more than one phrase.

## 4. Component & Surface Craft

- **Note card**: white, 22pt continuous radius, 18pt padding. Row 1: title (18/700) and time (13 secondary) on a shared baseline. Row 2 (10pt gap): 22-bar waveform at 20pt height, then duration. Row 3 (12pt): two-line summary. Row 4 (14pt): chips with 7pt gap.
- **Fan card**: 286 × 176pt, 20pt radius. Back cards show only the title row; the front card shows waveform, three skeleton lines of decreasing width and one chip.
- **Fan composition**: back-right card rotated +6°, offset (30, −58); back-left rotated −7°, offset (−34, −6); front card offset (0, 54), inside a 310pt-tall slot. The steps are deep enough that each back card's full title row stays visible above the card in front. A 330 × 200pt `#E4F0FF` ellipse blurred 46pt sits underneath.
- **Record bar**: azure capsule with `mic.fill` and label, 56pt tall, flexible width; 10pt gap; 56pt azure circle with `plus` (22pt semibold). 16pt side margins. Sits over a white fade 120pt tall that continues as solid white through the home-indicator safe area, so scrolled content never shows beneath the bar.
- **Upgrade pill**: azure rounded rectangle, 9pt radius, 36pt tall, `bolt.fill` and label. This is the only non-capsule button.
- **Chips**: 26pt capsule. Default = Tint fill with Azure Deep label; selected filter = solid azure with white label.
- **Search field**: Field grey, 12pt radius, 40pt tall, magnifier and placeholder in secondary.
- **Stat tile**: Tint Soft, 18pt radius, 14pt padding, 28pt azure circle icon, value, label. No shadow.
- **Segmented control**: Field track capsule with 3pt inset; the selected segment is a white capsule with `black 10% / r4 / y2`.
- **Task row**: 22pt circle (azure with a white check, or a 1.6pt tertiary ring), title, owner beneath, due pill on the right.
- **Ask bar**: white capsule with hairline and soft shadow, `sparkles` in azure, beside a 56pt azure send circle.
- **Squiggle arrow**: an S-curve with a two-stroke head, 2.6pt azure stroke, round caps, about 58 × 84pt.

## 5. Layout, Spacing & Rhythm

- Screen margin 20pt; floating bars use 16pt so they read as wider than the content.
- Toolbar row is 40pt tall with glyphs only and no navigation bar material. The large title sits 8–10pt below it.
- Card gap 14pt; section head to first card 12pt; section to section 24–26pt.
- Scrolling content keeps a 130pt bottom inset so the last card clears the floating bar.
- The cover is vertically balanced with flexible spacers: brand, fan, headline, lede, script and arrow, record bar.
- White space is the main material. A screen should show at most four cards before scrolling.

## 6. Data, Media & Interactive States

- **Waveform**: deterministic bar heights between 22% and 100% of the row height. Played fraction is azure; the rest is Skeleton in lists and Bar Idle inside the player. Finished notes are fully azure.
- **Week bars**: seven 26pt-wide bars with 9pt radius and 8pt minimum height. Today is solid azure with its value in azure bold above; other days are Bar Idle. No gridlines and no axis.
- **Hero figure**: 50pt number with a mint delta pill aligned near the cap height.
- **Split bar**: 12pt-tall capsule segments with 3pt gaps in azure opacity steps, with a four-column legend underneath.
- **Player**: Tint Soft card, 48pt azure play circle, 44-bar waveform at 40pt height, elapsed time in Azure Deep and total time in secondary.
- **Completed task**: azure filled circle, title struck through in tertiary.
- **Pressed**: buttons scale to 0.97 and lose their glow; cards do not change colour.
- **Empty state**: the fan itself, followed by a bold question and a two-line lede.

## 7. Do's & Don'ts

**Do**
- Keep the page pure white and let shadows separate the cards.
- Put a waveform on every note; it is the thumbnail.
- Reserve azure for action and progress, and use it boldly where it appears.
- Keep the capsule and circle pair floating at the bottom of primary screens.
- Use heavy black headlines and let one phrase turn azure.

**Don't**
- Don't introduce a second saturated hue; mint is only for a positive delta.
- Don't tilt cards anywhere except the cover fan and the empty state.
- Don't use the handwritten font for more than one short caption.
- Don't add gridlines, axes or legends that the chart can do without.
- Don't use grouped `List` backgrounds, grey page fills or a blurred navigation bar.
- Don't put borders heavier than 0.5pt on cards or buttons.
