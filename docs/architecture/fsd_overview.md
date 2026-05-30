# FSD Architectural Overview: Project Iris

This document specifies the structural guidelines, layers flow, and import constraints of the **Iris** on-device semantic image RAG system, implementing the **Feature-Sliced Design (FSD)** methodology.

---

## 1. What is Feature-Sliced Design?

Feature-Sliced Design is a front-end architectural methodology that organizes code into **horizontal layers** (by technical responsibility) and **vertical slices** (by business domain). It was originally designed for web applications but adapts elegantly to native mobile development.

### Core Principles:
- **Unidirectional Dependency Flow** — Imports can only flow **downward** through the layer stack. Upper layers depend on lower layers, never the reverse.
- **High Cohesion, Low Coupling** — Each slice encapsulates a complete business domain. Cross-slice communication must go through the layer below.
- **Explicit Public APIs** — Each slice exposes only what it intends to share via a clearly defined public surface.

---

## 2. Architectural Layers & Import Flows

FSD decomposes the native Kotlin codebase into **6 standard layers** ordered by ascending responsibility:

```
 ┌─────────────────────────────────────────────────────────────────────────┐
 │  app                                                                   │
 │  Application initialization, global DI (Hilt), theme tokens,          │
 │  navigation graph, permission orchestration                            │
 ├─────────────────────────────────────────────────────────────────────────┤
                          │ calls ▼
 ├─────────────────────────────────────────────────────────────────────────┤
 │  pages                                                                 │
 │  Full-screen Compose layouts, MVI state orchestration per screen,      │
 │  ViewModel scoping, lifecycle management                               │
 ├─────────────────────────────────────────────────────────────────────────┤
                          │ uses ▼
 ├─────────────────────────────────────────────────────────────────────────┤
 │  widgets                                                               │
 │  Self-contained compound UI sections (GalleryGrid, MetricsBoard,      │
 │  NearestNeighborsRow), composing multiple features/entities            │
 ├─────────────────────────────────────────────────────────────────────────┤
                          │ injects ▼
 ├─────────────────────────────────────────────────────────────────────────┤
 │  features                                                              │
 │  Interactive, state-mutating user actions (SearchImages,               │
 │  ResolveDuplicates, IndexGallery), encapsulating business logic        │
 ├─────────────────────────────────────────────────────────────────────────┤
                          │ binds ▼
 ├─────────────────────────────────────────────────────────────────────────┤
 │  entities                                                              │
 │  Core business models & database schemas (ImageEntity,                 │
 │  ConfigEntity), ObjectBox HNSW index definitions                       │
 ├─────────────────────────────────────────────────────────────────────────┤
                          │ uses ▼
 ├─────────────────────────────────────────────────────────────────────────┤
 │  shared                                                                │
 │  NDK JNI bridges (clip.cpp), database clients, base MVI ViewModels,   │
 │  reusable UI kit (glassmorphism, shimmer), utility extensions          │
 └─────────────────────────────────────────────────────────────────────────┘
```

---

## 3. Directory Schema Rules

Each layer is divided into **Slices** (business domains) and **Segments** (technical concerns).

### Slices
Group files around a common business domain. For example, `entities/image` represents the local image domain. **Slices can never import directly from other slices in the same layer** — they must communicate through the layer below.

### Segments
Divide slices by technical role. Standard segments are:

| Segment | Purpose | Example |
|:--------|:--------|:--------|
| `ui` | Jetpack Compose views, layouts, visual components | `SearchBar.kt`, `GalleryGrid.kt` |
| `model` | ViewModels, StateFlow state managers, business logic | `SearchViewModel.kt`, `GalleryState.kt` |
| `api` | Database, Network, or local media scanner interfaces | `ImageDao.kt`, `MediaScanner.kt` |
| `lib` | Local slice-specific utilities and helpers | `VectorMath.kt`, `BitmapUtils.kt` |

### Physical Directory Structure
```
app/src/main/java/com/example/iris/
├── app/                        # Layer: Application
│   ├── di/                     # Hilt modules
│   ├── navigation/             # NavGraph, NavHost
│   └── theme/                  # Color tokens, Typography, Shape
├── pages/                      # Layer: Pages
│   ├── gallery/ui/             # GalleryPage composable
│   ├── settings/ui/            # SettingsPage composable
│   └── detail/ui/              # DetailPage composable
├── widgets/                    # Layer: Widgets
│   ├── gallery_grid/ui/        # GalleryGrid compound widget
│   ├── nearest_neighbors/ui/   # NearestNeighborsRow widget
│   └── metrics_board/ui/       # MetricsBoard widget
├── features/                   # Layer: Features
│   ├── search_images/model/    # SearchViewModel
│   ├── resolve_duplicates/model/
│   └── index_gallery/model/    # IndexingViewModel
├── entities/                   # Layer: Entities
│   ├── image/api/              # ImageEntity, ImageDao
│   └── config/api/             # ConfigEntity
└── shared/                     # Layer: Shared
    ├── ml/                     # ClipJniBridge, NativeLib
    ├── db/                     # ObjectBox init, BoxStore provider
    └── ui_kit/                 # BaseViewModel, Shimmer, Glass modifiers
```

---

## 4. Import Constraint Matrix

| Source Layer ↓ / Target → | app | pages | widgets | features | entities | shared |
|:--------------------------|:---:|:-----:|:-------:|:--------:|:--------:|:------:|
| **app**                   | —   | ✅    | ✅      | ✅       | ✅       | ✅     |
| **pages**                 | ❌  | —     | ✅      | ✅       | ✅       | ✅     |
| **widgets**               | ❌  | ❌    | —       | ✅       | ✅       | ✅     |
| **features**              | ❌  | ❌    | ❌      | —        | ✅       | ✅     |
| **entities**              | ❌  | ❌    | ❌      | ❌       | —        | ✅     |
| **shared**                | ❌  | ❌    | ❌      | ❌       | ❌       | —      |

> ✅ = Import allowed | ❌ = Import forbidden

---

## 5. Cross-Slice Communication

When two slices in the same layer need to interact, they **must not** import each other directly. Instead:

1. **Define a shared abstraction** in the `shared` or `entities` layer.
2. **Inject the abstraction** via Hilt dependency injection.
3. **Bind the implementation** in the `app/di` module.

This ensures slices remain decoupled and independently testable.
