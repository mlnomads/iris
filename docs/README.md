# 🌸 Iris — On-Device Semantic Image RAG

> **AI-powered photo search & organization using CLIP embeddings + HNSW vector indexing — 100% on-device, zero cloud dependency.**

---

## System Architecture

```mermaid
graph TB
    subgraph APP["🔷 app — Application Shell"]
        DI["Hilt DI Modules"]
        NAV["Navigation Graph"]
        THEME["Theme System<br/>(Colors, Typography, Shape)"]
        PERMS["Permission<br/>Orchestrator"]
    end

    subgraph PAGES["📄 pages — Full-Screen Layouts"]
        GP["GalleryPage"]
        DP["DetailPage"]
        SP["SettingsPage"]
        CP["ClustersPage<br/>(v2)"]
    end

    subgraph WIDGETS["🧩 widgets — Compound UI Blocks"]
        GG["GalleryGrid<br/>(Search + Thumbnails)"]
        NN["NearestNeighborsRow<br/>(Similar Images)"]
        MB["MetricsBoard<br/>(DB Statistics)"]
    end

    subgraph FEATURES["⚡ features — Business Actions"]
        SI["SearchImages<br/>(Text → Vector → HNSW)"]
        RD["ResolveDuplicates<br/>(Cosine Clustering)"]
        IG["IndexGallery<br/>(Batch CLIP Encode)"]
    end

    subgraph ENTITIES["📦 entities — Data Models"]
        IE["ImageEntity<br/>(@HnswIndex 512D)"]
        CE["ConfigEntity<br/>(Inference Settings)"]
        MS["MediaStore<br/>Catalog Scanner"]
    end

    subgraph SHARED["🔧 shared — Infrastructure"]
        CLIP["ClipJniBridge<br/>(NDK JNI → clip.cpp)"]
        DB["ObjectBox Provider<br/>(BoxStore + HNSW)"]
        MVI["BaseViewModel<br/>(MVI StateFlow)"]
        UIKIT["UI Kit<br/>(Glass, Shimmer, Tokens)"]
    end

    %% App → Pages
    APP -->|"calls"| PAGES

    %% Pages → Widgets
    GP -->|"uses"| GG
    GP -->|"uses"| IG
    DP -->|"uses"| NN
    SP -->|"uses"| MB

    %% Widgets → Features
    GG -->|"injects"| SI
    NN -->|"queries"| SI

    %% Features → Entities
    SI -->|"reads"| IE
    RD -->|"reads"| IE
    IG -->|"writes"| IE
    IG -->|"scans"| MS
    SP -->|"reads/writes"| CE

    %% Features → Shared
    SI -->|"encodes text"| CLIP
    IG -->|"encodes images"| CLIP
    SI -->|"HNSW query"| DB
    IG -->|"bulk insert"| DB

    %% Entities → Shared
    IE -->|"persisted in"| DB
    CE -->|"persisted in"| DB

    %% Shared internal
    CLIP -.->|"ViT-B/32 Q4_0<br/>GGUF model"| CLIP
    MVI -.->|"StateFlow +<br/>SharedFlow"| MVI

    %% Styling
    classDef appStyle fill:#1e3a5f,stroke:#0ea5e9,stroke-width:2px,color:#f8fafc
    classDef pageStyle fill:#1a2744,stroke:#8b5cf6,stroke-width:2px,color:#f8fafc
    classDef widgetStyle fill:#1a2744,stroke:#f59e0b,stroke-width:2px,color:#f8fafc
    classDef featureStyle fill:#1a2744,stroke:#f43f5e,stroke-width:2px,color:#f8fafc
    classDef entityStyle fill:#1a2744,stroke:#10b981,stroke-width:2px,color:#f8fafc
    classDef sharedStyle fill:#111827,stroke:#94a3b8,stroke-width:2px,color:#f8fafc

    class DI,NAV,THEME,PERMS appStyle
    class GP,DP,SP,CP pageStyle
    class GG,NN,MB widgetStyle
    class SI,RD,IG featureStyle
    class IE,CE,MS entityStyle
    class CLIP,DB,MVI,UIKIT sharedStyle
```

---

## Data Flow: Semantic Search Pipeline

```mermaid
sequenceDiagram
    actor User
    participant UI as GalleryPage
    participant VM as SearchViewModel
    participant CLIP as ClipJniBridge (JNI)
    participant DB as ObjectBox (HNSW)

    User->>UI: Types "neon sunset"
    UI->>VM: SearchEvent.UpdateQuery("neon sunset")
    Note over VM: Debounce 350ms
    VM->>VM: SearchEvent.TriggerSearch

    VM->>CLIP: encodeText("neon sunset")
    CLIP-->>VM: FloatArray[512] (unit vector)

    VM->>DB: nearestNeighbors(embedding, vector, limit=20)
    DB-->>VM: List<ImageEntity> + distances

    VM->>VM: Convert distance → score%
    VM-->>UI: SearchState(results=[...], latency=23ms)

    UI->>User: Staggered fade-in of matched images
```

---

## Data Flow: Image Indexing Pipeline

