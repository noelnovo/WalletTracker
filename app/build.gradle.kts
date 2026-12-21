import org.jetbrains.kotlin.gradle.dsl.JvmTarget

val majorVersion = 3
val minorVersion = 2
val patchVersion = 2

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    id("jacoco")
}

android {
    namespace = "win.downops.wallettracker"
    compileSdk = 36

    defaultConfig {
        applicationId = "win.downops.wallettracker"
        minSdk = 24
        targetSdk = 36
        versionCode = majorVersion * 10000 + minorVersion * 100 + patchVersion
        versionName = "$majorVersion.$minorVersion.$patchVersion-alpha"
        // Compiled UI capability only; authorization always belongs to the backend.
        buildConfigField("boolean", "REGISTRATION_UI_AVAILABLE", "true")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }
    testOptions {
        unitTests.all { it.maxHeapSize = "256m" }
    }

    val devKeyFile = System.getenv("DEV_KEYSTORE_FILE")
    if (!devKeyFile.isNullOrBlank()) {
        signingConfigs.create("development") {
            storeFile = file(devKeyFile)
            storePassword = System.getenv("DEV_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("DEV_KEY_ALIAS")
            keyPassword = System.getenv("DEV_KEY_PASSWORD")
        }
    }
    buildTypes {
        debug {
            if (!devKeyFile.isNullOrBlank()) signingConfig = signingConfigs.getByName("development")
            enableUnitTestCoverage = true
            buildConfigField("String", "API_BASE_URL", "\"https://wallettracker-dev.int.downops.win\"")
            buildConfigField("String", "API_VERSION", "\"2\"")
            buildConfigField("String", "SIGN_SECRET", "\"\"") // Legacy v1 code only; never used by v2.
            isDebuggable = true
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-dev"

        }
        release {
          val apiBaseUrl = System.getenv("API_BASE_URL") ?: "https://api.downops.win"

          buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
          buildConfigField("String", "API_VERSION", "\"2\"")
          buildConfigField("String", "SIGN_SECRET", "\"\"")
          isMinifyEnabled = true
          isShrinkResources = true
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
    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
        kotlinDaemonJvmArgs = listOf("-Xmx512m", "-XX:MaxMetaspaceSize=256m")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.lifecycle.livedata.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.androidx.legacy.support.v4)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.activity)
    testImplementation(libs.junit)
    testImplementation("org.mockito:mockito-core:5.24.0")
    testImplementation("org.bouncycastle:bcprov-jdk18on:1.86")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    implementation(libs.retrofit)
    implementation(libs.gson)
    implementation(libs.swiperefreshlayout)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.biometric)
}

jacoco {
    toolVersion = "0.8.12"
}

tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")
    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }
    sourceDirectories.setFrom(files("src/main/java", "src/main/kotlin"))
    classDirectories.setFrom(fileTree("build/intermediates/javac/debug/classes") {
        exclude("**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*")
    }, fileTree("build/tmp/kotlin-classes/debug") {
        exclude("**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*")
    }, fileTree("build/intermediates/built_in_kotlinc/debug") {
        include("**/*.class")
        exclude("**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*")
    })
    executionData.setFrom(fileTree("build") {
        include("**/*.exec", "**/*.ec")
    })
}

// A fresh combined debug+release build exhausts the Gradle daemon's bounded
// metaspace when Kotlin is forced in-process (CI does this for every job).
// For only this build shape, compile with the separately bounded Kotlin daemon
// configured above; unit-test jobs keep the CI-provided in-process strategy.
val buildsBothVariants = gradle.startParameter.taskNames.any { it.endsWith("assembleDebug") } &&
    gradle.startParameter.taskNames.any { it.endsWith("assembleRelease") }
if (buildsBothVariants) {
    project.ext["kotlin.compiler.execution.strategy"] = "daemon"
}
