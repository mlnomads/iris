# UI/UX Design System: Iris

This document establishes the official visual language, user experience (UX) guidelines, and user interface (UI) component specifications for **Iris**. It defines color tokens, typography systems, component states, and motion choreography.

---

## 1. Visual Design Philosophy

**Iris** adopts a **Deep Tech / Futuristic Dark Mode** aesthetic. It moves away from generic grey cards by utilizing subtle deep-blue HSL values, high-contrast neon vector accents, and semi-transparent frosted card grids (glassmorphism) that blend beautifully with the user's media content.

### Design Pillars

| Pillar | Description |
|:-------|:------------|
| **Depth** | Multiple surface elevation levels create visual hierarchy |
| **Precision** | Clean geometric layouts with exact 8dp grid alignment |
| **Intelligence** | UI communicates the AI-powered nature of the app through vector-inspired accents |
| **Immersion** | The user's photos are the hero — UI elements support, never compete |

---

## 2. Color System & Token Mapping

All colors are chosen to balance contrast, support visual hierarchy, and look outstanding on OLED screens.

### 2.1 Core Palette

| Token | HEX | HSL | Usage |
|:------|:----|:----|:------|
| **Primary Background** | `#070A13` | `hsl(225, 45%, 5%)` | Base canvas, nav bar backing |
| **Elevated Surface** | `#111827` | `hsl(220, 40%, 11%)` | Cards, containers, bottom sheets |
| **Deep Surface** | `#0F172A` | `hsl(222, 47%, 11%)` | Nested cards, input fields |
| **Glassmorphic Surface** | `rgba(15,23,42,0.45)` | `hsla(222,47%,11%,0.45)` | Floating panels (+ `blur:16dp`) |

### 2.2 Accent Colors

| Token | HEX | HSL | Usage |
|:------|:----|:----|:------|
| **Active Cyan** | `#0EA5E9` | `hsl(190, 100%, 50%)` | Primary actions, high-confidence highlights |
| **Excitation Pink** | `#F43F5E` | `hsl(328, 100%, 54%)` | Selection borders, errors, destructive actions |
| **Success Green** | `#10B981` | `hsl(142, 70%, 50%)` | Completed states, high-confidence tags |
| **Warning Amber** | `#F59E0B` | `hsl(38, 92%, 50%)` | Progress indicators, moderate confidence |

### 2.3 Text Colors

| Token | HEX | HSL | Usage |
|:------|:----|:----|:------|
| **Text Primary** | `#F8FAFC` | `hsl(210, 40%, 98%)` | Headers, input text, metrics |
| **Text Secondary** | `#94A3B8` | `hsl(215, 16%, 65%)` | Descriptions, subtitles, metadata |
| **Text Disabled** | `#475569` | `hsl(215, 19%, 35%)` | Disabled elements |

### 2.4 Gradient Definitions

```
Primary Button Gradient:   linear-gradient(135deg, #0EA5E9, #2563EB)
Header Accent Gradient:    linear-gradient(90deg, #0EA5E9, #8B5CF6)
Danger Gradient:           linear-gradient(135deg, #F43F5E, #E11D48)
Success Gradient:          linear-gradient(135deg, #10B981, #059669)
```

---

## 3. Typography & Font Hierarchy

### 3.1 Font Stack

| Role | Font Family | Source |
|:-----|:-----------|:-------|
| **Primary Headings** | **Outfit** | Google Fonts — Rounded, geometric, premium |
| **Body & UI** | **Inter** | Google Fonts — Maximum legibility at small sizes |
| **Metadata & Code** | **Roboto Mono** | Google Fonts — Monospaced for vectors, latency |

### 3.2 Type Scale

| Style | Font | Weight | Size | Line Height | Usage |
|:------|:-----|:-------|:-----|:------------|:------|
| Display Large | Outfit | 700 (Bold) | 32sp | 40sp | Screen titles |
| Display Medium | Outfit | 600 (Semi) | 24sp | 32sp | Section headers |
| Title Medium | Outfit | 600 (Semi) | 20sp | 26sp | Card headers |
| Body Large | Inter | 400 (Regular) | 16sp | 24sp | Primary body text |
| Body Medium | Inter | 400 (Regular) | 14sp | 20sp | Descriptions, details |
| Body Small | Inter | 400 (Regular) | 12sp | 16sp | Captions, helper text |
| Label Large | Inter | 500 (Medium) | 14sp | 20sp | Button text |
| Mono Medium | Roboto Mono | 500 (Medium) | 12sp | 16sp | Vector printouts, latency |

---

## 4. Spacing & Layout Grid

### 4.1 Base Grid: 8dp

All dimensions are multiples of `8dp`:

| Token | Value | Usage |
|:------|:------|:------|
| `space-xs` | 4dp | Icon-to-text gap |
| `space-sm` | 8dp | Compact padding |
| `space-md` | 16dp | Standard padding, card margins |
| `space-lg` | 24dp | Section spacing |
| `space-xl` | 32dp | Screen-level padding |
| `space-2xl` | 48dp | Major section breaks |

### 4.2 Component Dimensions

