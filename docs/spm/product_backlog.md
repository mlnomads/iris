# Iris — Product Backlog & User Stories

> Prioritized using **MoSCoW** (Dai Clegg). Each story validated against **INVEST** criteria.
> Primary User: Android phone owner who wants to find photos fast without cloud.

---

## Story Map

```
                            Iris — User Story Map
┌─────────────────────────────────────────────────────────────────────────────────┐
│  ACTIVITY    │  Gallery Browsing  │  Semantic Search  │  Management  │ Settings │
├──────────────┼───────────────────┼──────────────────┼─────────────┼──────────┤
│  MUST HAVE   │  US-001 View      │  US-004 Text     │  US-007     │ US-010   │
│  (Sprint 1-2)│  US-002 Index     │  Search          │  Delete     │ Threads  │
│              │  US-003 Progress  │  US-005 Results  │             │          │
│              │                   │  US-006 Detail   │             │          │
├──────────────┼───────────────────┼──────────────────┼─────────────┼──────────┤
│  SHOULD HAVE │  US-011 Pull to   │  US-013 Category │  US-015     │ US-017   │
│  (Sprint 3-4)│  Refresh          │  Chips           │  Duplicates │ GPU Accel│
│              │  US-012 Landscape │  US-014 Similar  │  US-016     │ US-018   │
│              │                   │  Images          │  Multi-sel  │ Metrics  │
├──────────────┼───────────────────┼──────────────────┼─────────────┼──────────┤
│  COULD HAVE  │  US-019 Auto-tag  │  US-021 Image-   │  US-023     │ US-025   │
│  (Sprint 5+) │  US-020 Skeleton  │  to-image search │  Batch tag  │ Model    │
│              │  shimmer          │  US-022 Voice     │  US-024     │ selection│
│              │                   │  search          │  Share      │          │
├──────────────┼───────────────────┼──────────────────┼─────────────┼──────────┤
│  WON'T GET   │  US-W1 Cloud sync │  US-W2 Video     │  US-W3      │          │
│  (v1)        │                   │  search          │  3D Clusters│          │
└──────────────┴───────────────────┴──────────────────┴─────────────┴──────────┘
```

---

## MUST HAVE — Core MVP (Sprint 1–2)

### US-001 — View Gallery
| Field | Value |
|:------|:------|
| **ID** | US-001 |
| **Story** | As a **phone owner**, I want to **see all my photos in a scrollable grid**, so that **I can browse my gallery within Iris**. |
| **Priority** | 🔴 Must Have |
| **Story Points** | 5 |
| **INVEST** | ✅ I: standalone · ✅ N: grid layout negotiable · ✅ V: core browsing · ✅ E: clear scope · ✅ S: ~2 days · ✅ T: see AC |

**Acceptance Criteria:**
- [ ] AC-001.1: App displays all JPEG/PNG/WebP images from device storage in a 2-column grid (portrait).
- [ ] AC-001.2: Images load asynchronously with Coil; no blank frames visible for more than 200ms.
- [ ] AC-001.3: Grid scrolls smoothly at 60fps on a Pixel 6-class device (no janky frames).
- [ ] AC-001.4: Runtime permission `READ_MEDIA_IMAGES` (API 33+) or `READ_EXTERNAL_STORAGE` (< 33) is requested before scanning.

---

### US-002 — Index Gallery Images
| Field | Value |
|:------|:------|
| **ID** | US-002 |
| **Story** | As a **phone owner**, I want **Iris to automatically scan and embed my photos using CLIP**, so that **I can search them semantically later**. |
| **Priority** | 🔴 Must Have |
| **Story Points** | 13 |
| **INVEST** | ✅ I · ✅ N: batch size negotiable · ✅ V: enables search · ✅ E · ✅ S: ~4–5 days · ✅ T |

**Acceptance Criteria:**
- [ ] AC-002.1: On first launch (after permission grant), Iris scans MediaStore and identifies all unindexed images.
- [ ] AC-002.2: Each image is resized to 224×224 and encoded via `ClipJniBridge.nativeEncodeImage()` → 512D vector.
- [ ] AC-002.3: Embeddings are persisted in ObjectBox with `@HnswIndex(dimensions=512, distanceType=COSINE)`.
- [ ] AC-002.4: Indexing runs on a Foreground Service with a persistent notification showing progress.
- [ ] AC-002.5: Indexing processes images in configurable batches (default: 8). Average latency per image ≤ 100ms on mid-range device.
- [ ] AC-002.6: Indexing can be paused and resumed without data loss.

---

