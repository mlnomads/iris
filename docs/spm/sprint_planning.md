# Iris — Sprint Planning & Estimation

> Frameworks applied: **WBS**, **PERT 3-Point**, **Critical Path Method**, **Two-Level Planning**

---

## 1. Process Model Recommendation

### Why **Scrum + XP Hybrid** (not pure Kanban, not Waterfall)

| Factor | Iris Characteristic | Model Fit |
|:-------|:-------------------|:----------|
| **Team Size** | Solo / small team | Scrum (lightweight) + XP (pair coding optional) |
| **Requirements Clarity** | Specs are detailed (FSD docs) but UX needs iteration | Agile — incremental prototyping |
| **Technical Risk** | High — JNI/NDK, HNSW tuning, GGUF model loading | XP's TDD + Spiral's risk-first approach |
| **Change Frequency** | Moderate — core features stable, UX will evolve | Scrum sprints absorb change between sprints |
| **Delivery Pressure** | Not on a deadline; quality > speed | Sustainable pace (XP principle) |

**Selection Rule Applied:** "Large/complex/change-prone → Agile" (processes.md). The JNI bridge and HNSW integration carry high *means uncertainty* — Agile resolves means and ends simultaneously.

### Recommended Practices

| From Scrum | From XP | From Lean |
|:-----------|:--------|:----------|
| 2-week sprints | TDD (test before code) | Eliminate waste |
| Sprint Planning, Review, Retro | Continuous Integration | Deliver fast |
| Product Backlog + Sprint Backlog | Simple Design (YAGNI) | Decide late on UX details |
| Velocity tracking | Refactoring over technical debt | Build quality in |

### Sprint Configuration

| Parameter | Value |
|:----------|:------|
| Sprint Duration | **2 weeks** (10 working days) |
| Sprint Planning | 2 hours (half of 4hr recommendation for 2-week sprint) |
| Daily Stand-up | 10 minutes (solo → written log; team → 15 min) |
| Sprint Review | 1 hour demo |
| Retrospective | 30 minutes |

---

## 2. Work Breakdown Structure (WBS)

### Sprint 1 — Foundation (shared + entities layers)

```
Sprint 1: Foundation
├── T-001: Project Setup (Gradle, Hilt, ObjectBox deps)           [2 days]
├── T-002: CLIP JNI Bridge
│   ├── T-002a: CMakeLists.txt + clip.cpp integration              [2 days]
│   ├── T-002b: ClipJniBridge.kt JNI declarations                  [0.5 day]
│   ├── T-002c: L2 normalization + thread safety                   [0.5 day]
│   └── T-002d: Unit tests (vector dimension, normalization)       [1 day]
├── T-003: ObjectBox HNSW Schema
│   ├── T-003a: ImageEntity + @HnswIndex definition                [0.5 day]
│   ├── T-003b: ObjectBoxProvider + BoxStore init                  [0.5 day]
│   ├── T-003c: ImageRepository implementation                     [1 day]
│   └── T-003d: Integration tests (HNSW nearest-neighbor)          [1 day]
├── T-004: MediaStore Catalog Scanner
│   ├── T-004a: ContentResolver query + cursor mapping             [1 day]
│   └── T-004b: Diff algorithm (unindexed detection)               [0.5 day]
└── T-005: Base MVI Architecture
    ├── T-005a: BaseViewModel (StateFlow + SharedFlow)             [0.5 day]
    └── T-005b: ConfigEntity + ConfigRepository                    [0.5 day]
                                                          TOTAL: ~12 days
```

### Sprint 2 — Core Features (features + pages layers)

