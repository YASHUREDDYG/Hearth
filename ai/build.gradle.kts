plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.google.devtools.ksp)
}

android {
    namespace = "app.hearth.ai"
    compileSdk = 37

    defaultConfig {
        minSdk = 31
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// LiteRT-LM 0.20 is built with Kotlin 2.4 metadata while Hearth still uses
// Kotlin 2.2 for the rest of the application. The public API is binary
// compatible; skip only the metadata gate for this isolated integration.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions.freeCompilerArgs.add("-Xskip-metadata-version-check")
}

dependencies {
    // Qwen2.5 Coder bundles external TFLiteWeights sections. LiteRT-LM 0.19+
    // is required for the Android GPU loader to resolve those sections.
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.20.1")
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.hilt.android.compiler)
    implementation(project(":core"))
}