### US-003 — Indexing Progress
| Field | Value |
|:------|:------|
| **ID** | US-003 |
| **Story** | As a **phone owner**, I want to **see a progress bar while my photos are being indexed**, so that **I know how long it will take**. |
| **Priority** | 🔴 Must Have |
| **Story Points** | 3 |
| **INVEST** | ✅ All criteria met |

**Acceptance Criteria:**
- [ ] AC-003.1: A horizontal progress bar appears on GalleryPage during active indexing.
- [ ] AC-003.2: Progress bar shows: percentage complete, current image filename, and estimated time remaining.
- [ ] AC-003.3: User can pause/cancel indexing from the progress bar UI.

---

### US-004 — Text-to-Image Search
| Field | Value |
|:------|:------|
| **ID** | US-004 |
| **Story** | As a **phone owner**, I want to **type a text query and find matching photos**, so that **I can locate specific images without scrolling through thousands**. |
| **Priority** | 🔴 Must Have |
| **Story Points** | 8 |
| **INVEST** | ✅ All criteria met |

**Acceptance Criteria:**
- [ ] AC-004.1: A search bar is visible at the top of GalleryPage.
- [ ] AC-004.2: Text input is debounced by 350ms; queries shorter than 2 characters are ignored.
- [ ] AC-004.3: Query text is encoded via `ClipJniBridge.nativeEncodeText()` → 512D vector.
- [ ] AC-004.4: HNSW nearest-neighbor query returns top-N results (default N=20) ranked by cosine similarity.
- [ ] AC-004.5: End-to-end search latency (text encode + HNSW query + UI render) ≤ 50ms for a 1,000-image database.
- [ ] AC-004.6: Clearing the search bar restores the full unfiltered gallery.

---

### US-005 — Search Results Display
| Field | Value |
|:------|:------|
| **ID** | US-005 |
| **Story** | As a **phone owner**, I want **search results to show a match percentage badge on each photo**, so that **I can quickly judge relevance**. |
| **Priority** | 🔴 Must Have |
| **Story Points** | 3 |
| **INVEST** | ✅ All criteria met |

**Acceptance Criteria:**
- [ ] AC-005.1: Each result thumbnail displays a percentage badge: `Score = (cos θ + 1) / 2 × 100%`.
- [ ] AC-005.2: Badge color is coded: ≥85% = Cyan, 60–84% = Amber, <60% = Grey.
- [ ] AC-005.3: Results appear with a staggered fade-in animation (15ms delay per item).
- [ ] AC-005.4: Total result count and search latency are displayed below the search bar.

---

### US-006 — Image Detail View
| Field | Value |
|:------|:------|
| **ID** | US-006 |
| **Story** | As a **phone owner**, I want to **tap a photo to see it full-screen with metadata**, so that **I can inspect individual images closely**. |
| **Priority** | 🔴 Must Have |
| **Story Points** | 5 |
| **INVEST** | ✅ All criteria met |

**Acceptance Criteria:**
- [ ] AC-006.1: Tapping a thumbnail navigates to DetailPage with a shared element transition.
- [ ] AC-006.2: Full-screen image supports pinch-to-zoom (1x–5x) with spring animation.
- [ ] AC-006.3: Metadata bar displays: semantic tag, match score, resolution, file size.
- [ ] AC-006.4: Back navigation returns to the gallery at the same scroll position.

---

### US-007 — Delete Image
| Field | Value |
|:------|:------|
| **ID** | US-007 |
| **Story** | As a **phone owner**, I want to **delete a photo from the detail view**, so that **I can remove unwanted images**. |
| **Priority** | 🔴 Must Have |
| **Story Points** | 2 |
| **INVEST** | ✅ All criteria met |

**Acceptance Criteria:**
- [ ] AC-007.1: Delete button is visible on DetailPage.
- [ ] AC-007.2: Confirmation dialog appears before deletion.
- [ ] AC-007.3: Deletion removes the image from ObjectBox AND moves the file to device trash.
- [ ] AC-007.4: Gallery grid refreshes reactively after deletion.

---

### US-010 — Configure Inference Threads
| Field | Value |
|:------|:------|
| **ID** | US-010 |
| **Story** | As a **power user**, I want to **adjust the number of CPU threads for CLIP inference**, so that **I can balance speed vs. battery usage**. |
| **Priority** | 🔴 Must Have |
| **Story Points** | 2 |
| **INVEST** | ✅ All criteria met |

**Acceptance Criteria:**
- [ ] AC-010.1: SettingsPage shows a slider for inference threads (range: 1–8).
- [ ] AC-010.2: Changes are persisted in ConfigEntity and applied on next inference call.
- [ ] AC-010.3: Default value is 4.

