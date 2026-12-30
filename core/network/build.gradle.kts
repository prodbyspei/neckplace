plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

android {
    namespace = "com.neckplace.core.network"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
        buildConfigField("String", "FIRESTORE_DATABASE_ID", "\"neckplace-db\"")
        buildConfigField("String", "FIREBASE_REGION", "\"europe-west2\"")
    }

    buildTypes {
        debug {
            buildConfigField("String", "ENVIRONMENT_NAME", "\"dev\"")
            buildConfigField("String", "API_BASE_URL", "\"https://neckplace-api-dev.local\"")
        }
        release {
            buildConfigField("String", "ENVIRONMENT_NAME", "\"prod\"")
            buildConfigField("String", "API_BASE_URL", "\"https://neckplace-api.neckplace.app\"")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlinOptions {
        jvmTarget = "21"
    }
}

dependencies {
    api(project(":core:model"))
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit)
}
