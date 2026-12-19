---
name: "ORBYN Design System"
description: "Dark-first Material 3 visual identity for ORBYN, an advanced Android file manager and universal digital workspace."
---

## Overview

ORBYN (codename NEXUS) is a next-generation Android file manager and universal digital workspace built around the philosophy: *"Your entire digital world, organized, connected and intelligently accessible."*

The visual identity pairs deep midnight navy and near-black surfaces with restrained electric violet, cobalt blue, and cyan accents. Designed for Kotlin + Jetpack Compose on modern Android smartphones (with adaptive support for tablets and foldables), the system balances technical precision with everyday clarity: crisp typographic hierarchy, tonal surface layering, subtle 1px structural borders, and selective glassmorphism reserved for floating command bars and contextual sheets.

## Colors

ORBYN is **dark-first** by default, using deep midnight navy (`#080B16`, `#0C1225`) and layered dark indigo surfaces (`#101629`, `#171D32`) rather than pure black to prevent text halation. A complete **light theme** variant is also defined for daytime legibility and user preference.

- **Brand & Accent Tokens:** `electric-violet` (`#7657FF`) anchors primary actions and active states; `cobalt-blue` (`#3478FF`) supports secondary navigation and links; `cyan-pulse` (`#32C8E8`) highlights storage metrics, graph connections, and live indexing indicators.
- **Semantic Roles:** Full Material 3 `light` and `dark` role sets ensure >= 4.5:1 WCAG AA contrast across every surface and `on-*` pair.
- **Status Signals:** `success`, `warning`, and `error` tokens are reserved strictly for file transfer states, storage capacity thresholds, and destructive confirmations.

```yaml
colors:
  electric-violet: "#7657FF"
  cobalt-blue: "#3478FF"
  cyan-pulse: "#32C8E8"
  deep-midnight: "#080B16"
  navy-surface: "#101629"
  elevated-slate: "#171D32"
  border-indigo: "#252E48"
  text-ice: "#F5F6FF"
  text-muted-slate: "#9BA6BF"
  light:
    primary: "#5D39E5"
    on-primary: "#FFFFFF"
    primary-container: "#7657FF"
    on-primary-container: "#FFFDFF"
    secondary: "#0054CC"
    on-secondary: "#FFFFFF"
    secondary-container: "#226CF3"
    on-secondary-container: "#FEFCFF"
    tertiary: "#006679"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#008198"
    on-tertiary-container: "#FEFEFF"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FAF8FF"
    on-background: "#151B2E"
    surface: "#FAF8FF"
    surface-dim: "#D4D9F3"
    surface-bright: "#FAF8FF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F2F3FF"
    surface-container: "#EBEDFF"
    surface-container-high: "#E3E7FF"
    surface-container-highest: "#DCE1FC"
    on-surface: "#151B2E"
    surface-variant: "#E6DFF5"
    on-surface-variant: "#484555"
    outline: "#797587"
    outline-variant: "#C9C4D8"
    inverse-surface: "#2A3044"
    inverse-on-surface: "#EFF0FF"
    inverse-primary: "#C9BEFF"
    shadow: "#000000"
    scrim: "#000000"
    warning: "#855300"
    on-warning: "#FFFFFF"
    warning-container: "#FFDDB8"
    on-warning-container: "#2A1700"
    success: "#006C49"
    on-success: "#FFFFFF"
    success-container: "#6FFBBE"
    on-success-container: "#002113"
  dark:
    primary: "#C9BEFF"
    on-primary: "#2F009B"
    primary-container: "#7657FF"
    on-primary-container: "#FFFDFF"
    secondary: "#B2C5FF"
    on-secondary: "#002C72"
    secondary-container: "#005FE5"
    on-secondary-container: "#E2E7FF"
    tertiary: "#49D7F7"
    on-tertiary: "#003641"
    tertiary-container: "#008198"
    on-tertiary-container: "#FEFEFF"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#0C1225"
    on-background: "#DCE1FC"
    surface: "#0C1225"
    surface-dim: "#0C1225"
    surface-bright: "#33384D"
    surface-container-lowest: "#070D20"
    surface-container-low: "#151B2E"
    surface-container: "#191F32"
    surface-container-high: "#23293D"
    surface-container-highest: "#2E3448"
    on-surface: "#DCE1FC"
    surface-variant: "#484555"
    on-surface-variant: "#C9C4D8"
    outline: "#938EA1"
    outline-variant: "#484555"
    inverse-surface: "#DCE1FC"
    inverse-on-surface: "#2A3044"
    inverse-primary: "#5E3BE7"
    shadow: "#000000"
    scrim: "#000000"
    warning: "#FFB95F"
    on-warning: "#472A00"
    warning-container: "#653E00"
    on-warning-container: "#FFDDB8"
    success: "#4EDEA3"
    on-success: "#003824"
    success-container: "#005236"
    on-success-container: "#6FFBBE"
```

