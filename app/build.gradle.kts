import javax.inject.Inject

plugins {
    alias(libs.plugins.android.application)
}

/** Takes the list, the fonts and their licences out of `fonts/`, so that every file exists only once. */
abstract class FontAssets : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val fonts: DirectoryProperty

    @get:OutputDirectory
    abstract val assets: DirectoryProperty

    @get:Inject
    abstract val files: FileSystemOperations

    @TaskAction
    fun copy() {
        files.sync {
            from(fonts) { include("families.json", "ttf/*.ttf", "licences/*.txt") }
            into(assets)
        }
    }
}

// The key for a release never stands in this repository. See docs/release.md.
val releaseKey: String? = System.getenv("KOLAH_KEYSTORE")

android {
    namespace = "com.kolah.keyboard"
    compileSdk = 36
    // The app is written in Java. Without this line it would carry the library of Kotlin with it.
    enableKotlin = false

    defaultConfig {
        applicationId = "com.kolah.keyboard"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseKey != null) {
            create("release") {
                storeFile = file(releaseKey)
                storePassword = System.getenv("KOLAH_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KOLAH_KEY_ALIAS") ?: "kolah"
                keyPassword = System.getenv("KOLAH_KEY_PASSWORD") ?: System.getenv("KOLAH_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // The same sources make the same app, whichever commit they stand in.
            vcsInfo.include = false
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    androidResources {
        // A font that is not packed can be read straight from the app.
        noCompress += "ttf"
    }

    dependenciesInfo {
        includeInApk = false
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
        // Newer versions of the build tools appear without a change here.
        disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable", "OldTargetApi")
    }

    sourceSets {
        getByName("test").java.directories.add("src/sharedTest/java")
        getByName("androidTest").java.directories.add("src/sharedTest/java")
    }

    // What is tested on a phone is what people install.
    testBuildType = "release"

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "3g"
            val pictures = layout.buildDirectory.dir("pictures")
            it.systemProperty("kolah.pictures", pictures.get().asFile.path)
            // When nothing has changed, Gradle takes the result from its cache. The pictures belong to it.
            it.outputs.dir(pictures).withPropertyName("pictures")
        }
    }
}

val fontAssets = tasks.register<FontAssets>("fontAssets") {
    fonts = rootProject.layout.projectDirectory.dir("fonts")
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(fontAssets, FontAssets::assets)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-processing", "-Xlint:-classfile"))
}

dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    androidTestImplementation(libs.test.junit)
    androidTestImplementation(libs.test.runner)
    androidTestImplementation(libs.test.uiautomator)
}
