plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.ccpquiz.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ccpquiz.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Signed with the debug key so the APK can be side-loaded directly.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}

tasks.withType<Test>().configureEach {
    // Optional: -DscreenshotDir=/some/dir saves rendered screens from the UI test.
    systemProperty("screenshotDir", System.getProperty("screenshotDir") ?: "")
    // Optional: lets Robolectric download its Android jars from a Maven Central mirror.
    System.getProperty("robolectric.dependency.repo.url")?.let {
        systemProperty("robolectric.dependency.repo.url", it)
    }
}
