# PeloSync Code Review

This document provides a comprehensive code review of the PeloSync Android application with specific, actionable improvement suggestions.

---

## Executive Summary

PeloSync is a well-structured Android application that bridges Peloton Bike+ metrics with smart home ecosystems via MQTT. The codebase demonstrates good use of modern Kotlin patterns, Jetpack Compose, and coroutines. However, there are several areas that could benefit from improvements in security, reliability, testability, and maintainability.

---

## Critical Issues

### 1. Security: Password Stored in Plain Text

**Location:** `MqttSettings.kt:17`, `MqttSettingsRepository.kt:44`

**Issue:** MQTT password is stored in plain text in DataStore preferences, which can be extracted from device backups or rooted devices.

**Recommendation:**
```kotlin
// Use EncryptedSharedPreferences or Android Keystore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

val masterKey = MasterKey.Builder(context)
    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
    .build()

val encryptedPrefs = EncryptedSharedPreferences.create(
    context,
    "mqtt_secure_prefs",
    masterKey,
    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
)
```

### 2. Memory Leak: Unscoped CoroutineScope in MqttClientManager

**Location:** `MqttClientManager.kt:190`

**Issue:** `CoroutineScope(Dispatchers.IO).launch` creates an orphan coroutine scope that isn't tied to any lifecycle, causing potential memory leaks.

**Current Code:**
```kotlin
reconnectJob = CoroutineScope(Dispatchers.IO).launch {
    // ...
}
```

**Recommendation:**
```kotlin
// Inject a scope or use a class-level scope that can be cancelled
class MqttClientManager(
    private val context: Context,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {
    // Cancel in a cleanup method
    fun release() {
        scope.cancel()
    }
}
```

### 3. Race Condition: Workout Completion Check

**Location:** `PeloSyncService.kt:196-203`

**Issue:** The workout completion check runs every 100ms in a loop, but `getCompletedWorkout()` could return the same workout multiple times before `startTime` is reset, causing duplicate saves.

**Current Code:**
```kotlin
if (!workoutTracker.isActive.value) {
    workoutTracker.getCompletedWorkout()?.let { workout ->
        if (workout.durationSeconds > 60) {
            workoutRepository.saveWorkout(workout)  // Could be called multiple times!
        }
    }
}
```

**Recommendation:**
```kotlin
// Track whether the completed workout was already processed
private var lastCompletedWorkoutTime: Long = 0

if (!workoutTracker.isActive.value) {
    workoutTracker.getCompletedWorkout()?.let { workout ->
        if (workout.durationSeconds > 60 && workout.startTime != lastCompletedWorkoutTime) {
            lastCompletedWorkoutTime = workout.startTime
            workoutRepository.saveWorkout(workout)
            mqttPublisher.publishWorkoutSummary(workout)
        }
    }
}
```

---

## High Priority Improvements

### 4. Error Handling: Silent Failures in BikeDataReader

**Location:** `BikeDataReader.kt:62-65`

**Issue:** Errors reading bike data are logged but otherwise silently ignored. The caller has no way to distinguish between "no data available" and "error occurred".

**Recommendation:**
```kotlin
sealed class BikeDataResult {
    data class Success(val metrics: BikeMetrics) : BikeDataResult()
    data class Error(val exception: Exception) : BikeDataResult()
    object NotConnected : BikeDataResult()
}

suspend fun read(): BikeDataResult = withContext(Dispatchers.IO) {
    val serviceBinder = binder.getBinder() ?: return@withContext BikeDataResult.NotConnected

    try {
        // ... existing logic
        BikeDataResult.Success(bikeDataToMetrics(bikeData))
    } catch (e: Exception) {
        Log.e(TAG, "Error reading bike data", e)
        BikeDataResult.Error(e)
    } finally {
        parcel.recycle()
        parcel2.recycle()
    }
}
```

### 5. Deprecated API Usage: getRunningServices()

**Location:** `SettingsViewModel.kt:55-65`

**Issue:** `ActivityManager.getRunningServices()` is deprecated since API 26 and may not return accurate results on modern Android versions.

