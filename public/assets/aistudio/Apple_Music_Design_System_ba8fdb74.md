# Apple Music–Style Design System

**Fonts:** Plus Jakarta Sans (primary) + DM Mono (secondary) · **Support color:** Lime
**Version:** 1.0 · **Date:** 2026-12-03 · **Based on:** Apple Music as of the iOS 27.2 rebrand (Oct 2026)

> Heads up: this is an *Apple Music–inspired* system, not Apple's own. Apple does not publish official Apple Music hex values or a public design kit. Everything here is built from Apple's published Human Interface Guidelines / Liquid Glass material, reporting on the Oct 2026 rebrand, and our own choices. Section 13 says which is which.

---

## 0. TL;DR

- **Apple Music dropped its red in Oct 2026.** The brand is now monochrome (black/white), with system **blue** as the interactive tint. All the color in the UI comes from the **album artwork**. We follow that: the interface is neutral, the content is colorful.
- **Plus Jakarta Sans** carries everything. Bold, left-aligned, tightly tracked at large sizes. Curated titles go **lowercase + extra bold** (Apple's new wordmark treatment).
- **DM Mono** is the second font, used only for numbers that must not jitter: timestamps, durations, BPM, bitrate, counts.
- **Lime** is the *support* color. It marks "live / now playing", quality badges, offline status and one optional promo surface. It never leads a primary action and never replaces the blue tint.
- **Liquid Glass** is for the floating control layer (tab bar, mini player, menus). Content never sits on glass.
- **Shapes are concentric:** inner radius = outer radius − padding. Buttons, search and the tab bar are capsules.

---

## 1. What we're borrowing (and what changed)

| Area | Apple Music now | What we do |
|---|---|---|
| Brand color | Red removed. Black-and-white logo and icon (iOS 27.2, Oct 2026). Light icon: black note on white. Dark icon: white note on black. | Monochrome base. No brand color. |
| Interactive tint | Active tab and settings text switched from red to **blue**. | Blue tint for selection and links. |
| Widgets / Library | Widgets use black backgrounds. Library section icons lost their color. | Neutral surfaces, no colored section icons. |
| Wordmark | Heavy, lowercase, custom SF Pro. Curated playlists/stations use bolder all-lowercase styling. | Jakarta 800, lowercase for curated titles only. |
| Album / playlist pages | Track list sits on a background color that complements the artwork (iOS 26.4). | Artwork-derived tint (section 3.6). |
| Artist pages | Image blends into the content below; the artwork's colors shape the whole page. Action buttons default to white, artists can set their own color (iOS 27). | Same blend. Buttons default neutral. |
| Navigation | Floating bottom bar with slight translucency (Liquid Glass). Large controls are capsules. | Floating glass capsule tab bar + mini player. |
| Material | Liquid Glass = a functional layer for controls and navigation floating above content. | Glass only for controls. |

The rebrand is about six weeks old. Reporting notes it is unclear whether a splash of color will be added to the icon later, so **re-check this system after the next Apple Music update**.

---

## 2. Principles

1. **Content is the color.** UI chrome stays black, white and gray. Artwork supplies all the chroma.
2. **Glass floats, content sits.** Only controls and navigation get the glass material. Be sparing with custom glass.
3. **Bold and left-aligned.** Headlines are heavy and start at the left edge. Centered text is for the album header and Now Playing only.
4. **One accent per component.** Blue *or* lime inside a single component, never both. Lime supports, it does not lead.
5. **Round concentrically.** Nested shapes share a center, so corners always feel like one curve.

---

## 3. Color

### 3.1 Neutrals

Neutral ramp follows Apple's iOS system grays.

| Token | Light | Dark | Role |
|---|---|---|---|
| `--bg` | `#FFFFFF` | `#000000` | App canvas |
| `--surface-1` | `#F2F2F7` | `#1C1C1E` | Cards, rows, grouped lists |
| `--surface-2` | `#E5E5EA` | `#2C2C2E` | Elevated: inputs, secondary buttons, menus |
| `--surface-3` | `#D1D1D6` | `#3A3A3C` | Pressed / hover on surface-2 |
| `--separator` | `rgba(0,0,0,.12)` | `rgba(255,255,255,.12)` | Hairlines (1px) |
| `--text-1` | `#000000` | `#FFFFFF` | Primary text |
| `--text-2` | `#6C6C70` | `#9A9AA0` | Secondary text |
| `--text-3` | `#A1A1A6` | `#6E6E73` | Disabled / decorative only (exempt from contrast) |

### 3.2 Tint (interactive blue)

| Token | Light | Dark | Use |
|---|---|---|---|
| `--tint` | `#0066CC` | `#0A84FF` | Active tab, links, artist names, toggles, focus ring |
| `--tint-solid` | `#0071E3` | `#0071E3` | Filled backgrounds with white label |

`#0066CC` is the link blue Apple uses on apple.com. The classic iOS light blue (`#007AFF`) only reaches 4.02:1 on white, so for text we use the darker value.

### 3.3 Lime (support color)

| Step | Hex | Use |
|---|---|---|
| `--lime-100` | `#EAFFA3` | Light-mode badge fill |
| `--lime-400` | `#BDF420` | **Core.** Dark-mode text, icons, equalizer, promo fill |
| `--lime-500` | `#A5DB10` | Pressed state of a lime-400 fill |
| `--lime-700` | `#628A00` | Light-mode icons and graphics (non-text) |
| `--lime-800` | `#496800` | Light-mode **text** |
| `--lime-900` | `#324800` | Label on lime-100 |
| `--lime-950` | `#1B2800` | Dark-mode badge fill |

Semantic aliases: `--support` (graphics), `--support-text`, `--support-bg`, `--on-support-bg`. Mapped per theme in section 12.

**Why the steps differ per theme.** Lime-400 is brilliant on dark (16.1:1 on black) but nearly invisible on white (1.3:1). So light mode shifts to the darker 700/800 steps.

### 3.4 Status

| Token | Light | Dark |
|---|---|---|
| `--danger` | `#D70015` | `#FF453A` |
| `--success` | `#1F7A35` | `#30D158` |
| `--warning` | `#B25000` | `#FF9F0A` |

Lime is **not** a status color. Success is a separate, cooler green so "supported" and "succeeded" never get confused.

### 3.5 Where lime goes (and doesn't)

**Use lime for:**
1. **Now playing:** equalizer bars and the current-row marker.
2. **Quality / status badges:** Lossless, Spatial, Live, New.
3. **Offline:** the "downloaded" check.
4. **Unread / new dot** on tabs and shelves.
5. **One promo surface per screen at most** (trial, upgrade). Lime-400 fill, black label.

**Never use lime for:**
- Primary actions (Play, Shuffle, Add). Those are monochrome or tint.
- Links, tab selection or toggles. That is the blue tint.
- Body text on light backgrounds. Use `--lime-800`.
- Large fills inside the content area, apart from the single promo surface.
- Directly on artwork-tinted backgrounds. Put it in a badge with a black label (16.1:1) or on glass.
- As the only way to show a state. Pair it with shape or text (bars, check, label).

### 3.6 Artwork-derived tint (album, playlist, artist, Now Playing)

Apple sets the page background to a color that "pairs well with and evokes" the artwork rather than an exact match. Our starting recipe, to be tuned by eye:

1. Sample the artwork at about 64×64 and take the dominant color.
2. Convert to OKLCH. **Dark mode:** L ≈ 0.30 (range 0.24–0.36), chroma capped around 0.12. **Light mode:** L ≈ 0.93, chroma capped around 0.04.
3. Render as a vertical gradient: tint at the top, easing into `--bg` at the bottom.
4. **Validate:** `--text-1` on the tint must be at least 7:1 and `--text-2` at least 4.5:1. If not, lower L in steps of 0.02 (dark) until it passes.
5. **Fallback:** if extraction fails or the artwork is near-grayscale (chroma < 0.02), use `--surface-1`.
6. Crossfade between tracks over 600 ms.

### 3.7 Contrast (computed, WCAG 2.x)

Text needs 4.5:1. Large text and non-text UI need 3:1.

| Pair | Ratio | Result |
|---|---|---|
| Dark: `text-1` on `bg` / `surface-1` / `surface-2` | 21.0 / 17.0 / 13.9 | Pass |
| Dark: `text-2` on `bg` / `surface-1` / `surface-2` | 7.5 / 6.1 / 5.0 | Pass |
| Dark: `tint` on `bg` / `surface-1` | 5.8 / 4.7 | Pass |
| Dark: `tint` on `surface-2` | 3.8 | **Icons and large text only** |
| White on `tint-solid` | 4.7 | Pass |
| Dark: `lime-400` on `bg` / `surface-1` / `surface-2` | 16.1 / 13.1 / 10.7 | Pass |
| Black on `lime-400` (promo button, badge) | 16.1 | Pass |
| Dark badge: `lime-400` on `lime-950` | 11.9 | Pass |
| Light: `text-1` on `bg` / `surface-1` | 21.0 / 18.8 | Pass |
| Light: `text-2` on `bg` / `surface-1` | 5.2 / 4.7 | Pass |
| Light: `text-2` on `surface-2` | 4.2 | **Large text only. Use `text-1` there.** |
| Light: `tint` on `bg` / `surface-1` | 5.6 / 5.0 | Pass |
| Light: `lime-800` text on `bg` / `surface-1` | 6.4 / 5.8 | Pass |
| Light: `lime-700` graphics on `bg` / `surface-1` | 4.1 / 3.7 | Pass (non-text) |
| Light badge: `lime-900` on `lime-100` | 9.4 | Pass |
| Light: `lime-400` on `bg` | 1.3 | **Fail. Do not use as text or boundary.** |
| Danger / success / warning on light `bg` | 5.4 / 5.4 / 5.2 | Pass |
| Danger / success / warning on dark `bg` | 6.2 / 10.4 / 10.2 | Pass |

---

## 4. Typography

### 4.1 Fonts

| Role | Font | Weights | Notes |
|---|---|---|---|
| Primary | **Plus Jakarta Sans** | 400, 500, 600, 700, 800 | Everything: UI, headlines, body, lyrics. Free on Google Fonts (OFL). |
| Secondary | **DM Mono** | 400, 500 | Numbers that must stay put while they tick: scrubber time, durations, BPM, bit depth / sample rate, play counts. |

**Why DM Mono.** A scrubber's elapsed time changes every second. In a proportional font the digits shift width and the label wobbles. A monospace fixes that, and DM Mono's soft, geometric shapes sit comfortably beside Jakarta without looking like code.

**Fallback stacks**

```css
--font-sans: "Plus Jakarta Sans", system-ui, -apple-system, "SF Pro Text", "Segoe UI", Roboto, sans-serif;
--font-mono: "DM Mono", ui-monospace, "SF Mono", Menlo, Consolas, monospace;
```

**Load**

```html
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=DM+Mono:wght@400;500&family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap" rel="stylesheet">
```

### 4.2 Scale

Sizes and line heights follow Apple's iOS Dynamic Type defaults so the rhythm feels native. Weights and tracking are tuned for Jakarta, which runs a bit wider than SF Pro and looks best at heavier weights on dark backgrounds.

| Token | Size / Line | Weight | Tracking | Use |
|---|---|---|---|---|
| `display-xl` | 64 / 64 | 800 | −0.035em | Web hero only |
| `display` | 48 / 52 | 800 | −0.03em | Artist name, campaign headers |
| `large-title` | 34 / 41 | 800 | −0.025em | Screen titles (Home, Library) |
| `title-1` | 28 / 34 | 700 | −0.02em | Album title, lyrics |
| `title-2` | 22 / 28 | 700 | −0.015em | Shelf headers ("Recently Played") |
| `title-3` | 20 / 25 | 700 | −0.01em | Card titles |
| `headline` | 17 / 22 | 700 | 0 | Button labels, emphasized rows |
| `body` | 17 / 22 | 400 (500 on dark) | 0 | Reading text. Row titles use 600. |
| `callout` | 16 / 21 | 500 | 0 | Descriptions, menu items |
| `subhead` | 15 / 20 | 500 | 0 | Row subtitles (artist, album) |
| `footnote` | 13 / 18 | 500 | 0.005em | Metadata, section captions |
| `caption` | 12 / 16 | 600 | 0.01em | Badges, tab labels. **Minimum size.** |
| `mono` | 13 / 18 | DM Mono 500 | 0 | Timestamps, BPM, bitrate |

### 4.3 Rules

- **Curated titles** (editorial playlists, stations, shelf headers from Apple-style curation): lowercase, weight 800, tracking −0.03em. Apply with `text-transform: lowercase` on that style only. User content (their playlists, song and artist names) is **never** transformed.
- **Left-align** everything except the album header and Now Playing metadata.
- **Lyrics:** `title-1` size, weight 800, left-aligned. Active line at full `text-1`, inactive lines at 55% opacity. If an inactive line drops below 4.5:1 on the artwork tint, lower the tint's lightness.
- **Truncate** titles to one line with an ellipsis. Never shrink type to fit.
- **Scale with the user.** Size in `rem`, so browser text-size settings work.
- **Dark mode weight.** Body goes from 400 to 500 on dark backgrounds to keep thin strokes from vanishing.

---

## 5. Layout and spacing

### 5.1 Spacing

Base unit **4 px**, mostly an 8-point rhythm.

`--space: 0 · 2 · 4 · 8 · 12 · 16 · 20 · 24 · 32 · 40 · 48 · 64 · 80`

### 5.2 Breakpoints and margins

| Width | Page margin | Grid gap | Navigation |
|---|---|---|---|
| < 600 px | 16 | 16 | Floating tab bar + mini player |
| 600–1023 px | 24 | 20 | Floating tab bar + mini player |
| ≥ 1024 px | 32 | 24 | 240 px sidebar + docked player |

Max content width 1280 px, centered.

### 5.3 Grids

- **Album / playlist tiles:** `repeat(auto-fill, minmax(156px, 1fr))`. That gives 2 columns on a 390 px phone.
- **Shelves:** horizontal scroll with snap, tiles 156–180 px wide on mobile, 200 px on desktop. The next tile peeks 24 px so scrolling is obvious.
- **Track list:** single column, full width, 56 px rows.

### 5.4 Floating layer

- **Tab bar:** glass capsule, 64 px tall, 8 px side inset, 8 px above the bottom safe area.
- **Mini player:** glass capsule, 64 px tall, 8 px side inset, sits 8 px above the tab bar.
- **Content bottom padding** = tab bar + mini player + 24 px, so the last row clears the glass.

---

## 6. Shape

| Token | Radius | Use |
|---|---|---|
| `--r-1` | 4 | Micro badges, thumbs ≤ 32 px |
| `--r-2` | 6 | List thumbnails (40–56 px) |
| `--r-3` | 10 | Album tiles and cards (apple.com's Apple Music page uses 10 px tiles) |
| `--r-4` | 16 | Hero artwork, grouped panels, glass menus |
| `--r-5` | 24 | Sheets, Now Playing top corners |
| `--r-pill` | 999 | Buttons, tab bar, mini player, search, chips (apple.com uses a pill radius for CTAs) |
| Circle | 50% | Artist avatars, round icon buttons |

**Concentric rule.** `inner radius = outer radius − padding`. Examples: a panel at `--r-4` (16) with 10 px padding holds a thumbnail at `--r-2` (6). A card at `--r-3` (10) with 4 px padding holds a thumbnail at `--r-2` (6). If the math lands off-scale, round to the nearest token.

---

## 7. Material and elevation

**Glass is for the control layer only.** Tab bar, mini player, floating buttons, context menus, popovers, search field. Content (tiles, rows, cards) uses plain surfaces.

| Token | Light | Dark |
|---|---|---|
| `--glass-bg` | `rgba(255,255,255,.72)` | `rgba(44,44,46,.72)` |
| `--glass-border` | `rgba(0,0,0,.06)` | `rgba(255,255,255,.14)` |
| `--glass-blur` | `blur(28px) saturate(180%)` | `blur(28px) saturate(180%)` |
| `--glass-shadow` | `0 8px 24px rgba(0,0,0,.14)` | `0 8px 24px rgba(0,0,0,.40)` |

**Why 72% opacity.** We tested the worst case, glass over a pure-white backdrop: dark glass at 55% gave white text only 3.4:1 (fail). At 72% it holds **5.6:1** over white, **16.3:1** over black and **6.5:1** over lime-400. Light glass at 72% gives black text 10.6:1 even over pure black.

**Fallbacks.**
- `@supports not (backdrop-filter: blur(1px))` → solid `--surface-2`.
- `prefers-reduced-transparency: reduce` → solid `--surface-2`, no blur.
- Add a 1 px inner border so glass keeps an edge over similar backdrops.

**Elevation.** Dark mode builds depth with lighter surfaces (`bg` → `surface-1` → `surface-2`), not shadows. Light mode uses surface steps plus soft shadows.

| Token | Value |
|---|---|
| `--art-shadow` | Dark: `0 12px 32px rgba(0,0,0,.45)` · Light: `0 12px 32px rgba(0,0,0,.22)` |
| `--sheet-shadow` | `0 -8px 40px rgba(0,0,0,.30)` |

---

## 8. Motion

Liquid Glass is described as responsive: it flexes and energizes on touch, and appears by modulating light rather than a plain fade. We translate that to the web.

| Token | Value | Use |
|---|---|---|
| `--dur-press` | 120 ms | Press feedback |
| `--dur-state` | 220 ms | Hover, toggles, row state |
| `--dur-morph` | 360 ms | Mini player ↔ Now Playing, menus opening |
| `--dur-sheet` | 500 ms | Full sheets |
| `--ease-standard` | `cubic-bezier(.2, 0, 0, 1)` | Default |
| `--ease-flex` | `cubic-bezier(.34, 1.3, .64, 1)` | Glass "flex": slight overshoot on open |

- **Press:** tiles and buttons scale to 0.97 over `--dur-press`.
- **Mini player → Now Playing:** shared-element morph. The artwork travels and scales, the glass capsule expands into the sheet. 360 ms, `--ease-flex`.
- **Menus:** grow from the trigger's origin, not from the center.
- **Equalizer:** 3 bars, 900 ms loop, staggered by 150 ms. Frozen at mid-height when paused.
- **Artwork tint:** 600 ms crossfade between tracks.
- **Skeletons:** `--surface-2` shimmer, 1.4 s.
- **`prefers-reduced-motion`:** remove scale, morph and shimmer. Keep opacity fades at 120 ms and freeze the equalizer.

---

## 9. Iconography

- **Set:** Lucide (open source), 24 px grid, **1.75 px stroke**, round caps and joins. Pairs well with Jakarta's rounded geometry. SF Symbols are licensed for Apple-platform apps, so we don't ship them on the web.
- **Sizes:** 16 · 20 · 24 · 28. Tab bar 24, transport controls 28–36.
- **Filled vs outline:** outline by default. Filled for the active tab, play/pause and the "loved" heart.
- **Color:** `text-1` or `text-2`. Tint only on selected or interactive state. Lime only for the roles in section 3.5.
- **Hit area:** 44 × 44 minimum, even when the glyph is 20.

---

## 10. Components

### Buttons

| Variant | Spec |
|---|---|
| **Primary (Play)** | Capsule. Fill `text-1`, label in `bg`. Monochrome, matching the rebrand. |
| **Secondary (Shuffle)** | Capsule. Fill `surface-2`, label `text-1`. |
| **Tint** | Capsule. Fill `tint-solid`, white label. For one main in-flow action. |
| **Text / link** | No fill. `tint` label, `headline` weight. |
| **Destructive** | `surface-2` fill, `danger` label. |
| **Promo** | Lime-400 fill, black label, pressed `lime-500`. **One per screen, max.** |

Heights: XL 56 · L 50 · M 44 · S 32. Labels use `headline`. Horizontal padding is 24 for L/XL, 16 for M/S. Disabled = `text-3` label on `surface-1`, no shadow.

### Track row

- 56 px tall, 16 px side padding, 12 px gap.
- Thumbnail 44 × 44, `--r-2`.
- Title: `body` 600 `text-1`. Subtitle: `subhead` `text-2`.
- Trailing: duration in `mono` `text-2`, then a 44 px more (⋯) button.
- **Currently playing:** the thumbnail gets a dark scrim with the **lime equalizer** on top, and the title stays `text-1`. No full-row highlight.
- Explicit tag: 16 px square `--r-1`, `surface-2`, caption "E".
- Quality badge: see Badges.

### Tab bar

- Glass capsule, 64 px. Tabs: **Home · New · Radio · Library** plus a detached circular **Search** glass button.
- Active: `tint` icon (filled) + label. Inactive: `text-2`.
- Unread dot: 8 px lime.
- Label `caption`, always visible.

### Mini player

- Glass capsule, 64 px. Artwork 44 px `--r-2`, title `headline` one line, artist `footnote` `text-2`.
- Trailing: play/pause (28 px filled) and next. Tap anywhere else to open Now Playing.
- Thin progress line along the bottom edge, `text-1` at 60%.

### Now Playing

- Full sheet, top corners `--r-5`, drag handle 36 × 5 px at the top.
- Background: artwork tint gradient (3.6).
- Artwork: centered, width `min(100% − 64px, 420px)`, `--r-4`, `--art-shadow`. It scales to 0.85 when paused.
- Title `title-1` 800, artist `title-3` in `text-2`. Left-aligned.
- Scrubber: 4 px track, fill `text-1`, track `text-1` at 25%, 12 px thumb on drag. Elapsed / remaining in `mono` `footnote`.
- Transport: previous · play/pause (36 px filled) · next, all `text-1`.
- Under the scrubber on the right: a **Lossless** or **Spatial** badge (lime).
- Lyrics and Queue slide up as glass-topped panels.

### Album / playlist header

- Centered artwork, width `min(100% − 64px, 320px)`, `--r-4`, `--art-shadow`.
- Title `title-1` centered. Artist name in `tint`. Metadata (genre · year · Lossless) in `footnote` `text-2`.
- **Play** (primary) and **Shuffle** (secondary) side by side, equal width, 50 px, 12 px gap.
- The track list sits on the artwork tint.

### Artist page

- Hero image fades into the page tint (no hard edge). Name in `display`, lowercase **not** applied.
- Prominent Shuffle button. Info / Play / Favorite buttons default to white; allow a per-artist override color.

### Search field

- Glass capsule, 44 px. Leading icon 20 px, placeholder `text-2`, input `body`.
- Focus: 2 px `tint` ring, 2 px offset.

### Chips / filters

- Capsule 32 px, `surface-2` fill, `subhead` label.
- Selected: fill `text-1`, label `bg` (monochrome). Not tint, not lime.

### Badges

| Badge | Dark | Light |
|---|---|---|
| Lossless / Spatial / Live / New | `lime-400` text on `lime-950` | `lime-900` text on `lime-100` |
| Explicit | `text-2` on `surface-2` | same |

Caption size, 4 px vertical / 8 px horizontal padding, `--r-1`. Always includes a text label.

### Menus and sheets

- Context menu: glass, `--r-4`, 8 px padding, items 44 px tall, `callout`. Destructive item last, `danger`.
- Toasts: glass capsule at the top, 3 s, one line.

### States (every list and shelf needs all four)

| State | Treatment |
|---|---|
| Loading | `surface-2` skeleton blocks in the final layout shape. No spinners for lists. |
| Empty | Centered `title-3` + one `callout` line + one secondary button. |
| Error | `callout` text in plain words ("Couldn't load your library") + Retry button. No codes. |
| Offline | Lime check on downloaded items. Everything else drops to `text-3`. A one-line banner explains why. |

---

## 11. Accessibility

- **Contrast:** use only the pairings in 3.7. Text 4.5:1, large text and non-text 3:1.
- **Touch targets:** 44 × 44 px minimum.
- **Focus:** 2 px `tint` ring with 2 px offset on every interactive element. Never remove the outline without a replacement.
- **Color is never the only signal.** Lime states carry a shape or label (bars, check, "Lossless"). Selected chips change fill, not just hue.
- **Reduced transparency:** glass becomes solid `surface-2`.
- **Reduced motion:** see section 8.
- **Increased contrast:** raise `--separator` to 30% and `--text-2` to `--text-1` at 80%.
- **Text size:** `rem` everywhere, layouts reflow rather than clip at 200%.
- **Artwork text:** anything over artwork-tinted backgrounds is validated by the rule in 3.6, not assumed.
- **Screen readers:** the equalizer is `aria-hidden`, and the playing row announces "Now playing".

---

## 12. Tokens (copy and paste)

```css
:root {
  /* Fonts */
  --font-sans: "Plus Jakarta Sans", system-ui, -apple-system, "SF Pro Text", "Segoe UI", Roboto, sans-serif;
  --font-mono: "DM Mono", ui-monospace, "SF Mono", Menlo, Consolas, monospace;

  /* Lime scale */
  --lime-100: #EAFFA3;
  --lime-400: #BDF420;
  --lime-500: #A5DB10;
  --lime-700: #628A00;
  --lime-800: #496800;
  --lime-900: #324800;
  --lime-950: #1B2800;

  /* Light theme (default) */
  --bg: #FFFFFF;
  --surface-1: #F2F2F7;
  --surface-2: #E5E5EA;
  --surface-3: #D1D1D6;
  --separator: rgba(0,0,0,.12);
  --text-1: #000000;
  --text-2: #6C6C70;
  --text-3: #A1A1A6;
  --tint: #0066CC;
  --tint-solid: #0071E3;
  --on-tint-solid: #FFFFFF;
  --support: var(--lime-700);          /* icons, graphics */
  --support-text: var(--lime-800);     /* text */
  --support-bg: var(--lime-100);       /* badge fill */
  --on-support-bg: var(--lime-900);
  --danger: #D70015;
  --success: #1F7A35;
  --warning: #B25000;
  --glass-bg: rgba(255,255,255,.72);
  --glass-border: rgba(0,0,0,.06);
  --glass-shadow: 0 8px 24px rgba(0,0,0,.14);
  --art-shadow: 0 12px 32px rgba(0,0,0,.22);
  --glass-blur: blur(28px) saturate(180%);

  /* Shape */
  --r-1: 4px; --r-2: 6px; --r-3: 10px; --r-4: 16px; --r-5: 24px; --r-pill: 999px;

  /* Motion */
  --dur-press: 120ms; --dur-state: 220ms; --dur-morph: 360ms; --dur-sheet: 500ms;
  --ease-standard: cubic-bezier(.2, 0, 0, 1);
  --ease-flex: cubic-bezier(.34, 1.3, .64, 1);
}

/* Dark theme: follows the OS unless the page is forced to light */
@media (prefers-color-scheme: dark) {
  :root:not([data-theme="light"]) {
    --bg: #000000;
    --surface-1: #1C1C1E;
    --surface-2: #2C2C2E;
    --surface-3: #3A3A3C;
    --separator: rgba(255,255,255,.12);
    --text-1: #FFFFFF;
    --text-2: #9A9AA0;
    --text-3: #6E6E73;
    --tint: #0A84FF;
    --support: var(--lime-400);
    --support-text: var(--lime-400);
    --support-bg: var(--lime-950);
    --on-support-bg: var(--lime-400);
    --danger: #FF453A;
    --success: #30D158;
    --warning: #FF9F0A;
    --glass-bg: rgba(44,44,46,.72);
    --glass-border: rgba(255,255,255,.14);
    --glass-shadow: 0 8px 24px rgba(0,0,0,.40);
    --art-shadow: 0 12px 32px rgba(0,0,0,.45);
  }
}
/* Forced dark: same values as the media query above */
:root[data-theme="dark"] {
  --bg: #000000;
  --surface-1: #1C1C1E;
  --surface-2: #2C2C2E;
  --surface-3: #3A3A3C;
  --separator: rgba(255,255,255,.12);
  --text-1: #FFFFFF;
  --text-2: #9A9AA0;
  --text-3: #6E6E73;
  --tint: #0A84FF;
  --support: var(--lime-400);
  --support-text: var(--lime-400);
  --support-bg: var(--lime-950);
  --on-support-bg: var(--lime-400);
  --danger: #FF453A;
  --success: #30D158;
  --warning: #FF9F0A;
  --glass-bg: rgba(44,44,46,.72);
  --glass-border: rgba(255,255,255,.14);
  --glass-shadow: 0 8px 24px rgba(0,0,0,.40);
  --art-shadow: 0 12px 32px rgba(0,0,0,.45);
}

/* Glass */
.glass {
  background: var(--glass-bg);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-shadow);
  -webkit-backdrop-filter: var(--glass-blur);
  backdrop-filter: var(--glass-blur);
}
@supports not (backdrop-filter: blur(1px)) { .glass { background: var(--surface-2); } }
@media (prefers-reduced-transparency: reduce) {
  .glass { background: var(--surface-2); -webkit-backdrop-filter: none; backdrop-filter: none; }
}

/* Curated titles */
.title-curated { text-transform: lowercase; font-weight: 800; letter-spacing: -0.03em; }

/* Numbers that tick */
.mono { font-family: var(--font-mono); font-weight: 500; font-variant-numeric: tabular-nums; }

@media (prefers-reduced-motion: reduce) {
  * { animation-duration: 0.01ms !important; transition-duration: 120ms !important; }
}
```

---

## 13. Sources and confidence

### Verified from sources
- **Rebrand facts:** monochrome icon, blue active tab, black widgets, uncolored Library icons, heavier lowercase wordmark, curated playlists restyled. [MacRumors: iOS 27.2 icon](https://www.macrumors.com/2026/10/13/ios-27-2-apple-music-icon/) · [MacRumors: new look live on apple.com](https://www.macrumors.com/2026/10/21/apple-music-website-rebranded/) · [9to5Mac: iOS 27.2 design updates](https://9to5mac.com/2026/10/27/ios-27-2-adds-new-app-icon-for-apple-music-more-design-updates/) · [DesignRush: "made by sound" identity](https://news.designrush.com/apple-music-rebrand-fred-again-nest-acoustics-tbwa-media-arts-lab)
- **Artwork-tinted pages:** [9to5Mac: iOS 26.4 albums and playlists](https://9to5mac.com/2026/02/16/apple-music-in-ios-26-4-has-new-design-for-albums-playlists-and-more/) · [9to5Mac: iOS 27 artist pages](https://9to5mac.com/2026/06/19/apple-music-in-ios-27-introduces-new-design-changes-in-two-key-areas/)
- **Liquid Glass principles** (control layer, capsules, concentric corners, sparing use of custom glass, restraint with color in controls): [Apple HIG: Materials](https://developer.apple.com/design/human-interface-guidelines/materials) · [WWDC25: Meet Liquid Glass](https://developer.apple.com/videos/play/wwdc2025/219/) · [WWDC25: Get to know the new design system](https://developer.apple.com/videos/play/wwdc2025/356)
- **apple.com Apple Music page:** 10 px tiles and pill CTAs, from a third-party token extraction: [shadcn.io Apple Music DESIGN.md](https://www.shadcn.io/design/apple-music). Apple's link blue `#0066CC`: [Mobbin: Apple colors](https://mobbin.com/colors/brand/apple)
- **All contrast ratios** in 3.7 and 7 were computed with the WCAG 2.x formula, not estimated.

### Known gaps
- **No official Apple Music hex values exist.** Third-party "DESIGN.md" sites list the old red as `#fa243c` or `#fa233b`. That red is retired and is deliberately not used here.
- **iOS system gray ramp** (`#1C1C1E`, `#2C2C2E`, `#3A3A3C`, `#F2F2F7`, `#E5E5EA`, `#D1D1D6`) and the **Dynamic Type sizes** (34/41, 28/34, 22/28, 20/25, 17/22, 16/21, 15/20, 13/18, 12/16) come from memory of Apple's published values, not re-fetched this session. Check them against the HIG color and typography pages before treating them as canonical. Apple also adjusted its system colors in iOS 26, so the exact current values may differ slightly.
- **Rebrand is new.** Apple may still add color back to the icon. Revisit after the next Apple Music release.

### Our own choices (not Apple's)
Plus Jakarta Sans and DM Mono; the lime scale and its roles; weights and tracking; the glass opacity and blur values; the motion timings and easing; breakpoints, margins and grid; the artwork-tint recipe; Lucide as the icon set; the component dimensions.
