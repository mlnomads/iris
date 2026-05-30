# Iris — Risk Assessment & Metrics

> Frameworks applied: **Impact×Likelihood Matrix**, **Risk-Value Matrix**, **GQM (Basili)**, **FURPS+**

---

## 1. Risk Assessment — Impact × Likelihood Matrix

### Risk Register

| ID | Risk | Impact | Likelihood | **Rank** | Indicators | Action Plan |
|:---|:-----|:------:|:----------:|:--------:|:-----------|:------------|
| R-01 | **JNI crash / segfault in clip.cpp** | 🔴 High | 🟡 Medium | **1** | SIGSEGV in logcat, native stack traces | Write exhaustive JNI boundary tests. Catch native exceptions in C++ layer before they propagate. Add `nativeIsReady()` guard before all encode calls. |
| R-02 | **GGUF model too large for low-RAM devices** | 🔴 High | 🟡 Medium | **1** | OOM crash on devices with < 3GB RAM | Test on 2GB RAM emulator. Implement graceful fallback: show "Model too large" error. Consider Q2_K quantization (~40MB) as alternative. |
| R-03 | **HNSW recall degrades at scale (>50k images)** | 🟡 Medium | 🟡 Medium | **2** | Search results miss obvious matches. Recall@10 drops below 80%. | Benchmark with synthetic 100k-vector dataset. Tune `efSearch` (100→200) and `M` (16→32). Document performance ceiling. |
| R-04 | **MediaStore permission denied (Android 14+ restrictions)** | 🔴 High | 🟢 Low | **2** | App shows empty gallery on Pixel 8+ | Test on API 34+ emulator. Implement `READ_MEDIA_VISUAL_USER_SELECTED` for partial access. Show clear rationale dialog. |
| R-05 | **Indexing drains battery excessively** | 🟡 Medium | 🟡 Medium | **2** | User complaints, battery stats showing >10% drain | Cap batch processing to 4 threads. Use `JobScheduler` constraints (charging + idle). Add "Index only while charging" setting. |
| R-06 | **Search latency > 100ms at scale** | 🟡 Medium | 🟢 Low | **3** | User-perceived lag in search results | Profile with Systrace. HNSW query itself is <1ms for 10k vectors. Bottleneck likely in UI rendering — optimize Compose recompositions. |
| R-07 | **clip.cpp library build fails on different NDK versions** | 🟡 Medium | 🟡 Medium | **2** | CMake errors during CI/CD build | Pin NDK version (r26d). Add CI matrix testing NDK r25c, r26d, r27. Document exact CMake config. |
| R-08 | **ObjectBox HNSW API breaking changes** | 🟡 Medium | 🟢 Low | **3** | Compile errors after dependency upgrade | Pin ObjectBox version. Monitor release notes. Test upgrades in a branch before merging. |

### Risk Matrix Visualization

```
                     L I K E L I H O O D
                   Low        Medium       High
              ┌──────────┬──────────┬──────────┐
   High       │  R-04    │  R-01    │          │   ← Rank 1-2
   I          │          │  R-02    │          │
   M          ├──────────┼──────────┼──────────┤
   P  Medium  │  R-06    │  R-03    │          │   ← Rank 2-3
   A          │  R-08    │  R-05    │          │
   C          │          │  R-07    │          │
   T          ├──────────┼──────────┼──────────┤
      Low     │          │          │          │   ← Rank 3 (Monitor)
              └──────────┴──────────┴──────────┘
```

### Risk-Value Matrix (Feature Prioritization)

> **Rule:** Always prioritize high-risk/high-value features first to surface problems early.

```
              H I G H   V A L U E                L O W   V A L U E
         ┌─────────────────────────┬─────────────────────────┐
  HIGH   │  🔴 BUILD FIRST         │  ⚠️ INVESTIGATE          │
  RISK   │  • CLIP JNI Bridge     │  • GPU Acceleration     │
         │  • HNSW Vector Search  │  • 3D Cluster Viz       │
         │  • Indexing Pipeline   │                         │
         ├─────────────────────────┼─────────────────────────┤
  LOW    │  ✅ BUILD NEXT           │  ⏸ DEFER                │
  RISK   │  • Gallery UI          │  • Voice Search         │
         │  • Search UI           │  • Cloud Sync           │
         │  • Detail Page         │  • Video Search         │
         └─────────────────────────┴─────────────────────────┘
```

This confirms our Sprint 1 plan — the JNI bridge, ObjectBox HNSW, and indexing pipeline are correctly scheduled first (high-risk/high-value).

---

## 2. GQM Metric Trees — Goal, Question, Metric

### Goal 1: Search Quality

> **Object:** Search feature. **Purpose:** Improve. **Quality Focus:** Effectiveness. **Viewpoint:** End user.

| Question | Metric | Target | Source |
|:---------|:-------|:-------|:-------|
| Are relevant images returned? | **Recall@10** — fraction of true matches in top 10 | ≥ 85% | Synthetic benchmark (100 labeled queries) |
| Are results ranked correctly? | **NDCG@20** — normalized discounted cumulative gain | ≥ 0.80 | Manual relevance judgments |
| Is the top result usually correct? | **Hit Rate@1** — fraction of queries where #1 result is relevant | ≥ 70% | Synthetic benchmark |
| How fast does search feel? | **End-to-end latency** (encode + HNSW + render) | ≤ 50ms | `System.nanoTime()` measurement |

