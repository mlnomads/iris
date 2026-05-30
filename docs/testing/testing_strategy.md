# Testing Strategy: Iris

This document defines the comprehensive testing strategy for the Iris application, covering unit tests, integration tests, and UI tests across all FSD layers.

---

## 1. Testing Philosophy

| Principle | Description |
|:----------|:------------|
| **Layer Isolation** | Each FSD layer is tested independently with mocked dependencies |
| **State Verification** | MVI ViewModels are tested by verifying state transitions, not internal implementation |
| **Contract Testing** | Interface contracts are tested at boundaries (JNI, DB, MediaStore) |
| **Fast Feedback** | Unit tests run in < 5 seconds; integration tests in < 30 seconds |

---

## 2. Test Pyramid

```
         ╱╲
        ╱  ╲         UI / E2E Tests
       ╱    ╲        (Compose Test Rules, Espresso)
      ╱──────╲       ~10% of tests
     ╱        ╲
    ╱   Integ  ╲     Integration Tests
   ╱   Tests    ╲    (Real ObjectBox, Mock JNI)
  ╱──────────────╲   ~20% of tests
 ╱                ╲
╱   Unit Tests     ╲  Unit Tests
╱   (JUnit 5 +     ╲  (Pure Kotlin, mocked deps)
╱    MockK + Turbine)╲ ~70% of tests
╱════════════════════╲
```

---

## 3. Layer-by-Layer Test Specifications

### 3.1 shared/ml — CLIP JNI Bridge Tests

```kotlin
@Test
fun `encodeText returns 512-dimensional vector`() = runTest {
    val vector = clipBridge.encodeText("sunset at the beach")
    assertThat(vector).hasLength(512)
}

@Test
fun `encodeText returns unit-normalized vector`() = runTest {
    val vector = clipBridge.encodeText("hello world")
    val norm = sqrt(vector.fold(0f) { acc, v -> acc + v * v })
    assertThat(norm).isWithin(0.001f).of(1.0f)
}

@Test
fun `encodeImage returns 512-dimensional vector`() = runTest {
    val bitmap = createTestBitmap(224, 224)
    val vector = clipBridge.encodeImage(bitmap)
    assertThat(vector).hasLength(512)
}

@Test
fun `similar images have high cosine similarity`() = runTest {
    val vec1 = clipBridge.encodeImage(loadBitmap("sunset1.jpg"))
    val vec2 = clipBridge.encodeImage(loadBitmap("sunset2.jpg"))
    val similarity = vec1 cosineSim vec2
    assertThat(similarity).isGreaterThan(0.8f)
}

@Test
fun `dissimilar images have low cosine similarity`() = runTest {
    val vec1 = clipBridge.encodeImage(loadBitmap("sunset.jpg"))
    val vec2 = clipBridge.encodeImage(loadBitmap("document.jpg"))
    val similarity = vec1 cosineSim vec2
    assertThat(similarity).isLessThan(0.3f)
}

@Test(expected = ClipError.ModelNotInitialized::class)
fun `encodeText throws when model not initialized`() = runTest {
    ClipJniBridge.release()
    clipBridge.encodeText("test")
}
```

### 3.2 entities/image — ObjectBox HNSW Tests

```kotlin
@Test
fun `HNSW nearest neighbor returns correct results`() = runTest {
    // Insert 100 test images with known embeddings
    val testImages = (1..100).map { createTestImageEntity(it) }
    repository.upsertBatch(testImages)

    // Query with a vector close to image #42
    val queryVector = testImages[41].embedding.copyOf().also { it[0] += 0.01f }
    val results = repository.searchSimilar(queryVector, limit = 5)

    assertThat(results.first().first.id).isEqualTo(testImages[41].id)
}

@Test
fun `upsert correctly updates existing entity`() = runTest {
    val image = createTestImageEntity(1)
    val id = repository.upsert(image)

    val updated = image.copy(semanticTag = "Nature")
    repository.upsert(updated)

    val retrieved = repository.getById(id)
    assertThat(retrieved?.semanticTag).isEqualTo("Nature")
}

@Test
fun `isIndexed returns true for existing file path`() = runTest {
    val image = createTestImageEntity(1, filePath = "/storage/test.jpg")
    repository.upsert(image)

    assertThat(repository.isIndexed("/storage/test.jpg")).isTrue()
    assertThat(repository.isIndexed("/storage/other.jpg")).isFalse()
}
```

### 3.3 features/search_images — SearchViewModel Tests