**Recommendation:**
```kotlin
// Use a bound service connection or a shared state mechanism
class ServiceConnectionManager(private val context: Context) {
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            _isConnected.value = true
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            _isConnected.value = false
        }
    }

    fun bind() {
        context.bindService(
            Intent(context, PeloSyncService::class.java),
            connection,
            Context.BIND_AUTO_CREATE
        )
    }
}
```

### 6. Missing Input Validation

**Location:** `MqttSettings.kt:26-28`, `SettingsScreen.kt:126-127`

**Issue:** No validation for broker address format, port range, or topic naming conventions. Invalid input could cause runtime crashes or security issues.

**Recommendation:**
```kotlin
data class MqttSettings(
    // ... existing fields
) {
    fun validate(): List<ValidationError> {
        val errors = mutableListOf<ValidationError>()

        if (brokerAddress.isNotBlank()) {
            if (!isValidHostname(brokerAddress) && !isValidIpAddress(brokerAddress)) {
                errors.add(ValidationError.InvalidBrokerAddress)
            }
        }

        if (brokerPort !in 1..65535) {
            errors.add(ValidationError.InvalidPort)
        }

        if (baseTopic.contains('#') || baseTopic.contains('+')) {
            errors.add(ValidationError.InvalidTopicCharacters)
        }

        return errors
    }

    private fun isValidHostname(host: String): Boolean {
        val hostnamePattern = "^([a-zA-Z0-9]|[a-zA-Z0-9][a-zA-Z0-9\\-]*[a-zA-Z0-9])(\\.[a-zA-Z0-9]|\\.[a-zA-Z0-9][a-zA-Z0-9\\-]*[a-zA-Z0-9])*$"
        return host.matches(hostnamePattern.toRegex())
    }

    private fun isValidIpAddress(ip: String): Boolean {
        return try {
            InetAddress.getByName(ip)
            true
        } catch (e: Exception) {
            false
        }
    }
}

sealed class ValidationError {
    object InvalidBrokerAddress : ValidationError()
    object InvalidPort : ValidationError()
    object InvalidTopicCharacters : ValidationError()
}
```

### 7. Thread Safety: WorkoutTracker State

**Location:** `WorkoutTracker.kt:34-47`

**Issue:** Multiple mutable fields are accessed from potentially different threads without synchronization. While `onMetrics()` is called from a single coroutine, the class isn't thread-safe if used differently.

**Recommendation:**
```kotlin
class WorkoutTracker(private var userProfile: UserProfile) {
    // Use AtomicReference for thread safety or ensure single-threaded access via Mutex
    private val mutex = Mutex()

    suspend fun onMetrics(metrics: BikeMetrics) = mutex.withLock {
        // ... existing logic
    }
}
```

---

## Medium Priority Improvements

### 8. Dependency Injection

**Issue:** Components are created directly in `PeloSyncService.onCreate()` and ViewModels, making testing difficult and creating tight coupling.

**Location:** `PeloSyncService.kt:66-79`, `SettingsViewModel.kt:22-24`

**Recommendation:** Adopt Hilt or Koin for dependency injection:
```kotlin
// build.gradle.kts
implementation("com.google.dagger:hilt-android:2.48")
ksp("com.google.dagger:hilt-android-compiler:2.48")

// Module
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideMqttClientManager(@ApplicationContext context: Context): MqttClientManager {
        return MqttClientManager(context)
    }

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.getInstance(context)
    }
}

// Service
@AndroidEntryPoint
class PeloSyncService : Service() {
    @Inject lateinit var bikeDataReader: BikeDataReader
    @Inject lateinit var mqttClientManager: MqttClientManager
    // ...
}
```

### 9. Database Migration Strategy

**Location:** `AppDatabase.kt:8`

**Issue:** `exportSchema = false` prevents migration planning. When the schema changes, users will lose all workout history.

**Recommendation:**
```kotlin
@Database(
    entities = [Workout::class],
    version = 1,
    exportSchema = true  // Enable schema export for migration planning
)
abstract class AppDatabase : RoomDatabase() {
    // ...

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add migration logic
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(/*...*/)
                    .addMigrations(MIGRATION_1_2)
                    .build()
            }
        }
    }
}
```

### 10. Hardcoded Magic Numbers

**Location:** Multiple files

**Issue:** Various magic numbers are scattered throughout the code without clear documentation.

