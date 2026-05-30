# Layer Specification: widgets (Self-Contained UI Blocks)

> **Layer Position:** 2 — May import from `features`, `entities`, and `shared`.

The `widgets` layer contains **self-contained compound UI sections** that compose multiple features and entities into reusable visual blocks. Widgets are the building blocks that pages assemble into full screens.

---

## 1. Slice: gallery_grid (Image Gallery Grid)

### 1.1 Purpose
A compound widget that combines the visual thumbnail grid (`entities/image`) with the text search bar (`features/search_images`) into a cohesive, scrollable gallery experience.

### 1.2 Visual Layout

```
+-------------------------------------------------------------+
|  [🔍]  Query: "sunset at the beach"                     (X) |  ← Search bar
+-------------------------------------------------------------+
|  [All]*   [ Nature ]   [ Documents ]   [ Food ]       [+]   |  ← Category chips
+-------------------------------------------------------------+
|  ┌─────────┐  ┌─────────┐  ┌─────────┐  ┌─────────┐        |
|  │ ████████ │  │ ████████ │  │ ████████ │  │ ████████ │        |
|  │ ████████ │  │ ████████ │  │ ████████ │  │ ████████ │        |  ← Thumbnail grid
|  │ 92% ████ │  │ 88% ████ │  │ 76% ████ │  │ 71% ████ │        |     (StaggeredGrid)
|  └─────────┘  └─────────┘  └─────────┘  └─────────┘        |
|  ┌─────────┐  ┌─────────┐  ┌─────────┐  ┌─────────┐        |
|  │ ████████ │  │ ████████ │  │ ████████ │  │ shimmer  │        |
|  │ ████████ │  │ ████████ │  │ ████████ │  │ loading  │        |
|  │ 65% ████ │  │ 61% ████ │  │ 58% ████ │  │ ░░░░░░░ │        |
|  └─────────┘  └─────────┘  └─────────┘  └─────────┘        |
+-------------------------------------------------------------+
```

### 1.3 Component Breakdown

| Sub-Component | Source Layer | Description |
|:--------------|:------------|:------------|
| `SearchBar` | `features/search_images/ui` | Text input with glass background |
| `CategoryChipRow` | `widgets/gallery_grid/ui` | Horizontal scrollable filter chips |
| `ThumbnailCard` | `widgets/gallery_grid/ui` | Individual image card with score badge |
| `ShimmerPlaceholder` | `shared/ui_kit` | Loading skeleton animation |

### 1.4 Behavioral Specs

- **Grid Layout:** `LazyVerticalStaggeredGrid` with 2 columns (portrait) or 3 columns (landscape).
- **Image Loading:** Coil `AsyncImage` with crossfade transition (250ms).
- **Match Badge:** Displays percentage score with color coding:
  - ≥ 85%: `Active Cyan` (#0EA5E9)
  - 60–84%: `Warning Amber` (#F59E0B)
  - < 60%: `Text Secondary` (#94A3B8)
- **Pull-to-Refresh:** Triggers a gallery rescan.
- **Long Press:** Opens multi-select mode for batch operations.

---

## 2. Slice: nearest_neighbors (Similar Images Row)

### 2.1 Purpose
A horizontal recommendation list displaying visually similar images related to a currently selected item.

### 2.2 Visual Layout

```
+-------------------------------------------------------------+
|  Similar Images                                    See All > |
+-------------------------------------------------------------+
|  ┌────────┐  ┌────────┐  ┌────────┐  ┌────────┐  ┌────────┐ |
|  │ ██████ │  │ ██████ │  │ ██████ │  │ ██████ │  │ ██████ │ |
|  │ ██████ │  │ ██████ │  │ ██████ │  │ ██████ │  │ ██████ │ |
|  │  97%   │  │  94%   │  │  91%   │  │  87%   │  │  83%   │ |
|  └────────┘  └────────┘  └────────┘  └────────┘  └────────┘ |
|     ◀────────── Horizontal Scroll ──────────▶                |
+-------------------------------------------------------------+
```

### 2.3 Behavioral Specs

- **Trigger:** Shown when a user taps on an image in the gallery or detail view.
- **Query:** Takes the selected image's embedding vector and runs a nearest-neighbor search.
- **Limit:** Displays top 10 results by default (configurable).
- **Layout:** `LazyRow` with `80dp × 80dp` square thumbnails.
- **Animation:** Items stagger in with `fadeIn + slideInHorizontally` with 30ms delay per item.

---

## 3. Slice: metrics_board (Database Statistics Dashboard)

### 3.1 Purpose
Displays real-time database statistics and system metrics on the settings or home screen.

### 3.2 Visual Layout

```
+-------------------------------------------------------------+
|  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐       |
|  │  📸 1,203    │  │  💾 96.4 MB  │  │  ⚡ 12ms     │       |
|  │  Indexed     │  │  DB Size     │  │  Avg Latency │       |
|  └──────────────┘  └──────────────┘  └──────────────┘       |
|  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐       |
|  │  🔄 847      │  │  📁 3,041    │  │  🧠 80 MB    │       |
|  │  Unindexed   │  │  Total Media │  │  Model Size  │       |
|  └──────────────┘  └──────────────┘  └──────────────┘       |
+-------------------------------------------------------------+
```

### 3.3 Data Sources

| Metric | Source | Update Frequency |
|:-------|:------|:----------------|
| Indexed Count | `ObjectBox.count()` | On DB change (reactive) |
| DB Size | `BoxStore.sizeOnDisk()` | Every 30 seconds |
| Avg Latency | `SearchViewModel.avgLatency` | Per search query |
| Unindexed | `MediaStoreCount - IndexedCount` | On gallery scan |
| Total Media | `MediaStore.Images.Media` | On content observer |
| Model Size | `File(modelPath).length()` | Once at startup |

### 3.4 Styling

- Each metric card uses `glassmorphicSurface()` modifier.
- Numbers animate with `AnimatedContent` when values change.
- Critical metrics (e.g., many unindexed images) pulse with a subtle glow animation.
