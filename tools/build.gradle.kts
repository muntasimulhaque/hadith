import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

application {
    mainClass.set("io.github.muntasimulhaque.hadith.tools.MainKt")
    applicationDefaultJvmArgs = listOf("-Djava.awt.headless=true", "-Djava.net.preferIPv4Stack=true")
}

// The pipeline always runs from the repository root.
tasks.named<JavaExec>("run") {
    workingDir = rootProject.projectDir
}

// The graphic and icon tests rasterize text, so the test JVM runs headless
// exactly as the command does.
tasks.withType<Test>().configureEach {
    jvmArgs("-Djava.awt.headless=true")
}

dependencies {
    implementation(project(":core"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.sqlite.jdbc)
    testImplementation(libs.junit)
}
