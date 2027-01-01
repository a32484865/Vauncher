plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// DiPlay offline authentication assets are provisioned externally (not in source).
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
        versionCode = 9
        versionName = "0.0.3-CarPlay"
    }
    localAuthenticationAssets?.let { sourceSets.getByName("main").assets.srcDir(it) }
    signingConfigs {
        create("release") {
            storeFile = file(
                providers.environmentVariable("ANDROID_KEYSTORE_PATH")
                    .getOrElse("missing-release-keystore.jks")
            )
            storePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").getOrElse("")
            keyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").getOrElse("")
            keyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").getOrElse("")
        }
    }
    buildTypes {
        release {
            optimization {
                enable = false
            }
            signingConfig = signingConfigs.getByName("release")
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