**Examples:**
- `BikeDataReader.kt:18`: `TRANSACTION_GET_BIKE_DATA = 14`
- `WorkoutTracker.kt:22`: `END_ZERO_CADENCE_MS = 60_000L`
- `PeloSyncService.kt:198`: `workout.durationSeconds > 60`
- `PeloSyncService.kt:208`: `delay(100)` - 10Hz polling

**Recommendation:** Centralize configuration:
```kotlin
object AppConfig {
    object Workout {
        const val MIN_DURATION_TO_SAVE_SECONDS = 60
        const val AUTO_END_ZERO_CADENCE_MS = 60_000L
        const val START_CADENCE_THRESHOLD = 30
        const val START_CONSECUTIVE_READINGS = 10
    }

    object Polling {
        const val SENSOR_READ_INTERVAL_MS = 100L  // 10Hz
        const val DEFAULT_MQTT_PUBLISH_INTERVAL_MS = 1000
    }

    object Connection {
        const val MQTT_RECONNECT_BASE_DELAY_MS = 5000L
        const val MQTT_MAX_RECONNECT_ATTEMPTS = 10
    }
}
```

### 11. Missing Null Safety in Speed Calculation

**Location:** `BikeDataReader.kt:99-119`

**Issue:** The Newton-Raphson iteration could produce NaN or infinity for edge cases.

**Recommendation:**
```kotlin
private fun calculateSpeed(power: Int, cadence: Int): Float {
    if (power <= 0 || cadence <= 0) return 0f

    val p = power.toDouble()
    var v = kotlin.math.pow(p / AERO_FACTOR, 1.0 / 3.0)

    // Guard against invalid initial guess
    if (!v.isFinite() || v <= 0) return 0f

    repeat(3) {
        val f = ROLLING_RESISTANCE_FACTOR * v + AERO_FACTOR * v * v * v - p
        val fPrime = ROLLING_RESISTANCE_FACTOR + 3 * AERO_FACTOR * v * v
        if (fPrime > 0.001) {  // Avoid division by near-zero
            val delta = f / fPrime
            if (delta.isFinite()) {
                v -= delta
            }
        }
    }

    // Validate result
    if (!v.isFinite() || v < 0) return 0f

    val speedKmh = v * 3.6
    return speedKmh.toFloat().coerceIn(0f, 80f)
}
```

---

## Low Priority Improvements

### 12. Compose State Management Optimization

**Location:** `SettingsScreen.kt:103-115` and similar patterns

**Issue:** Using `remember` with mutable state that mirrors ViewModel state creates unnecessary recompositions and potential state desynchronization.

**Current Pattern:**
```kotlin
var address by remember(settings.brokerAddress) {
    mutableStateOf(settings.brokerAddress)
}
```

**Recommendation:** Use direct binding or debounced updates:
```kotlin
// Option 1: Direct binding (simpler)
OutlinedTextField(
    value = settings.brokerAddress,
    onValueChange = { viewModel.updateBrokerAddress(it) },
    // ...
)

// Option 2: Debounced updates (better for frequent changes)
@Composable
fun DebouncedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    debounceMs: Long = 300L,
    // other params
) {
    var localValue by remember { mutableStateOf(value) }

    LaunchedEffect(localValue) {
        delay(debounceMs)
        if (localValue != value) {
            onValueChange(localValue)
        }
    }

    LaunchedEffect(value) {
        localValue = value
    }

    OutlinedTextField(
        value = localValue,
        onValueChange = { localValue = it },
        // ...
    )
}
```

### 13. Resource Cleanup on Configuration Change

**Location:** `SettingsViewModel.kt:47-52`

**Issue:** Infinite loop polling for service status without proper cancellation.

**Current Code:**
```kotlin
viewModelScope.launch {
    while (true) {
        _isServiceRunning.value = isServiceRunning()
        delay(2000)
    }
}
```

**Recommendation:**
```kotlin
init {
    viewModelScope.launch {
        while (isActive) {  // Check for cancellation
            _isServiceRunning.value = checkServiceRunning()
            delay(2000)
        }
    }
}
```

### 14. Logging Strategy

**Issue:** Using `Log.d`, `Log.e`, etc. directly. In production, debug logs should be disabled and log levels should be configurable.

