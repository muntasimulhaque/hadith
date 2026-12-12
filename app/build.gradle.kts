import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.baselineprofile)
}

// The upload keystore lives in the owner's vault, outside every repository, so
// no credential can ever enter the tree. When the file is absent (a fresh
// clone, CI) the release build is unsigned instead of failing. A build can
// point at a keystore properties file of its own with
// `-Phadith.keystore=<file>`; CI uses that to sign from repository secrets.
val keystoreLayouts = listOf(
    "BSCPLC/DM (Development)/Personal Docs/Pers/My Apps/Google Play Signing Key/keystore.properties",
)
val keystoreFile: java.io.File? = (project.findProperty("hadith.keystore") as String?)
    ?.let { file(it) }
    ?.takeIf { it.isFile }
    ?: listOf("D:", "E:")
        .flatMap { drive -> keystoreLayouts.map { file("$drive/GDrive/$it") } }
        .firstOrNull { it.exists() }

val releaseKeystore = Properties()
if (keystoreFile != null) {
    releaseKeystore.load(keystoreFile.inputStream())
}
// The storeFile inside keystore.properties may carry a drive letter that does
// not match this machine, so it is resolved against the properties file's own
// folder when the literal path is absent.
val keystoreStoreFile: java.io.File? = run {
    val kf = keystoreFile ?: return@run null
    val raw = releaseKeystore.getProperty("storeFile") ?: return@run null
    val literal = file(raw)
    if (literal.exists()) literal else {
        val name = raw.substringAfterLast('/').substringAfterLast('\\')
        file("${kf.parentFile.absolutePath}/$name")
    }
}
val canSignRelease = keystoreStoreFile != null &&
    releaseKeystore.containsKey("storePassword") &&
    releaseKeystore.containsKey("keyAlias") &&
    releaseKeystore.containsKey("keyPassword")

// The content database is built by tools and copied into the assets at build
// time. The build fails with a sentence that says what to run when it is
// missing.
val contentAssets = layout.buildDirectory.dir("generated/hadithAssets")
val contentDb = rootProject.file("content/hadith.db")

/**
 * Fails with a sentence that says what to run when the database is missing.
 * A real task class, not a closure: the configuration cache cannot serialize a
 * script object, and the whole build is clean with it.
 */
@CacheableTask
abstract class CheckContent : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val database: RegularFileProperty

    @TaskAction
    fun check() {
        if (!database.get().asFile.isFile) {
            throw GradleException("content/hadith.db is missing; run ./gradlew :tools:run --args=\"build\"")
        }
    }
}

val checkContent = tasks.register<CheckContent>("checkContent") { database.set(contentDb) }

val copyContent = tasks.register<Sync>("copyContent") {
    group = "content"
    description = "Copies content/hadith.db and its manifest into the app's assets."
    from(contentDb) { rename { "hadith.db" } }
    // The manifest's content version travels with the database: the app
    // replaces the copy on the phone when the content changes, not only when
    // the app's version code does (owner decision, 0.1).
    from(rootProject.file("content/manifest.json")) { rename { "content-manifest.json" } }
    into(contentAssets)
    dependsOn(checkContent)
}

android {
    namespace = "io.github.muntasimulhaque.hadith"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "io.github.muntasimulhaque.hadith"
        minSdk = 24
        targetSdk = 37
        versionCode = 14
        versionName = "1.4"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (canSignRelease) {
                signingConfig = signingConfigs.create("release") {
                    storeFile = keystoreStoreFile
                    storePassword = releaseKeystore.getProperty("storePassword")
                    keyAlias = releaseKeystore.getProperty("keyAlias")
                    keyPassword = releaseKeystore.getProperty("keyPassword")
                }
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // java.time on Android 7, which the daily hadith's day number needs
        // (owner decision, 0.1).
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
        checkDependencies = true
        // IconLauncherShape is off by design: the Arch fills its field and
        // adaptive masking crops it on API 26 and up (owner decision, 0.1,
        // kept in 0.3).
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "IconLauncherShape")
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    sourceSets.getByName("main").assets.directories.add(contentAssets.get().asFile.absolutePath)
}

tasks.named("preBuild") { dependsOn(copyContent) }

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":data"))
    implementation(project(":ui"))
    implementation(project(":feature-reading"))
    implementation(project(":feature-search"))
    implementation(project(":feature-browse"))
    implementation(project(":feature-settings"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":benchmark"))
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    testImplementation(libs.junit)
    debugImplementation(libs.androidx.ui.test.manifest)
    debugImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
}
