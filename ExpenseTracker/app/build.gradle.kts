plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("androidx.navigation.safeargs.kotlin")
    id("com.google.devtools.ksp") // ADD THIS LINE

}

android {
    namespace = "com.example.expensetracker"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.expensetracker"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        dataBinding = true
        viewBinding = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.1" // Or the version compatible with your Compose BOM (e.g., 1.5.1 if using Compose BOM 2023.08.00)
    }
}

dependencies {

        val nav_version = "2.7.7"
        val lifecycle_version = "2.8.3" // Good, consistent for lifecycle
        val coroutines_version = "1.7.3" // Good, consistent for coroutines

        // Update Room to the latest alpha/beta
        val room_version = "2.6.1" // <--- UPDATE THIS TO THE LATEST ALPHA/BETA FROM THE ANDROIDX RELEASES PAGE
        // As of late 2024/early 2025, 2.7.x alpha/beta versions are compatible with Kotlin 1.9.20+
        implementation("androidx.room:room-runtime:$room_version")
    ksp("androidx.room:room-compiler:$room_version")    // ADD THIS LINE

    implementation("androidx.room:room-ktx:$room_version")

        // Non-Compose dependencies (keep them as they are or use libs.versions.toml)
        implementation("androidx.core:core-ktx:1.13.1")
        implementation("androidx.appcompat:appcompat:1.7.0")
    implementation(libs.material)
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
        implementation("androidx.navigation:navigation-fragment-ktx:$nav_version")
        implementation("androidx.navigation:navigation-ui-ktx:$nav_version")
        implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:$lifecycle_version")
        implementation("androidx.lifecycle:lifecycle-livedata-ktx:$lifecycle_version")
        implementation("androidx.lifecycle:lifecycle-runtime-ktx:$lifecycle_version") // Keep this one
    implementation("com.google.android.material:material:1.12.0")
        implementation(libs.kotlinx.coroutines.core)
        implementation(libs.kotlinx.coroutines.android)
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")
        testImplementation("junit:junit:4.13.2")
        androidTestImplementation("androidx.test.ext:junit:1.2.1")
        androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")

        // --- Clean up potential duplicates from `libs.versions.toml` ---
        // If these are duplicates of the above, remove the redundant ones.
        // It's best to either use direct strings OR `libs` aliases, but not both for the same library.

        // Example: If you already have `implementation("androidx.core:core-ktx:1.13.1")`, remove this:
        // implementation(libs.androidx.core.ktx)

        // The direct `implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")` is fine,
        // so you might remove this if `libs.androidx.lifecycle.runtime.ktx` points to the same thing
        // or ensure it points to the same version.
        // implementation(libs.androidx.lifecycle.runtime.ktx) // Consider removing this if it's a duplicate

        // Keep your Compose-specific dependencies
        implementation(libs.androidx.activity.compose)
        implementation(platform(libs.androidx.compose.bom))
        implementation(libs.androidx.ui)
        implementation(libs.androidx.ui.graphics)
        implementation(libs.androidx.ui.tooling.preview)
        implementation(libs.androidx.material3)

        // These Nav components are duplicates, prefer the direct version defined by `nav_version`
        // if `libs.androidx.navigation.fragment.ktx` and `libs.androidx.navigation.ui.ktx`
        // point to older versions or cause confusion.
        // If your `nav_version` is always what you want, you can remove these `libs` lines.
        // implementation(libs.androidx.navigation.fragment.ktx)
        // implementation(libs.androidx.navigation.ui.ktx)

        testImplementation(libs.junit)
        androidTestImplementation(libs.androidx.junit)
        androidTestImplementation(libs.androidx.espresso.core)
        androidTestImplementation(platform(libs.androidx.compose.bom))
        androidTestImplementation(libs.androidx.ui.test.junit4)
        debugImplementation(libs.androidx.ui.tooling)
        debugImplementation(libs.androidx.ui.test.manifest)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}