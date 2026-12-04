// Top-level build file. Versions are pinned to a combination that is known to work together.
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
    // KSP generates the Room database code at compile time (version must match Kotlin).
    id("com.google.devtools.ksp") version "1.9.24-1.0.20" apply false
}
