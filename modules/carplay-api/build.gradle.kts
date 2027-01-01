plugins {
    id("com.android.library")
}
android {
    buildToolsVersion = "37.0.0"
    namespace = "com.val.carlauncher.platform.api"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        minSdk = 24
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

tasks.withType<JavaCompile>().configureEach { options.isFork = false }
