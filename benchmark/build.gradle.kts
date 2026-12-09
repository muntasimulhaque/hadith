plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "io.github.muntasimulhaque.hadith.benchmark"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        minSdk = 24
        targetProjectPath = ":app"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // The speed gates are measured on the owner's emulator by law
        // (AGENTS.md, the law, 10), so the emulator warning is suppressed
        // and every number is read as an emulator number (owner decision, 0.3).
        testInstrumentationRunnerArguments["androidx.benchmark.suppressErrors"] = "EMULATOR"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// The profile is generated on the owner's own emulator, never a hosted one:
// no workflow gates on it (AGENTS.md, the law, 13; owner decision, 0.3).
// AGP 9 carries built-in Kotlin support, so no Kotlin plugin is applied.
baselineProfile {
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}
