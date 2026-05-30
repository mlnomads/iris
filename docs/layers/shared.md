# Layer Specification: shared (Infrastructure & Utilities)

> **Layer Position:** 5 (Bottom) — Zero imports from upper layers.

The `shared` layer contains reusable utilities, NDK compiled bridges, base architectures, and base UI kit tokens. It is the **foundation** upon which every other layer is built and must remain completely independent.

---

## 1. Segment: ml (NDK C++ clip.cpp Bridge)

To perform zero-cost, private mathematical vector calculations on mobile CPUs/GPUs, we link **`clip.cpp`** (C++ engine) to our Kotlin project using the **Android NDK** via the **JNI bridge**.

### 1.1 Model Quantization Specs

| Property | Value |
|:---------|:------|
| **Quantization Format** | GGUF (General GPT Unified Format) |
| **Quantization Precision** | Q4_0 (4-bit integer quantization) |
| **Model Architecture** | ViT-B/32 (Vision Transformer, patch size 32) |
| **Model Size on Disk** | ~80 MB |
| **Embedding Dimensions** | 512 |
| **Runtime Memory** | ~120 MB (with KV cache) |

### 1.2 JNI Interface Specification

Native external function signatures in Kotlin:

```kotlin
object ClipJniBridge {
    init {
        System.loadLibrary("clip_jni")
    }

    /** Initialize the CLIP model from a GGUF file path. Returns true on success. */
    private external fun nativeInit(modelPath: String): Boolean

    /** Encode a text query into a 512-dimensional unit vector. */
    private external fun nativeEncodeText(text: String): FloatArray

    /** Encode a Bitmap image into a 512-dimensional unit vector. */
    private external fun nativeEncodeImage(bitmap: Bitmap): FloatArray

    /** Release all native memory and unload the model. */
    private external fun nativeRelease()
}
```

### 1.3 L2 Vector Normalization

To enable cosine similarity via a simple dot product, the bridge normalizes all output vectors to unit length:

$$\hat{\mathbf{v}} = \frac{\mathbf{v}}{\|\mathbf{v}\|_2} = \frac{\mathbf{v}}{\sqrt{\sum_{k=1}^{512} v_k^2}}$$

This guarantees that for any two unit vectors:
$$\cos\theta(\mathbf{u}, \mathbf{v}) = \mathbf{u} \cdot \mathbf{v} = \sum_{k=1}^{512} u_k \cdot v_k$$

### 1.4 Thread Safety & Lifecycle

- The native model is loaded **once** during application startup via `ClipJniBridge.init()`.
- All JNI calls are thread-safe — the C++ layer uses a `std::mutex` for concurrent access.
- `nativeRelease()` is called in `Application.onTerminate()` or when the ViewModel is cleared.
- Image encoding runs on `Dispatchers.Default` (CPU-bound coroutine dispatcher).

---

## 2. Segment: db (ObjectBox Database Client)

### 2.1 BoxStore Initialization

```kotlin
@Singleton
class ObjectBoxProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val boxStore: BoxStore by lazy {
        MyObjectBox.builder()
            .androidContext(context.applicationContext)
            .build()
    }

    inline fun <reified T> box(): Box<T> = boxStore.boxFor(T::class.java)
}
```

### 2.2 Database Configuration

| Property | Value |
|:---------|:------|
| **DB Engine** | ObjectBox 4.x |
| **Index Type** | HNSW (Hierarchical Navigable Small World) |
| **Distance Metric** | Cosine |
| **Max Connections (M)** | 16 (default) |
| **EF Construction** | 200 |
| **EF Search** | 100 |

---

## 3. Segment: ui_kit (Base MVI ViewModel & Reusable UI)

### 3.1 Base ViewModel (MVI Architecture)

```kotlin
abstract class BaseViewModel<S : Any, E : Any>(
    initialState: S
) : ViewModel() {
    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<S> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<E>(extraBufferCapacity = 8)
    val effects: SharedFlow<E> = _effects.asSharedFlow()

    protected fun updateState(reducer: S.() -> S) {
        _state.update { it.reducer() }
    }

    protected fun sendEffect(effect: E) {
        viewModelScope.launch { _effects.emit(effect) }
    }
}
```

### 3.2 Visual Tokens

| Token | Value | Description |
|:------|:------|:------------|
| **Glassmorphism Blur** | `blur(12dp) saturate(160%)` | Backdrop filter for floating panels |
| **Card Corner Radius** | `16dp` | Standard card rounding |
| **Button Corner Radius** | `8dp` | High-affordance buttons |
| **Border Stroke** | `1px rgba(255,255,255,0.08)` | Translucent surface dividers |
| **Spacing Grid** | `8dp` base | All spacing in multiples of 8dp |

### 3.3 Shimmer Loading Composable

Skeleton loading animation for unloaded thumbnails:
- **Gradient:** `from(rgba(255,255,255,0.01)) via(rgba(255,255,255,0.05)) to(rgba(255,255,255,0.01))`
- **Cycle Time:** `1200ms` (infinite loop)
- **Direction:** Left-to-right horizontal sweep

### 3.4 Reusable Compose Modifiers

```kotlin
fun Modifier.glassmorphicSurface() = this
    .background(
        color = Color(0x730F172A),  // hsla(222, 47%, 11%, 0.45)
        shape = RoundedCornerShape(16.dp)
    )
    .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(16.dp))

fun Modifier.shimmerEffect(): Modifier = composed { /* ... shimmer animation ... */ }
```

---

## 4. Segment: util (Extension Functions)

Common Kotlin extensions shared across all layers:

```kotlin
/** Convert a FloatArray to a human-readable coordinate string for debug logging. */
fun FloatArray.toVectorString(precision: Int = 4): String =
    joinToString(prefix = "[", postfix = "]") { "%.${precision}f".format(it) }

/** Compute cosine similarity between two unit vectors (simple dot product). */
infix fun FloatArray.cosineSim(other: FloatArray): Float {
    require(size == other.size) { "Vector dimension mismatch: $size vs ${other.size}" }
    return indices.fold(0f) { acc, i -> acc + this[i] * other[i] }
}

/** Convert cosine similarity [-1, 1] to a percentage score [0%, 100%]. */
fun Float.toMatchPercent(): Int = ((this + 1f) / 2f * 100f).toInt().coerceIn(0, 100)
```