```kotlin
@Test
fun `TriggerSearch updates state with results`() = runTest {
    // Mock CLIP encoding
    coEvery { clipBridge.encodeText("sunset") } returns mockEmbedding
    coEvery { imageRepo.searchSimilar(any(), any()) } returns mockResults

    viewModel.onEvent(SearchEvent.UpdateQuery("sunset"))
    viewModel.onEvent(SearchEvent.TriggerSearch)

    viewModel.state.test {
        val state = awaitItem()
        assertThat(state.isSearching).isFalse()
        assertThat(state.results).hasSize(5)
        assertThat(state.results.first().matchPercent).isEqualTo(92)
    }
}

@Test
fun `ClearSearch resets state to initial`() = runTest {
    viewModel.onEvent(SearchEvent.UpdateQuery("sunset"))
    viewModel.onEvent(SearchEvent.TriggerSearch)
    viewModel.onEvent(SearchEvent.ClearSearch)

    viewModel.state.test {
        val state = awaitItem()
        assertThat(state.query).isEmpty()
        assertThat(state.results).isEmpty()
    }
}

@Test
fun `search debounces rapid queries`() = runTest {
    viewModel.onEvent(SearchEvent.UpdateQuery("s"))
    advanceTimeBy(100)
    viewModel.onEvent(SearchEvent.UpdateQuery("su"))
    advanceTimeBy(100)
    viewModel.onEvent(SearchEvent.UpdateQuery("sun"))
    advanceTimeBy(400)  // Past debounce threshold

    coVerify(exactly = 1) { clipBridge.encodeText("sun") }
}

@Test
fun `error during encoding emits ShowError effect`() = runTest {
    coEvery { clipBridge.encodeText(any()) } throws ClipError.EncodingFailed("test")

    viewModel.onEvent(SearchEvent.UpdateQuery("test"))
    viewModel.onEvent(SearchEvent.TriggerSearch)

    viewModel.effects.test {
        val effect = awaitItem()
        assertThat(effect).isInstanceOf(SearchEffect.ShowError::class.java)
    }
}
```

### 3.4 features/resolve_duplicates — DuplicateViewModel Tests

```kotlin
@Test
fun `scan correctly identifies duplicate pairs`() = runTest {
    val images = listOf(
        createTestImageEntity(1, embedding = vectorA),
        createTestImageEntity(2, embedding = vectorA.nudge(0.005f)),  // Near duplicate
        createTestImageEntity(3, embedding = vectorB)                  // Different
    )
    coEvery { imageRepo.getAll() } returns flowOf(images)

    viewModel.onEvent(DuplicateEvent.ScanForDuplicates)

    viewModel.state.test {
        val state = awaitItem()
        assertThat(state.groups).hasSize(1)
        assertThat(state.groups.first().images).hasSize(2)
        assertThat(state.totalDuplicates).isEqualTo(2)
    }
}
```

### 3.5 features/index_gallery — IndexViewModel Tests

```kotlin
@Test
fun `StartIndexing processes unindexed images`() = runTest {
    val unindexed = (1..5).map { createUnindexedImage(it) }
    coEvery { scanner.findUnindexed() } returns unindexed
    coEvery { clipBridge.encodeImage(any()) } returns mockEmbedding

    viewModel.onEvent(IndexEvent.StartIndexing)

    viewModel.state.test {
        val finalState = expectMostRecentItem()
        assertThat(finalState.status).isEqualTo(IndexStatus.COMPLETED)
        assertThat(finalState.processedImages).isEqualTo(5)
    }
}

@Test
fun `PauseIndexing stops processing`() = runTest {
    viewModel.onEvent(IndexEvent.StartIndexing)
    advanceTimeBy(500)
    viewModel.onEvent(IndexEvent.PauseIndexing)

    viewModel.state.test {
        val state = awaitItem()
        assertThat(state.status).isEqualTo(IndexStatus.PAUSED)
    }
}
```

---

## 4. Testing Dependencies

```toml
[versions]
junit5 = "5.10.2"
mockk = "1.13.9"
turbine = "1.1.0"
truth = "1.4.2"
coroutines-test = "1.8.0"

[dependencies]
testImplementation = [
    "org.junit.jupiter:junit-jupiter:${junit5}",
    "io.mockk:mockk:${mockk}",
    "app.cash.turbine:turbine:${turbine}",
    "com.google.truth:truth:${truth}",
    "org.jetbrains.kotlinx:kotlinx-coroutines-test:${coroutines-test}",
    "io.objectbox:objectbox-test:${objectbox}"
]
```

---

## 5. CI Test Pipeline

```yaml
# .github/workflows/test.yml
name: Test Suite
on: [push, pull_request]

jobs:
  unit-tests:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Unit Tests
        run: ./gradlew testDebugUnitTest
      - name: Upload Coverage
        uses: codecov/codecov-action@v4

  integration-tests:
    runs-on: ubuntu-latest
    steps:
      - name: Integration Tests
        run: ./gradlew connectedDebugAndroidTest
```

---

## 6. Coverage Targets

| Layer | Min Coverage | Focus Areas |
|:------|:------------|:------------|
| `shared/ml` | 80% | JNI bridge, normalization, error handling |
| `shared/db` | 75% | BoxStore lifecycle, transactions |
| `entities` | 90% | Data models, query patterns |
| `features` | 85% | ViewModel state transitions, business logic |
| `widgets` | 60% | Composable snapshot tests |
| `pages` | 50% | Navigation, lifecycle |