## Typography

ORBYN pairs **Archivo** for crisp geometric-grotesque headings, **Commissioner** for highly legible body text and dense file metadata, and **Spline Sans Mono** for file paths, extensions, sizes, checksums, and timestamps. All numeric metrics and timestamps use `tabular-nums` for vertical alignment in lists and storage breakdowns.

```yaml
typography:
  display-lg:
    fontFamily: "Archivo"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Archivo"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.4px
  headline-lg:
    fontFamily: "Archivo"
    fontSize: 24px
    fontWeight: 600
    lineHeight: 30px
    letterSpacing: -0.25px
  headline-lg-mobile:
    fontFamily: "Archivo"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: -0.2px
  title-lg:
    fontFamily: "Archivo"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: -0.1px
  title-md:
    fontFamily: "Archivo"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Commissioner"
    fontSize: 15px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Commissioner"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Commissioner"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Commissioner"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Commissioner"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Commissioner"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.3px
  mono-md:
    fontFamily: "Spline Sans Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
  mono-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 14px
    letterSpacing: 0px
```

## Layout & Spacing

ORBYN uses a **Fluid Grid** tailored to Android portrait viewports (`390px` baseline with `16px` horizontal page margins and `48dp` minimum touch targets), expanding cleanly into two-pane master-detail layouts on tablets (`768px+`) and foldables. A strict `4px` base unit (`8px` primary rhythm) governs all component padding and section gaps.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 32px
  page-margin: 16px
```

## Elevation & Depth

Hierarchy relies on **tonal surface layering** (`surface-container-lowest` -> `surface-container-low` -> `surface-container` -> `surface-container-high`) paired with subtle `1px` structural borders (`border-indigo` / `outline-variant`) rather than heavy drop shadows. Restrained glassmorphism (`backdrop-blur-md` with semi-transparent `navy-surface`) is reserved strictly for floating bottom navigation bars, global search/AI command overlays, and contextual action bars. Do not overuse glowing effects.

## Shapes

ORBYN uses confident, modern Android Material 3 corner radii: `12px` (`md`) for standard file rows and buttons, `16px` (`lg`) for workspace and storage cards, `24px` (`xl`) for bottom sheets and floating command overlays, and `9999px` (`full`) for filter chips, pills, and avatars.

```yaml
rounded:
  sm: 6px
  DEFAULT: 10px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Motion is crisp, purposeful, and responsive—never decorative. Direct touch feedback (ripple, selection toggle, chip press) resolves within `120ms`, while bottom sheets and contextual overlays decelerate smoothly into view over `240ms`. All transitions animate only `transform`, `opacity`, and color, and honor `prefers-reduced-motion`.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 160ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Direct, technically credible, calm. Avoid marketing fluff ("Seamlessly", "Reimagine", "Elevate") or conversational filler.
- **Capitalisation:** Sentence case for all headings, labels, chips, and menu items; exact casing for real filenames and system paths (`MainActivity.kt`, `/Internal Storage/Downloads`).
- **Terminology:** Use *Spaces* (for contextual workspaces), *Graph* (for the knowledge graph), *Explorer* (for file browsing), and *Local* vs *Connected* (to distinguish on-device storage from optional cloud/external sources).
- **Action labels:** Verb-first, outcome-specific (`Create folder`, `Move to Space`, `Scan document`, `Extract archive`).
- **Numbers, dates, and units:** Binary/decimal file sizes with one decimal (`14.2 MB`, `128.4 GB`), tabular figures, and concise relative timestamps (`12m ago`, `Yesterday`, `Dec 18`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