### Goal 2: Indexing Performance

> **Object:** Indexing pipeline. **Purpose:** Optimize. **Quality Focus:** Performance. **Viewpoint:** Developer.

| Question | Metric | Target | Source |
|:---------|:-------|:-------|:-------|
| How fast can we index? | **Images/second** throughput | ≥ 10 img/s on mid-range | Benchmark timer |
| Does indexing drain battery? | **mAh consumed per 100 images** | ≤ 50 mAh | Android Battery Stats |
| Does indexing cause ANR? | **ANR rate** during indexing | 0% | Play Console / Logcat |
| How much storage does the DB use? | **MB per 1,000 images** | ≤ 5 MB/1k images | `BoxStore.sizeOnDisk()` |

### Goal 3: App Reliability

> **Object:** Application. **Purpose:** Ensure. **Quality Focus:** Reliability. **Viewpoint:** End user.

| Question | Metric | Target | Source |
|:---------|:-------|:-------|:-------|
| Does the app crash? | **Crash-free sessions** | ≥ 99.5% | Firebase Crashlytics |
| Do JNI calls fail? | **JNI error rate** (encode failures / total calls) | ≤ 0.1% | Error logging |
| Does the model load reliably? | **Model init success rate** | 100% | Startup logging |
| Can users complete core tasks? | **Task success rate** (search, browse, delete) | ≥ 95% | Cognitive walkthrough |

### Goal 4: User Satisfaction

> **Object:** Product. **Purpose:** Maximize. **Quality Focus:** Usability. **Viewpoint:** End user.

| Question | Metric | Target | Source |
|:---------|:-------|:-------|:-------|
| Do users find what they're looking for? | **Search success rate** (user found target image) | ≥ 80% | User study |
| Is the UI responsive? | **Frame drop rate** (janky frames / total) | ≤ 2% | Compose metrics |
| Do users enjoy the experience? | **SUS score** (System Usability Scale) | ≥ 75 | Post-study survey |
| Do users return? | **Day-7 retention** | ≥ 40% | Analytics |

---

## 3. FURPS+ Quality Assessment

Applying the **FURPS+ model** (Grady) to generate quality questions for Iris:

| Category | Key Questions for Iris |
|:---------|:----------------------|
| **F**unctionality | Does text→image search return semantically correct results? Does the CLIP bridge produce valid 512D vectors? Does duplicate detection correctly group near-identical images? |
| **U**sability | Can a user complete a search in < 3 taps? Is the glassmorphism aesthetic consistent? Do animations feel natural (spring curves, not linear)? Does the UI support TalkBack? |
| **R**eliability | Does the app recover gracefully from JNI errors? Does indexing resume after app kill? Does ObjectBox survive process death? |
| **P**erformance | Search < 50ms? Indexing ≥ 10 img/s? Cold start < 2s? Smooth 60fps scrolling? DB < 5MB/1k images? |
| **S**upportability | Can the GGUF model be swapped without code changes? Are FSD layers independently testable? Is the codebase lint-clean? |
| **+** Design | FSD import constraints enforced? Hilt DI configured correctly? Material 3 theme applied? |
| **+** Implementation | Kotlin 2.0 with coroutines? No blocking main thread? Compose best practices? |
| **+** Interface | JNI bridge API stable? ObjectBox schema versioned? MediaStore queries handle API 33+ and legacy? |

---

## 4. Anti-Pattern Watchlist

| Anti-Pattern | Risk Level for Iris | Mitigation |
|:-------------|:-------------------|:-----------|
| **Gold Plating** 🟡 | Medium — temptation to over-polish animations before core works | Sprint 1-2: zero UI polish. Sprint 3+: design system application. |
| **Analysis Paralysis** 🟢 | Low — specs are comprehensive; risk is past | Ship Sprint 1 within 2 weeks. Don't revisit architecture. |
| **Over-Engineering** 🟡 | Medium — FSD 6-layer structure for a small app | Start single-module. Graduate to multi-module only if needed. |
| **Cart Before the Horse** 🟢 | Low — risk-value matrix correctly orders JNI before UI | Follow WBS dependency chain. |
| **Vendor Lock-in** 🟡 | Medium — tight coupling to ObjectBox HNSW | Abstract behind `ImageRepository` interface. Could swap to a different vector DB. |

---

## 5. Definition of "Done"

Every user story must satisfy **all** of these before being marked complete:

- [ ] Code compiles with zero warnings
- [ ] All acceptance criteria pass (manual or automated)
- [ ] Unit tests written and passing (≥ 80% coverage for features layer)
- [ ] No Detekt lint violations
- [ ] FSD import rules respected (no upward or cross-slice imports)
- [ ] UI matches design system tokens (colors, typography, spacing)
- [ ] Code reviewed (self-review checklist for solo dev)
- [ ] Accessible: min 48dp touch targets, content descriptions present
