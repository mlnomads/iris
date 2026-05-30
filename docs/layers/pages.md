# Layer Specification: pages (Compose Screens & Layouts)

> **Layer Position:** 1 — May import from `widgets`, `features`, `entities`, and `shared`.

The `pages` layer assembles widgets, features, and entities into **full-screen Compose layouts**. Each page represents a distinct screen in the application, managing its own MVI state orchestration, ViewModel scoping, and lifecycle.

---

## 1. Screen: GalleryPage (`pages/gallery/ui`)

### 1.1 Purpose
The **main screen** of Iris. Displays the user's photo gallery with semantic search capabilities, category filtering, and indexing progress.

### 1.2 Wireframe

```
+-------------------------------------------------------------+
|  ━━━━━━━━━━━━━━━━  Status Bar  ━━━━━━━━━━━━━━━━━━━━━━━━━━━  |
+-------------------------------------------------------------+
|  Iris                                              [⚙️]      |  ← TopAppBar
+-------------------------------------------------------------+
|  [🔍]  Search your gallery...                            (X) |  ← features/search_images
+-------------------------------------------------------------+
|  [All]    [ Nature ]*    [ Documents ]    [ Food ]    [+]    |  ← widgets/gallery_grid
+-------------------------------------------------------------+
|  Scanning local gallery... [▓▓▓▓▓▓▓░░░░░░░░░░░░] 34%        |  ← features/index_gallery
+-------------------------------------------------------------+
|                                                              |
|  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐          |
|  │ ############ │  │ ############ │  │ ############ │          |
|  │ ############ │  │ ############ │  │ ############ │          |
|  │ ############ │  │ ############ │  │ ############ │          |
|  │              │  │              │  │              │          |  ← widgets/gallery_grid
|  │ [ 92% Nature]│  │ [ 88% Nature]│  │ [ 76% Food ] │          |
|  └─────────────┘  └─────────────┘  └─────────────┘          |
|                                                              |
|  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐          |
|  │ ############ │  │ ############ │  │ ░░░░░░░░░░░░ │          |
|  │ ############ │  │ ############ │  │ ░ shimmer ░░ │          |
|  │ ############ │  │ ############ │  │ ░░░░░░░░░░░░ │          |
|  │              │  │              │  │              │          |
|  │ [ 71% Doc  ] │  │ [ 65% Arch ] │  │ [ loading  ] │          |
|  └─────────────┘  └─────────────┘  └─────────────┘          |
|                                                              |
+-------------------------------------------------------------+
|  [🏠 Home]*         [🔮 Clusters]         [⚙️ Settings]      |  ← app/navigation
+-------------------------------------------------------------+
```

### 1.3 State Composition

GalleryPage composes state from multiple ViewModels:

```kotlin
@Composable
fun GalleryPage(
    searchViewModel: SearchViewModel = hiltViewModel(),
    indexViewModel: IndexViewModel = hiltViewModel()
) {
    val searchState by searchViewModel.state.collectAsStateWithLifecycle()
    val indexState by indexViewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { IrisTopBar() },
        bottomBar = { IrisBottomNav() }
    ) { padding ->
        Column(Modifier.padding(padding)) {
            SearchBar(state = searchState, onEvent = searchViewModel::onEvent)
            if (indexState.status == IndexStatus.INDEXING) {
                IndexProgressBar(state = indexState)
            }
            GalleryGrid(
                results = searchState.results,
                onImageClick = { /* navigate to detail */ },
                onImageLongPress = { /* enter multi-select */ }
            )
        }
    }
}
```

### 1.4 Lifecycle

- **onCreate:** Start gallery scan, check for unindexed images.
- **onResume:** Refresh gallery if new images were added while app was in background.
- **onPause:** Pause any in-progress indexing.

---

## 2. Screen: DetailPage (`pages/detail/ui`)

### 2.1 Purpose
Full-screen image viewer with metadata display, similar images recommendation, and actions.

### 2.2 Wireframe