**Recommendation:**
```kotlin
object Logger {
    var isDebugEnabled = BuildConfig.DEBUG

    fun d(tag: String, message: String) {
        if (isDebugEnabled) {
            Log.d(tag, message)
        }
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        Log.e(tag, message, throwable)
        // Optionally send to crash reporting (Crashlytics, Sentry)
    }
}
```

### 15. Accessibility

**Location:** `SettingsScreen.kt`, other UI components

**Issue:** Missing content descriptions for screen readers and accessibility support.

**Recommendation:**
```kotlin
Switch(
    checked = settings.useTls,
    onCheckedChange = { viewModel.updateUseTls(it) },
    modifier = Modifier.semantics {
        contentDescription = "Enable TLS encryption, currently ${if (settings.useTls) "enabled" else "disabled"}"
    }
)
```

---

## Testing Recommendations

### Current State
- No unit tests, integration tests, or UI tests present

### Recommended Test Coverage

1. **Unit Tests (Priority: High)**
   - `CalorieCalculator` - edge cases, different profiles
   - `WorkoutTracker` - state machine transitions
   - `MqttSettings` - validation logic
   - Speed calculation in `BikeDataReader`

2. **Integration Tests (Priority: Medium)**
   - Room database operations
   - DataStore read/write
   - Workout lifecycle (start → accumulate → end → save)

3. **UI Tests (Priority: Low)**
   - Settings screen state changes
   - Navigation between screens

**Example Test:**
```kotlin
class CalorieCalculatorTest {
    @Test
    fun `calculateCalories returns zero for zero power`() {
        val calculator = CalorieCalculator(UserProfile())
        assertEquals(0f, calculator.calculateCalories(0, 60f))
    }

    @Test
    fun `calculateCalories returns zero for negative duration`() {
        val calculator = CalorieCalculator(UserProfile())
        assertEquals(0f, calculator.calculateCalories(100, -1f))
    }

    @Test
    fun `higher fitness level burns fewer calories for same work`() {
        val beginner = CalorieCalculator(UserProfile(fitnessLevel = FitnessLevel.BEGINNER))
        val advanced = CalorieCalculator(UserProfile(fitnessLevel = FitnessLevel.ADVANCED))

        val beginnerCals = beginner.calculateCalories(200, 3600f)
        val advancedCals = advanced.calculateCalories(200, 3600f)

        assertTrue(beginnerCals > advancedCals)
    }
}
```

---

## Architecture Improvements

### 1. Consider Clean Architecture Layers

Current structure mixes concerns. Consider:

```
app/
├── data/
│   ├── local/           # Room, DataStore
│   ├── remote/          # MQTT
│   └── repository/      # Repository implementations
├── domain/
│   ├── model/           # Domain models
│   ├── repository/      # Repository interfaces
│   └── usecase/         # Business logic
└── presentation/
    ├── ui/              # Compose screens
    └── viewmodel/       # ViewModels
```

### 2. Use Cases for Complex Business Logic

**Example:**
```kotlin
class StartWorkoutUseCase(
    private val workoutTracker: WorkoutTracker,
    private val mqttPublisher: MqttPublisher
) {
    operator fun invoke() {
        workoutTracker.forceStart()
        mqttPublisher.publishWorkoutState(active = true)
    }
}
```

---

## Performance Recommendations

1. **Reduce MQTT publish frequency** when metrics haven't changed significantly
2. **Use `distinctUntilChanged()`** on StateFlows to prevent redundant updates
3. **Consider batching** database writes for high-frequency calorie updates
4. **Profile memory usage** during long workout sessions

---

## Summary of Priorities

| Priority | Issue | Effort |
|----------|-------|--------|
| Critical | Password plain text storage | Medium |
| Critical | Memory leak in MqttClientManager | Low |
| Critical | Race condition in workout save | Low |
| High | Error handling improvements | Medium |
| High | Deprecated API replacement | Medium |
| High | Input validation | Medium |
| Medium | Dependency injection | High |
| Medium | Database migrations | Low |
| Medium | Configuration centralization | Low |
| Low | Compose optimizations | Medium |
| Low | Accessibility | Medium |
| Low | Testing infrastructure | High |

---

*Review conducted on: 2026-01-15*
*Codebase version: 1.0.0 (commit a3c77be)*