```
Sprint 2: Core Features
├── T-006: Index Gallery Feature
│   ├── T-006a: IndexViewModel + MVI contract                     [1 day]
│   ├── T-006b: Foreground Service + notification                 [1.5 days]
│   ├── T-006c: Batch processing pipeline (load→encode→store)     [1.5 days]
│   └── T-006d: Unit tests (state transitions, pause/resume)      [1 day]
├── T-007: Search Feature
│   ├── T-007a: SearchViewModel + MVI contract                    [1 day]
│   ├── T-007b: Debounce logic + query pipeline                   [0.5 day]
│   ├── T-007c: Score calculation + result ranking                 [0.5 day]
│   └── T-007d: Unit tests (debounce, state, error handling)       [1 day]
├── T-008: Gallery Page
│   ├── T-008a: GalleryPage scaffold (TopBar, BottomNav)           [0.5 day]
│   ├── T-008b: GalleryGrid widget (LazyVerticalStaggeredGrid)    [1 day]
│   └── T-008c: SearchBar composable + integration                 [0.5 day]
├── T-009: Detail Page
│   ├── T-009a: DetailPage layout + zoomable image                 [1 day]
│   └── T-009b: Metadata bar + delete action                      [0.5 day]
├── T-010: Settings Page
│   ├── T-010a: SettingsPage layout + thread slider                [0.5 day]
│   └── T-010b: Config persistence integration                    [0.5 day]
└── T-011: Permission Flow
    └── T-011a: Permission request screen + rationale              [0.5 day]
                                                          TOTAL: ~12.5 days
```

---

## 3. PERT 3-Point Estimates

Using `Te = (To + 4Tm + Tp) / 6` and `σ = (Tp - To) / 6`:

| Task | Optimistic (To) | Most Likely (Tm) | Pessimistic (Tp) | **Te** | **σ** | **1σ Range** |
|:-----|:----------------|:-----------------|:-----------------|:-------|:------|:-------------|
| T-002: CLIP JNI Bridge | 2.5 days | 4 days | 8 days | **4.4 days** | 0.9 | 3.5–5.3 days |
| T-003: ObjectBox HNSW | 1.5 days | 3 days | 6 days | **3.3 days** | 0.8 | 2.5–4.0 days |
| T-004: MediaStore Scanner | 1 day | 1.5 days | 3 days | **1.7 days** | 0.3 | 1.3–2.0 days |
| T-006: Index Gallery | 3 days | 5 days | 10 days | **5.5 days** | 1.2 | 4.3–6.7 days |
| T-007: Search Feature | 2 days | 3 days | 6 days | **3.3 days** | 0.7 | 2.7–4.0 days |
| T-008: Gallery Page | 1.5 days | 2 days | 4 days | **2.3 days** | 0.4 | 1.8–2.6 days |

### Project-Level Estimate (Sprint 1 + Sprint 2)

```
Total Te = 4.4 + 3.3 + 1.7 + 1.0 + 5.5 + 3.3 + 2.3 + 1.5 + 0.5 + 0.5 = ~24 days
Total σ  = √(0.9² + 0.8² + 0.3² + ... ) ≈ 2.0 days

68% confidence: 22 – 26 working days (4.4 – 5.2 weeks)
95% confidence: 20 – 28 working days (4.0 – 5.6 weeks)
```

> **Cone of Uncertainty applied:** We are past "Requirements Elicitation" (specs are detailed) and into "Formulating Approaches" → variability factor 1.25×–0.8×. The PERT range already captures this.

---

## 4. Critical Path Analysis

```
START ──▶ T-001 ──▶ T-002a ──▶ T-002b ──▶ T-005a ──▶ T-006a ──▶ T-006c ──▶ T-007a ──▶ T-008b ──▶ END
          (2d)     (2d)      (0.5d)    (0.5d)     (1d)       (1.5d)    (1d)       (1d)
                                                                                     
                   T-003a ──▶ T-003c ──────────────────▶ T-007b ──▶ (joins T-008b)
                   (0.5d)    (1d)                       (0.5d)

                   T-004a ──▶ T-004b ──────────────────▶ T-006b ──▶ (joins T-006c)
                   (1d)      (0.5d)                     (1.5d)
```

### Critical Path (longest):
```
T-001 → T-002a → T-002b → T-005a → T-006a → T-006c → T-007a → T-008b → T-009a → T-010a
  2d      2d      0.5d     0.5d      1d       1.5d     1d       1d       1d       0.5d  = 11 days
```

### Slack Paths:
- **T-003 (ObjectBox)**: Can start in parallel with T-002a. Has ~1 day slack.
- **T-004 (MediaStore)**: Can start in parallel with T-002a. Has ~1.5 days slack.
- **T-009 (Detail Page)**: Has ~0.5 days slack.

### Key Dependencies

| Dependency | Type | Rationale |
|:-----------|:-----|:----------|
| T-001 → T-002, T-003, T-004 | FS | Gradle setup required before any code |
| T-002 → T-006, T-007 | FS | JNI bridge needed before features can encode |
| T-003 → T-007 | FS | ObjectBox schema needed for HNSW queries |
| T-005 → T-006, T-007, T-008 | FS | BaseViewModel needed for all feature VMs |
| T-007 → T-008 | FS | Search VM needed before gallery page integration |

