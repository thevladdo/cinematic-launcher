plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// From Android 15, turning the screen makes the texts without a language lose to the tablet's second language: with
// English first and Italian second, the app turned Italian. So English also gets a folder of its own.
val english = layout.buildDirectory.dir("english")
val copyEnglish by tasks.registering(Sync::class) {
    from("src/main/res/values/strings.xml") { into("values-en") }
    into(english)
}
tasks.named("preBuild") { dependsOn(copyEnglish) }

android {
    namespace = "cinematic.launcher"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    defaultConfig {
        applicationId = "cinematic.launcher"
        minSdk = 33
        targetSdk = 36
        versionCode = 7
        versionName = "1.2"
    }
    // Play Protect blocks any APK from a browser that declares an accessibility service, so only the gestures edition has it.
    // Both share the id and the key: each one installs over the other and keeps its data.
    flavorDimensions += "edition"
    productFlavors {
        // The name of the APK in the GitHub releases: an update has to be of the same edition.
        create("standard") { isDefault = true; resValue("string", "apk", "Cinematic.apk") }
        create("gestures") { resValue("string", "apk", "Cinematic-gestures.apk") }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // The debug key is enough to install the APK by hand. Publishing the app takes a key of its own.
            signingConfig = signingConfigs.getByName("debug")
            vcsInfo.include = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    // The font and icon licenses have to travel with every copy of the app.
    sourceSets["main"].assets.srcDir(rootDir.resolve("licenses"))
    sourceSets["main"].res.srcDir(english)
    androidResources {
        // Same as Lang.APP in data/News.kt. Android also lists them in the app's language settings.
        localeFilters += listOf("en", "it", "ro", "fr", "es")
        generateLocaleConfig = true
    }
    testOptions.unitTests {
        isIncludeAndroidResources = true
        all { t ->
            // Robolectric downloads its libraries to user.home/.m2. This keeps them in Gradle's folder.
            t.systemProperty("user.home", gradle.gradleUserHomeDir.path)
            t.systemProperty("robolectric.graphicsMode", "NATIVE")
            t.setForkEvery(1); t.maxParallelForks = 2
            t.maxHeapSize = "3g"
            t.testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
        }
    }
}

kotlin { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17 } }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.09.00"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.11.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
