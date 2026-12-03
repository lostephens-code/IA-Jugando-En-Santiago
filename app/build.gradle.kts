import java.util.Properties

// API host selection order: -PbackendHost, frontend local.properties,
// then the Android emulator default. Keep a phone-specific host out of Git.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    jacoco
}
val localAndroidProperties = Properties().apply {
    val localConfig = rootProject.file("local.properties")
    if (localConfig.isFile) {
        localConfig.inputStream().buffered().use { load(it) }
    }
}
val localBackendHost = localAndroidProperties.getProperty("backendHost")
    ?.trim()
    ?.takeIf { it.isNotEmpty() }
val backendHost = providers.gradleProperty("backendHost")
    .orElse(localBackendHost ?: "10.0.2.2")
    .get()
android {
    namespace = "com.ejemplos.bars"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.ejemplos.bars"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "BACKEND_HOST", "\"$backendHost\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions { jvmTarget = "11" }
    buildFeatures { compose = true; buildConfig = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
}
dependencies {
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.barcode.scanning)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.room.common)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.zxing.core)
    debugImplementation(libs.androidx.ui.tooling)
}
tasks.register<org.gradle.testing.jacoco.tasks.JacocoReport>("jacocoDebugReport") {
    dependsOn("testDebugUnitTest")
    reports { xml.required.set(true); html.required.set(true) }
    sourceDirectories.setFrom(files("src/main/java"))
    classDirectories.setFrom(fileTree("$buildDir/tmp/kotlin-classes/debug") { include("com/ejemplos/bars/domain/**") })
    executionData.setFrom(fileTree("$buildDir") { include("jacoco/testDebugUnitTest.exec") })
}
tasks.register<org.gradle.testing.jacoco.tasks.JacocoCoverageVerification>("jacocoDebugCoverageVerification") {
    dependsOn("testDebugUnitTest")
    classDirectories.setFrom(fileTree("$buildDir/tmp/kotlin-classes/debug") { include("com/ejemplos/bars/domain/**") })
    executionData.setFrom(fileTree("$buildDir") { include("jacoco/testDebugUnitTest.exec") })
    violationRules {
        rule { limit { counter = "LINE"; value = "COVEREDRATIO"; minimum = "0.80".toBigDecimal() } }
    }
}
