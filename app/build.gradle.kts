plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.youseo.pro2"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.youseo.pro2"
        minSdk = 26
        targetSdk = 37
        versionCode = 28
        versionName = "9.8"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        viewBinding = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += listOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/license.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/notice.txt",
                "META-INF/ASL2.0",
                "META-INF/INDEX.LIST"
            )
        }
    }
}

dependencies {
    implementation(libs.androidx.core)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.viewpager2)
    implementation(libs.androidx.fragment)
    implementation(libs.unity.ads)

    // Firebase BoM (Bill of Materials) - manages compatible SDK versions
    implementation(platform("com.google.firebase:firebase-bom:34.19.0"))

    // Firebase Analytics (version managed automatically by the BoM)
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-messaging")
    implementation(libs.androidx.lifecycle.process)
}

if (file("google-services.json").exists() || file("src/debug/google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}
