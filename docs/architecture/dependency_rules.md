# FSD Dependency Rules & Enforcement

This document details the strict dependency management rules for the Iris project and strategies for enforcing them at build time.

---

## 1. The Golden Rule

> **Imports flow downward only. No exceptions.**

A module in layer N may only import from layers N+1, N+2, ..., 6 (shared). It may **never** import from layers 0 through N-1.

```
app (0)  →  pages (1)  →  widgets (2)  →  features (3)  →  entities (4)  →  shared (5)
```

---

## 2. Forbidden Patterns (Anti-Patterns)

### ❌ Upward Import
```kotlin
// In entities/image/api/ImageEntity.kt
import com.example.iris.features.search_images.model.SearchViewModel  // FORBIDDEN
```

### ❌ Cross-Slice Import (Same Layer)
```kotlin
// In features/search_images/model/SearchViewModel.kt
import com.example.iris.features.resolve_duplicates.model.DuplicateResolver  // FORBIDDEN
```

### ❌ Transitive Leakage
```kotlin
// In widgets/gallery_grid/ui/GalleryGrid.kt
// Accessing a feature's internal implementation detail through its public API
val internalState = searchViewModel._mutableState  // FORBIDDEN — use public StateFlow only
```

---

## 3. Allowed Patterns

### ✅ Downward Import
```kotlin
// In features/search_images/model/SearchViewModel.kt
import com.example.iris.entities.image.api.ImageEntity       // OK — layer below
import com.example.iris.shared.ml.ClipJniBridge               // OK — shared layer
```

### ✅ Same-Slice Import
```kotlin
// In features/search_images/model/SearchViewModel.kt
import com.example.iris.features.search_images.model.SearchState  // OK — same slice
```

### ✅ Cross-Slice via Shared Abstraction
```kotlin
// In shared/contracts/EmbeddingProvider.kt
interface EmbeddingProvider {
    suspend fun encode(input: Any): FloatArray
}

// In features/search_images/model/SearchViewModel.kt
class SearchViewModel @Inject constructor(
    private val embedder: EmbeddingProvider  // Injected — no direct cross-slice import
) : BaseViewModel<SearchState, SearchEffect>()
```

---

## 4. Gradle Module Strategy

For strict compile-time enforcement, each FSD layer can be extracted into a separate Gradle module:

```groovy
// settings.gradle.kts
include(":shared")
include(":entities")
include(":features")
include(":widgets")
include(":pages")
include(":app")
```

Module dependency declarations:
```groovy
// features/build.gradle.kts
dependencies {
    implementation(project(":entities"))
    implementation(project(":shared"))
    // Cannot add: implementation(project(":widgets"))  → compile error
}
```

> **Note:** Multi-module builds add complexity. For the initial version, a single-module approach with lint-based enforcement is recommended. Graduate to multi-module as the codebase grows.

---

## 5. Custom Lint Rule (Single-Module Enforcement)

When using a single Gradle module, create a custom Detekt rule to scan import statements:

```kotlin
class FsdLayerImportRule : Rule() {
    private val layerOrder = listOf("app", "pages", "widgets", "features", "entities", "shared")

    override fun visitImportDirective(directive: KtImportDirective) {
        val importPath = directive.importPath?.pathStr ?: return
        val currentLayer = detectLayer(directive.containingFile)
        val targetLayer = detectLayerFromImport(importPath)

        if (layerOrder.indexOf(targetLayer) < layerOrder.indexOf(currentLayer)) {
            report(CodeSmell(/* ... "Upward import detected" ... */))
        }
    }
}
```

---

## 6. CI Pipeline Validation

Add a CI step to run the FSD lint rule on every pull request:

```yaml
# .github/workflows/fsd-lint.yml
- name: FSD Layer Validation
  run: ./gradlew detekt --build-upon-default-config
  continue-on-error: false
```
