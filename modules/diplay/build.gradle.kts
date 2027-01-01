plugins {
    id("com.android.library")
}
android {
    buildToolsVersion = "37.0.0"
    namespace = "com.val.carlauncher.platform.diplay"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    sourceSets {
        getByName("main") {
            java.srcDirs("src/main/java")
            manifest.srcFile("src/main/AndroidManifest.xml")
        }
    }
}
dependencies {
    api(project(":carplay-api"))
    api(project(":common"))
    api(project(":shared"))
}

tasks.withType<JavaCompile>().configureEach { options.isFork = false }
