plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.lfa.bbz30"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.lfa.bbz30"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":design-system"))
    implementation(project(":launcher-flow"))
    implementation(project(":app-settings-panel"))
    implementation(project(":app-calculator"))
    implementation(project(":app-clock"))
    implementation(project(":app-remember"))
    implementation(project(":app-hub"))
    implementation(project(":app-calendar"))
    implementation(project(":app-file-manager"))
    implementation(project(":app-contacts-phone"))
    implementation(project(":app-media"))
    implementation(project(":app-browser-shell"))
    implementation(libs.androidx.activity.compose)
}
