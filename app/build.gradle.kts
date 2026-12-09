plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

android {
    namespace = "mx.com.gourmeet.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "mx.com.gourmeet.app"
        minSdk = 33
        targetSdk = 36
        versionCode = 10
        versionName = "1.9"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "LOCAL_ONLY", "false")
    }

    testBuildType = providers.gradleProperty("gourmeet.testBuildType").getOrElse("debug")

    buildTypes {
        debug {
            val apiUrl = providers.gradleProperty("gourmeet.apiBaseUrl")
                .getOrElse("http://192.168.1.116:3001/api/")
            buildConfigField("String", "API_BASE_URL", "\"$apiUrl\"")
        }
        create("pixel") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".local"
            versionNameSuffix = "-local"
            matchingFallbacks += listOf("debug")
            buildConfigField("boolean", "LOCAL_ONLY", "true")
            val pixelApiUrl = providers.gradleProperty("gourmeet.apiBaseUrl")
                .getOrElse("http://127.0.0.1:8081/api/")
            buildConfigField("String", "API_BASE_URL", "\"$pixelApiUrl\"")
        }
        release {
            buildConfigField("String", "API_BASE_URL", "\"http://192.168.1.116:3001/api/\"")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.androidx.activity)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.6.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.5.1")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.5.1")
    implementation(libs.common)
    implementation("com.google.android.gms:play-services-maps:18.2.0")
    implementation("com.google.android.gms:play-services-location:21.0.1")
    implementation(libs.play.services.cast.framework)
    implementation(libs.play.services.maps3d)
    implementation(libs.gms.play.services.maps3d)
    implementation(libs.androidx.material3)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    implementation("androidx.viewpager2:viewpager2:1.0.0")
    implementation("com.tbuonomo:dotsindicator:5.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    // Retrofit para API
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.10.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.10.0")
    // Corrutinas
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.6.4")
    //autocompletar
    implementation("com.google.android.libraries.places:places:3.3.0")
    // CardView
    implementation("androidx.cardview:cardview:1.0.0")
    implementation("com.google.android.material:material:1.9.0")
    implementation("com.github.bumptech.glide:glide:4.16.0")
    implementation("com.google.android.libraries.places:places:3.4.0")
    implementation("com.google.firebase:firebase-auth:22.3.1")
    // fire base
    implementation(platform("com.google.firebase:firebase-bom:34.10.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.android.gms:play-services-auth:20.7.0")
    implementation("com.google.firebase:firebase-auth:22.3.1")
    implementation("com.facebook.android:facebook-android-sdk:latest.release")
    implementation("com.facebook.android:facebook-login:16.3.0")
    // facebook
    implementation("com.facebook.android:facebook-android-sdk:[4,5)")
    // animaciones
    implementation("com.airbnb.android:lottie:6.6.7")
    // pagos de google play
    implementation("com.android.billingclient:billing-ktx:8.2.1")

}