| Component | Dimension | Value |
|:----------|:----------|:------|
| **Card Corner Radius** | Border radius | 16dp |
| **Button Corner Radius** | Border radius | 8dp |
| **Chip Corner Radius** | Border radius | 20dp (pill) |
| **Thumbnail Size (Grid)** | Width | Fill (2-col / 3-col) |
| **Thumbnail Size (Row)** | Square | 80dp × 80dp |
| **Bottom Nav Height** | Height | 64dp |
| **Search Bar Height** | Height | 48dp |
| **Top App Bar Height** | Height | 56dp |

### 4.3 Surface Hierarchy

```
Level 0 — Background (#070A13)           base canvas
Level 1 — Surface (#111827)              cards, containers
Level 2 — Deep Surface (#0F172A)         nested cards, inputs
Level 3 — Glassmorphic (rgba + blur)     floating panels, overlays
```

---

## 5. UI Element Interactive States

### 5.1 Primary Action Buttons

| State | Visual Treatment |
|:------|:----------------|
| **Idle** | Solid gradient `from(#0EA5E9) to(#2563EB)`. Text `#F8FAFC`. No shadow. |
| **Pressed** | Scale to `98%`. Gradient darkens 10%. Duration: 100ms. |
| **Focused** | 2dp outer stroke in `#F8FAFC` with 4dp spacing. |
| **Disabled** | Opacity falls to `25%`. Text `#64748B`. Non-interactive cursor. |

### 5.2 Image Thumbnails

| State | Visual Treatment |
|:------|:----------------|
| **Idle** | 8dp corner rounding. Standard display. |
| **Touch Hold** | Scale to `103%`. 2.5dp accent-colored border. Show match badge. |
| **Selected** | Checkmark badge (top-right). Outer glow border. |

### 5.3 Search Bar

| State | Visual Treatment |
|:------|:----------------|
| **Empty** | Placeholder text in `#475569`. Magnifying glass icon. |
| **Focused** | Bottom border transitions to `Active Cyan`. Icon animates. |
| **Active Query** | Clear (X) button appears. Results count badge. |

### 5.4 Category Chips

| State | Visual Treatment |
|:------|:----------------|
| **Unselected** | `Deep Surface` background. `Text Secondary` label. |
| **Selected** | `Active Cyan` background at 15% opacity. Cyan border. Cyan text. |
| **Pressed** | Scale to `96%`. Background lightens. |

---

## 6. Motion & Transition Choreography

### 6.1 Easing Curves

```
Standard:     cubic-bezier(0.4, 0.0, 0.2, 1.0)   250ms    General transitions
Decelerate:   cubic-bezier(0.0, 0.0, 0.2, 1.0)   200ms    Elements entering
Accelerate:   cubic-bezier(0.4, 0.0, 1.0, 1.0)   150ms    Elements exiting
Overshoot:    cubic-bezier(0.34, 1.56, 0.64, 1)   320ms    Excited entry (badges, FABs)
```

### 6.2 Key Animations

| Animation | Trigger | Description | Duration |
|:----------|:--------|:------------|:---------|
| **Pulse Wave** | Text search | Radial gradient ripple from search bar downward | 400ms |
| **Staggered Fade-In** | Search results | Items fade in sequentially with 15ms delay per item + 8dp upward slide | 250ms + stagger |
| **Cluster Slerp** | Tab switch (Clusters) | Spherical linear interpolation camera transition | 400ms |
| **Shimmer Sweep** | Image loading | L-to-R gradient sweep on skeleton placeholders | 1200ms (∞ loop) |
| **Score Badge Pop** | Result display | Badge scales from 0→110%→100% with overshoot spring | 320ms |
| **Page Transition** | Navigation | Shared element transition for images, fade for content | 350ms |

---

## 7. Iconography

### 7.1 Icon Style
- Use **Material Symbols Rounded** (variable weight: 400, grade: 0, optical size: 24).
- Icon size: `24dp` for navigation, `20dp` for inline actions.
- Icon color: `Text Secondary` by default, `Active Cyan` when active.

### 7.2 Key Icons

| Icon | Symbol | Context |
|:-----|:-------|:--------|
| Search | `search` | Search bar, gallery filter |
| Home | `home` | Bottom navigation |
| Settings | `settings` | Bottom navigation, top bar |
| Close | `close` | Dismiss, clear search |
| Check | `check_circle` | Multi-select, completed |
| Share | `share` | Image detail actions |
| Delete | `delete` | Image removal |
| Cluster | `hub` | Cluster visualization |
| Info | `info` | Image metadata |
| Tag | `label` | Semantic tagging |

---

## 8. Accessibility

| Requirement | Implementation |
|:------------|:---------------|
| **Min Touch Target** | 48dp × 48dp for all interactive elements |
| **Contrast Ratio** | ≥ 4.5:1 for body text, ≥ 3:1 for large text |
| **Content Descriptions** | All images have `contentDescription` for TalkBack |
| **Focus Order** | Logical top-to-bottom, left-to-right reading order |
| **Reduced Motion** | Respect `Settings.Global.ANIMATOR_DURATION_SCALE` |