---

## SHOULD HAVE — Polish & Features (Sprint 3–4)

### US-011 — Pull-to-Refresh Gallery
| Field | Value |
|:------|:------|
| **ID** | US-011 |
| **Story** | As a **phone owner**, I want to **pull down to refresh the gallery**, so that **newly taken photos appear without restarting the app**. |
| **Priority** | 🟡 Should Have |
| **Story Points** | 2 |

**Acceptance Criteria:**
- [ ] AC-011.1: Swipe-down on the gallery triggers a MediaStore rescan.
- [ ] AC-011.2: New unindexed images begin CLIP encoding automatically.

---

### US-013 — Category Filter Chips
| Field | Value |
|:------|:------|
| **ID** | US-013 |
| **Story** | As a **phone owner**, I want to **filter photos by semantic category chips** (Nature, Food, Documents, etc.), so that **I can browse specific types of images**. |
| **Priority** | 🟡 Should Have |
| **Story Points** | 5 |

**Acceptance Criteria:**
- [ ] AC-013.1: A horizontal chip row appears below the search bar with categories: All, Nature, Food, Documents, People, Architecture.
- [ ] AC-013.2: Tapping a chip filters the gallery to images tagged with that semantic category.
- [ ] AC-013.3: "All" chip shows the full unfiltered gallery.

---

### US-014 — Similar Images Row
| Field | Value |
|:------|:------|
| **ID** | US-014 |
| **Story** | As a **phone owner**, I want to **see visually similar photos when viewing an image**, so that **I can find related content easily**. |
| **Priority** | 🟡 Should Have |
| **Story Points** | 5 |

**Acceptance Criteria:**
- [ ] AC-014.1: DetailPage shows a "Similar Images" horizontal row below the main image.
- [ ] AC-014.2: Row displays top 10 nearest neighbors by cosine similarity.
- [ ] AC-014.3: Each thumbnail shows a percentage score.
- [ ] AC-014.4: Items stagger in with `fadeIn + slideInHorizontally` at 30ms intervals.

---

### US-015 — Duplicate Detection
| Field | Value |
|:------|:------|
| **ID** | US-015 |
| **Story** | As a **phone owner**, I want **Iris to detect near-duplicate photos**, so that **I can free up storage by removing copies**. |
| **Priority** | 🟡 Should Have |
| **Story Points** | 8 |

**Acceptance Criteria:**
- [ ] AC-015.1: "Find Duplicates" button is accessible from SettingsPage.
- [ ] AC-015.2: Scan groups images with cosine similarity ≥ 0.985 into duplicate clusters.
- [ ] AC-015.3: UI displays duplicate groups with thumbnails side-by-side.
- [ ] AC-015.4: User can select which images to keep and which to delete within each group.
- [ ] AC-015.5: Total potential space saved is displayed.

---

### US-018 — Database Metrics Dashboard
| Field | Value |
|:------|:------|
| **ID** | US-018 |
| **Story** | As a **power user**, I want to **see database statistics** (indexed count, DB size, avg latency), so that **I can monitor Iris's performance**. |
| **Priority** | 🟡 Should Have |
| **Story Points** | 3 |

**Acceptance Criteria:**
- [ ] AC-018.1: SettingsPage displays MetricsBoard widget with 6 metric cards.
- [ ] AC-018.2: Metrics include: Indexed count, Unindexed count, DB size, Model size, Total media, Avg latency.
- [ ] AC-018.3: Metric values update reactively.

---

## COULD HAVE — Enhancements (Sprint 5+)

| ID | Story (abridged) | Points |
|:---|:-----------------|:-------|
| US-019 | Auto-tag images with semantic categories after indexing | 5 |
| US-020 | Show shimmer skeleton loading while images decode | 3 |
| US-021 | Image-to-image search (tap "find similar" from any image) | 5 |
| US-022 | Voice search via Android speech recognizer | 3 |
| US-023 | Batch-tag selected images with a custom label | 3 |
| US-024 | Share images from detail view via Android Share Sheet | 2 |
| US-025 | Let user choose between different GGUF model files | 5 |

---

## WON'T GET (v1 — Future Versions)

| ID | Story (abridged) | Reason |
|:---|:-----------------|:-------|
| US-W1 | Cloud sync of embeddings | Violates privacy-first principle for v1 |
| US-W2 | Video frame search | Requires frame extraction pipeline; v2 scope |
| US-W3 | 3D cluster visualization on hypersphere | WebGL/Compose Canvas complexity; v2 scope |