---

## 5. Sprint 1 Plan

### Sprint Goal
> **"Build the AI foundation: CLIP inference, vector storage, and gallery scanning — all working end-to-end with passing tests."**

### Capacity
| Parameter | Value |
|:----------|:------|
| Working days | 10 |
| Hours/day | 6 (sustainable pace — XP principle) |
| Total capacity | 60 hours |
| Buffer (15%) | 9 hours |
| Available | 51 hours |

### Selected Stories: US-002 (Index Gallery) — 13 SP

| Task | Estimate | Assignee |
|:-----|:---------|:---------|
| T-001: Project Setup | 12h | Developer |
| T-002: CLIP JNI Bridge (all subtasks) | 24h | Developer |
| T-003: ObjectBox HNSW Schema (all subtasks) | 16h | Developer |
| T-004: MediaStore Scanner | 10h | Developer |
| T-005: Base MVI Architecture | 6h | Developer |
| **Total** | **68h** → exceeds capacity | |

**Adjustment:** Move T-003d (HNSW integration tests) and T-004b (diff algorithm) to Sprint 2 start. Revised: **54h** → fits within 51h available + 9h buffer.

### Sprint 1 — Iteration Burndown Target
```
Day 1-2:   T-001 (setup) + T-002a starts          ▓▓░░░░░░░░
Day 3-4:   T-002a complete + T-002b/c              ▓▓▓▓░░░░░░
Day 5:     T-002d (JNI tests) + T-003a starts      ▓▓▓▓▓░░░░░
Day 6-7:   T-003b/c (ObjectBox provider + repo)    ▓▓▓▓▓▓▓░░░
Day 8:     T-004a (MediaStore scanner)              ▓▓▓▓▓▓▓▓░░
Day 9:     T-005a/b (BaseViewModel + Config)        ▓▓▓▓▓▓▓▓▓░
Day 10:    Integration testing + buffer             ▓▓▓▓▓▓▓▓▓▓
```

---

## 6. Release Plan (Gantt Overview)

```
Sprint 1 (Wk 1-2)     Sprint 2 (Wk 3-4)     Sprint 3 (Wk 5-6)     Sprint 4 (Wk 7-8)
┌──────────────────┐  ┌──────────────────┐  ┌──────────────────┐  ┌──────────────────┐
│ ▓▓ CLIP JNI      │  │ ▓▓ Search VM     │  │ ▓▓ Pull-refresh  │  │ ▓▓ Duplicates    │
│ ▓▓ ObjectBox     │  │ ▓▓ Index VM      │  │ ▓▓ Category chips│  │ ▓▓ Multi-select  │
│ ▓▓ MediaStore    │  │ ▓▓ Gallery Page   │  │ ▓▓ Similar row   │  │ ▓▓ Metrics board │
│ ▓▓ Base MVI      │  │ ▓▓ Detail Page    │  │ ▓▓ Landscape     │  │ ▓▓ GPU accel     │
│ ▓▓ Config        │  │ ▓▓ Settings Page  │  │                  │  │                  │
│                  │  │ ▓▓ Permissions    │  │                  │  │                  │
├──────────────────┤  ├──────────────────┤  ├──────────────────┤  ├──────────────────┤
│ MUST-shared/ent  │  │ MUST-feat/pages  │  │ SHOULD-polish    │  │ SHOULD-advanced  │
│ 🏗️ Foundation    │  │ 🎯 Core MVP       │  │ ✨ UX Polish      │  │ 🔬 Power Features │
└──────────────────┘  └──────────────────┘  └──────────────────┘  └──────────────────┘
         ▲                     ▲                     ▲                     ▲
    Alpha v0.1            Beta v0.5             RC v0.9               v1.0 Release
```

### Velocity Forecast
| Sprint | Planned SP | Expected Velocity (conservative) |
|:-------|:-----------|:---------------------------------|
| Sprint 1 | 13 SP | 13 SP (first sprint — baseline) |
| Sprint 2 | 21 SP | 18 SP (avg of last 3 → use minimum) |
| Sprint 3 | 15 SP | 15 SP |
| Sprint 4 | 16 SP | 14 SP |
| **Total** | **65 SP** | **~60 SP** |
