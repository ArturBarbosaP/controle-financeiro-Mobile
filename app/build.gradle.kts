plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.br.money"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.br.money"
        minSdk = 30
        targetSdk = 34
        versionCode = 7
        versionName = "7.0.6"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_HOST", "\"10.0.2.2\"")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("String", "API_HOST", "\"clodomiro.lan\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
    viewBinding{
        enable = true
    }
}

dependencies {
    //android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    //DataStore
    implementation("androidx.datastore:datastore-preferences:1.2.1")
    //api
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    //digital
    implementation(libs.androidx.biometric.ktx)
    //splash Screen
    implementation(libs.androidx.core.splashscreen)
    //workers
    implementation(libs.androidx.work.runtime.ktx)
    //color picker
    implementation(libs.colorpickerview)
    //pie chart
    implementation ("com.github.PhilJay:MPAndroidChart:v3.1.0")
}