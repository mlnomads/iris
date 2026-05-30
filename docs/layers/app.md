# Layer Specification: app (Application Shell)

> **Layer Position:** 0 (Top) — May import from all layers below.

The `app` layer is the **application entry point**. It initializes dependency injection, defines the navigation graph, applies the global theme, and orchestrates runtime permissions.

---

## 1. Dependency Injection (Hilt)

### 1.1 Application Class

```kotlin
@HiltAndroidApp
class IrisApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // ObjectBox initialization
        // CLIP model pre-loading (async)
    }
}
```

### 1.2 DI Module Structure

```kotlin
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideObjectBoxProvider(@ApplicationContext context: Context): ObjectBoxProvider {
        return ObjectBoxProvider(context)
    }

    @Provides
    @Singleton
    fun provideClipBridge(): ClipJniBridge {
        return ClipJniBridge
    }

    @Provides
    fun provideImageBox(provider: ObjectBoxProvider): Box<ImageEntity> {
        return provider.box()
    }
}
```

---

## 2. Theme System

### 2.1 Color Scheme

```kotlin
private val IrisDarkColorScheme = darkColorScheme(
    primary = Color(0xFF0EA5E9),           // Active Cyan
    secondary = Color(0xFFF43F5E),         // Excitation Pink
    tertiary = Color(0xFF10B981),          // Success Green
    background = Color(0xFF070A13),        // Primary Background
    surface = Color(0xFF111827),           // Elevated Surface
    onPrimary = Color(0xFFF8FAFC),         // Text Primary
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFF94A3B8),         // Text Secondary
    error = Color(0xFFF43F5E),
    outline = Color(0x14FFFFFF)            // Translucent border
)
```

### 2.2 Typography

```kotlin
val IrisTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = outfitFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = outfitFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = interFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelSmall = TextStyle(
        fontFamily = robotoMonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)
```

---

## 3. Permission Orchestration

### 3.1 Required Permissions

| Permission | API Level | Purpose |
|:-----------|:----------|:--------|
| `READ_MEDIA_IMAGES` | 33+ (Android 13+) | Access photo gallery |
| `READ_EXTERNAL_STORAGE` | < 33 | Legacy gallery access |
| `FOREGROUND_SERVICE` | 26+ | Background indexing service |
| `POST_NOTIFICATIONS` | 33+ | Indexing progress notifications |

### 3.2 Permission Flow

```
┌──────────────┐    ┌───────────────┐    ┌──────────────┐
│ App Launch   │───▶│ Check Perms   │───▶│ All Granted? │
└──────────────┘    └───────────────┘    └──────┬───────┘
                                                │
                                    ┌───────────┴──────────┐
                                    │ Yes                  │ No
                                    ▼                      ▼
                              ┌──────────┐         ┌──────────────┐
                              │ Load App │         │ Show Rationale│
                              └──────────┘         │ & Request    │
                                                   └──────────────┘
```

---

## 4. Navigation

### 4.1 Bottom Navigation Items

| Route | Icon | Label |
|:------|:-----|:------|
| `gallery` | 🏠 | Home |
| `clusters` | 🔮 | Clusters |
| `settings` | ⚙️ | Settings |

### 4.2 Deep Link Routes

| Route | Parameters | Description |
|:------|:-----------|:------------|
| `gallery` | — | Main gallery screen |
| `detail/{imageId}` | `imageId: Long` | Full-screen image detail |
| `settings` | — | App settings |
| `clusters` | — | Cluster visualization (v2) |
