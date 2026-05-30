# 👁️ Iris: On-Device Semantic Image Search with NDK CLIP & HNSW

[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.0-purple.svg)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack_Compose-M3-green.svg)](https://developer.android.com/jetpack/compose)
[![ObjectBox](https://img.shields.io/badge/ObjectBox-Vector_DB-orange.svg)](https://objectbox.io)

**Iris** is a premium, private-by-design Android application that enables real-time, zero-network semantic image search on your local photo gallery. By executing neural network inference entirely on-device, Iris allows users to search their physical photo library using descriptive natural language queries (e.g. *"sunset behind mountains"*, *"receipt from yesterday"*, or *"dog sitting on grass"*).

The application is architected around a professional **Feature-Sliced Design (FSD)** layout, integrating native C++ model execution with modern Android development paradigms.

---

## 🚀 Key Features

* **🧠 Native C++ CLIP Engine (NDK/JNI)**: True on-device text and image embedding extraction utilizing quantized `ViT-B/32 q4_0` GGUF models (~85MB footprint). Operates with zero network dependency.
* **⚡ High-Performance Vector Database**: Employs **ObjectBox** with native HNSW (Hierarchical Navigable Small World) `@HnswIndex` declarations for near-instant 512-dimensional vector search.
* **📸 Secure Local Image Picker & Importer**: Enables users to picker device photos via the standard Android photo picker. Images are copied permanently to the app's secure local files directory (`context.filesDir`) to prevent permission loss, and indexed asynchronously.
* **📊 Raw Cosine Similarity Score Badges**: Displays raw cosine similarity scores directly on image grid cells, color-coded by match confidence ranges:
  - 🔵 **High Match (Cyan)**: $\ge 0.28$
  - 🟡 **Medium Match (Amber)**: $0.18 \text{ to } 0.27$
  - ⚪ **Low Match (Grey)**: $< 0.18$
* **✨ Sleek Glassmorphic UX/UI**: Beautiful, responsive Jetpack Compose presentation with Outfit/Inter typography, harmonious dark-mode gradients, bouncy overshoot animations, and staggered fade-ins.

---

## 📐 Architecture & Layout (FSD segmented)

The codebase is strictly structured under **Feature-Sliced Design (FSD)** segments to enforce Clean Architecture boundaries:

```mermaid
graph TD
    App[app - Navigation + Themes + DI] --> Pages[pages - Screen Layouts & Scaffold]
    Pages --> Features[features - Business Logic ViewModels & MVI Contracts]
    Features --> Widgets[widgets - Reusable Multi-component UI Elements]
    Widgets --> Entities[entities - Databases, Repositories, JNI Scanners]
    Entities --> Shared[shared - Vector Math, JNI CLIP Bridge, MVI Bases]
```

### Monorepo Structure

* `/android_project` — Full Android Studio Gradle workspace
  - `app/src/main/java/com/example/iris/app` — Hilt modules, Navigation Graph, and Themes
  - `pages/` — Screen orchestrations (`GalleryPage.kt`, `DetailPage.kt`, `SettingsPage.kt`)
  - `features/` — Business logic (`SearchViewModel.kt`, `IndexViewModel.kt`, `DuplicateViewModel.kt`)
  - `widgets/` — Composables (`GalleryGrid.kt`, `NearestNeighborsRow.kt`, `MatchBadge.kt`)
  - `entities/` — Database bindings and system scan logic (`ImageRepository.kt`, `MediaStoreCatalogScanner.kt`)
  - `shared/` — Core foundations (`ClipJniBridge.kt`, `VectorMath.kt`, `BaseViewModel.kt`)
* `/docs` — Detailed developer and engineering specifications

---

## 🛠️ On-Device ML Pipeline

The image semantic search pipeline executes the following stages:

```
[ Natural Language Query ]
            │
            ▼
┌───────────────────────┐
│  ClipJniBridge (JNI)  │ ──► Encodes search string to 512D CLIP unit vector
└───────────────────────┘
            │
            ▼
┌───────────────────────┐
│   ObjectBox Database  │ ──► Runs HNSW Nearest Neighbor query against photo vectors
└───────────────────────┘
            │
            ▼
┌───────────────────────┐
│ VectorMath Calculator │ ──► Computes exact cosine similarity scores
└───────────────────────┘
            │
            ▼
┌───────────────────────┐
│    MatchBadge Widget  │ ──► Renders raw score (e.g. "0.34") with colored confidence
└───────────────────────┘
```

---

## 📦 NDK Setup & GGUF Model Deployment

To compile and run Iris with true native inference:

1. **Quantized Model Download**: Download the official quantized LAION `CLIP-ViT-B-32_ggml-model-q4_0.gguf` model (~85MB).
2. **Device Deployment**: Push the GGUF model directly to your USB-connected physical test device's temporary folder:
   ```bash
   adb push CLIP-ViT-B-32_ggml-model-q4_0.gguf /data/local/tmp/clip_model_q4_0.gguf
   ```
3. **NDK JNI Linkage**: The shared C++ library `libclip-android.so` is packaged inside `app/libs/clip.aar`. The app automatically loads the JNI library on startup.

---

## 🏗️ Build & Run

Ensure you have Android SDK 36 (API 36), Build Tools 37.0.0, and OpenJDK 25 (or 17+) installed.

### 1. Compile & Build
To build the unsigned debug APK:
```bash
cd android_project
./gradlew assembleDebug
```

### 2. Run Local Unit Tests
To execute all JVM and Viewmodel unit tests (which gracefully run without crashing from dynamic linker environments):
```bash
./gradlew testDebugUnitTest
```

### 3. Deploy to Connected Device
Install the compiled debug APK directly to your USB-connected phone (e.g., Pixel 10):
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 4. Start the Application
Start the launcher activity via ADB:
```bash
adb shell am start -n com.example.iris/com.example.iris.app.MainActivity
```

---

## 📄 License

Licensed under the **Apache License, Version 2.0** (the "License"). You may not use this file except in compliance with the License. You may obtain a copy of the License at:

```
http://www.apache.org/licenses/LICENSE-2.0
```

Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the `LICENSE` file for the specific language governing permissions and limitations under the License.
