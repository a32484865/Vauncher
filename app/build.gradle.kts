plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Optional signing. Keep signing material outside the repository.
val releaseStorePath = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull
val releaseStorePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull
val hasReleaseSigning = listOf(releaseStorePath, releaseStorePassword, releaseKeyAlias, releaseKeyPassword)
    .all { !it.isNullOrBlank() }

val localAuthenticationAssets = providers.environmentVariable("DIPLAY_AUTH_ASSETS_DIR")
    .orNull?.let { file(it).canonicalFile }

android {
    buildToolsVersion = "37.0.0"
    namespace = "com.val.carlauncher"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        // Independent test build: coexists with the production launcher.
        applicationId = "com.val.carlauncher.cptest"
        minSdk = 26
        targetSdk = 36
        versionCode = 11
        versionName = "0.0.5"
    }
    localAuthenticationAssets?.let { sourceSets.getByName("main").assets.srcDir(it) }
    if (hasReleaseSigning) {
        signingConfigs.create("release") {
            storeFile = file(requireNotNull(releaseStorePath))
            storePassword = releaseStorePassword
            keyAlias = releaseKeyAlias
            keyPassword = releaseKeyPassword
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }
    buildTypes {
        release {
            // Match the reference build: R8 optimization on, but no
            // shrinking or obfuscation (see proguard-rules.pro).
            isMinifyEnabled = true
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.SF",
                "META-INF/*.DSA",
                "META-INF/*.RSA"
            )
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(project(":carplay-api"))
    // Optional DiPlay module; excluded via INCLUDE_DIPLAY=0 in settings.
    if (findProject(":diplay-module") != null) {
        implementation(project(":diplay-module"))
    }
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    // Match the reference build: these libraries (and their manifest
    // components) are part of the shipped APK.
    implementation(libs.androidx.app.projected)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.work.runtime)
}


// There are no navigation graphs. Prepare the empty inputs even after clean.
val prepareEmptyNavigation by tasks.registering {
    val dirs = listOf("generated/updated_navigation_xml/debug",
        "intermediates/compiled_navigation_res/debug/compileDebugNavigationResources")
        .map { layout.buildDirectory.dir(it) }
    doLast { dirs.forEach { it.get().asFile.mkdirs() } }
}
tasks.configureEach {
    if (name.contains("NavigationResources") && name.contains("Debug")) enabled=false
    if (name=="parseDebugLocalResources" || name=="processDebugResources") dependsOn(prepareEmptyNavigation)
}
tasks.withType<JavaCompile>().configureEach { options.isFork = false }