```mermaid
sequenceDiagram
    actor User
    participant UI as GalleryPage
    participant VM as IndexViewModel
    participant MS as MediaStore Scanner
    participant CLIP as ClipJniBridge (JNI)
    participant DB as ObjectBox

    User->>UI: Opens app / Pull to refresh
    UI->>VM: IndexEvent.StartIndexing

    VM->>MS: findUnindexed()
    MS-->>VM: List<UnindexedImage> (847 items)
    VM-->>UI: IndexState(status=INDEXING, total=847)

    loop For each batch of 8 images
        VM->>VM: Load & resize Bitmap (224×224)
        VM->>CLIP: encodeImage(bitmap)
        CLIP-->>VM: FloatArray[512]
        VM->>DB: upsert(ImageEntity)
        VM-->>UI: IndexState(processed=n, current="IMG_xxx.jpg")
    end

    VM-->>UI: IndexState(status=COMPLETED, processed=847)
```

---

## Documentation Index

### 📐 Architecture
Core system design, FSD methodology, and dependency constraints.

| Document | Description |
|:---------|:------------|
| [FSD Overview](architecture/fsd_overview.md) | Layer hierarchy, import rules, directory schema, slice/segment structure |
| [Dependency Rules](architecture/dependency_rules.md) | Forbidden patterns, anti-patterns, Gradle module strategy, lint enforcement |

---

### 📦 Layer Specifications
Detailed specs for each FSD layer — from shared infrastructure up to the app shell.

| Layer | Position | Document | Key Contents |
|:------|:---------|:---------|:-------------|
| **shared** | 5 (Bottom) | [shared.md](layers/shared.md) | CLIP JNI bridge, ObjectBox provider, BaseViewModel, UI Kit tokens |
| **entities** | 4 | [entities.md](layers/entities.md) | ImageEntity HNSW schema, MediaStore scanner, ConfigEntity |
| **features** | 3 | [features.md](layers/features.md) | SearchImages, ResolveDuplicates, IndexGallery ViewModels |
| **widgets** | 2 | [widgets.md](layers/widgets.md) | GalleryGrid, NearestNeighborsRow, MetricsBoard |
| **pages** | 1 | [pages.md](layers/pages.md) | GalleryPage, DetailPage, SettingsPage wireframes & navigation |
| **app** | 0 (Top) | [app.md](layers/app.md) | Hilt DI, theme system, permission orchestration, navigation graph |

---

### 🎨 Design System
Visual language, component states, motion choreography, and wireframes.

| Document | Description |
|:---------|:------------|
| [Design System](design/design_system.md) | Color tokens, typography, spacing grid, interactive states, motion curves, accessibility |
| [Wireframes](design/wireframes.md) | Detailed ASCII wireframes for all screens with FSD layer annotations |

---

### 🔌 API Reference
Internal interface contracts between FSD layers.

| Document | Description |
|:---------|:------------|
| [Internal Interfaces](api/internal_interfaces.md) | JNI bridge API, ImageRepository, MediaStoreScanner, ConfigRepository, MVI contracts |

---

### 🧪 Testing
Testing strategy, test specifications, and CI pipeline.

| Document | Description |
|:---------|:------------|
| [Testing Strategy](testing/testing_strategy.md) | Test pyramid, layer-by-layer test specs, example tests, coverage targets, CI config |

---

### 📋 Product Management (SPM)
Backlog, sprint planning, estimation, risk assessment, and quality metrics.

| Document | Description |
|:---------|:------------|
| [Product Backlog](spm/product_backlog.md) | MoSCoW-prioritized user stories with INVEST validation, acceptance criteria, and story map |
| [Sprint Planning](spm/sprint_planning.md) | Process model selection, WBS, PERT 3-point estimates, critical path, release Gantt |
| [Risk & Metrics](spm/risk_and_metrics.md) | Impact×Likelihood matrix, GQM metric trees, FURPS+ assessment, anti-pattern watchlist |



## Tech Stack Summary

| Component | Technology | Purpose |
|:----------|:-----------|:--------|
| **Language** | Kotlin 2.0 | Primary language |
| **UI Framework** | Jetpack Compose + Material 3 | Declarative UI |
| **Architecture** | MVI (Model-View-Intent) | Unidirectional data flow |
| **Structure** | Feature-Sliced Design (FSD) | Codebase organization |
| **DI** | Hilt (Dagger) | Dependency injection |
| **ML Engine** | clip.cpp via JNI (NDK) | On-device CLIP inference |
| **Vector DB** | ObjectBox (HNSW index) | Cosine-distance nearest-neighbor |
| **Model Format** | GGUF Q4_0 (ViT-B/32) | Quantized for mobile |
| **Async** | Kotlin Coroutines + Flow | Reactive streams |
| **Image Loading** | Coil | Async image loading |
| **Testing** | JUnit 5 + MockK + Turbine | Unit & integration tests |

---

## Quick Start

```bash
# Clone
git clone https://github.com/example/iris.git
cd iris

# Build
./gradlew assembleDebug

# Run tests
./gradlew testDebugUnitTest

# Install on device
./gradlew installDebug
```

---

> **Privacy First:** All inference and vector search happens on-device. Your photos never leave your phone.