```
+-------------------------------------------------------------+
|  [←]  IMG_20240115_142301.jpg                       [⋮]     |  ← TopAppBar
+-------------------------------------------------------------+
|                                                              |
|                                                              |
|                  ┌──────────────────────┐                    |
|                  │                      │                    |
|                  │                      │                    |
|                  │    FULL-SIZE IMAGE   │                    |  ← Zoomable
|                  │                      │                    |     AsyncImage
|                  │                      │                    |
|                  │                      │                    |
|                  └──────────────────────┘                    |
|                                                              |
+-------------------------------------------------------------+
|  Match: 92%  │  Nature  │  3.2 MB  │  4032 × 3024           |  ← Metadata bar
+-------------------------------------------------------------+
|  Similar Images                                    See All > |
|  ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐      |  ← widgets/
|  │ ████ │ │ ████ │ │ ████ │ │ ████ │ │ ████ │ │ ████ │      |     nearest_neighbors
|  │ 97%  │ │ 94%  │ │ 91%  │ │ 87%  │ │ 83%  │ │ 79%  │      |
|  └──────┘ └──────┘ └──────┘ └──────┘ └──────┘ └──────┘      |
+-------------------------------------------------------------+
|  [Share]        [Delete]        [Tag]        [Info]          |  ← Action bar
+-------------------------------------------------------------+
```

### 2.3 Features

- **Pinch-to-Zoom:** Supports 1x–5x zoom with smooth spring animations.
- **Swipe Navigation:** Horizontal swipe to navigate between images in the search results.
- **Similar Images:** Loads the `NearestNeighborsRow` widget with the current image's embedding.
- **Actions:** Share, delete, manually tag, and view EXIF metadata.

---

## 3. Screen: SettingsPage (`pages/settings/ui`)

### 3.1 Purpose
Dashboard for managing hardware configurations, model selections, and viewing system metrics.

### 3.2 Wireframe

```
+-------------------------------------------------------------+
|  [←]  Settings                                               |  ← TopAppBar
+-------------------------------------------------------------+
|                                                              |
|  ┌───────────────────────────────────────────────────────┐   |
|  │  Model Configuration                                  │   |
|  │  ────────────────────────────────────────────────────  │   |
|  │  Model: ViT-B/32 Q4_0                    [Change]     │   |
|  │  Size: 80 MB                                          │   |
|  │  Threads: [━━━━━━━●━━━━━] 4/8             [Reset]     │   |
|  │  GPU Acceleration: [  OFF  ]                          │   |
|  └───────────────────────────────────────────────────────┘   |
|                                                              |
|  ┌───────────────────────────────────────────────────────┐   |
|  │  Database Statistics                                  │   |  ← widgets/
|  │  ────────────────────────────────────────────────────  │   |     metrics_board
|  │  📸 1,203 Indexed  │  💾 96.4 MB  │  ⚡ 12ms Latency │   |
|  │  🔄 847 Unindexed  │  📁 3,041    │  🧠 80 MB Model  │   |
|  └───────────────────────────────────────────────────────┘   |
|                                                              |
|  ┌───────────────────────────────────────────────────────┐   |
|  │  Indexing                                             │   |
|  │  ────────────────────────────────────────────────────  │   |
|  │  Auto-Index New Photos: [  ON   ]                     │   |
|  │  Batch Size: [━━━●━━━━━━━━] 8/32                      │   |
|  │  [  Re-index All Images  ]          [  Clear Database ]│   |
|  └───────────────────────────────────────────────────────┘   |
|                                                              |
+-------------------------------------------------------------+
```

---

## 4. Screen: ClustersPage (`pages/clusters/ui`) — Future

### 4.1 Purpose
3D visualization of image clusters on a hypersphere, showing how images group semantically.

### 4.2 Planned Features

- **3D Globe:** Interactive WebGL-style 3D sphere showing cluster centroids.
- **Slerp Navigation:** Smooth spherical interpolation between cluster views.
- **Cluster Details:** Tap a cluster to expand and see all images in that category.
- **Auto-Clustering:** K-means or spectral clustering on the 512D embedding space.

> **Status:** Planned for v2.0. Not included in initial release.

---

## 5. Navigation Graph

```kotlin
@Composable
fun IrisNavHost(navController: NavHostController) {
    NavHost(navController, startDestination = "gallery") {
        composable("gallery") { GalleryPage() }
        composable("detail/{imageId}") { backStackEntry ->
            DetailPage(imageId = backStackEntry.arguments?.getString("imageId")?.toLong() ?: 0)
        }
        composable("settings") { SettingsPage() }
        composable("clusters") { ClustersPage() }  // Future
    }
}
```
