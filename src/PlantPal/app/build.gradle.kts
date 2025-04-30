import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
}

val apiKeysPropertiesFile = rootProject.file("apikeys.properties")
val apiKeys = Properties()
if (apiKeysPropertiesFile.exists()) {
    apiKeys.load(apiKeysPropertiesFile.inputStream())
}

android {
    namespace = "com.dama.plantpal"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.dama.plantpal"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val plantIDApiKey = apiKeys.getProperty("PLANT_ID_API_KEY", "default_value")
        buildConfigField("String", "PLANT_ID_API_KEY", "\"$plantIDApiKey\"")

        val plantBookApiKey = apiKeys.getProperty("PLANT_BOOK_API_KEY", "default_value")
        buildConfigField("String", "PLANT_BOOK_API_KEY", "\"$plantBookApiKey\"")

        val plantBookClientId = apiKeys.getProperty("PLANT_BOOK_CLIENT_ID", "default_value")
        buildConfigField("String", "PLANT_BOOK_CLIENT_ID", "\"$plantBookClientId\"")

        val plantBookClientSecret = apiKeys.getProperty("PLANT_BOOK_CLIENT_SECRET", "default_value")
        buildConfigField("String", "PLANT_BOOK_CLIENT_SECRET", "\"$plantBookClientSecret\"")

        val s3AccessKey = apiKeys.getProperty("S3_ACCESS_KEY", "default_value")
        buildConfigField("String", "S3_ACCESS_KEY", "\"$s3AccessKey\"")

        val s3SecretKey = apiKeys.getProperty("S3_SECRET_KEY", "default_value")
        buildConfigField("String", "S3_SECRET_KEY", "\"$s3SecretKey\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    packagingOptions {
        exclude("META-INF/INDEX.LIST")
        exclude("META-INF/DEPENDENCIES")
        exclude("META-INF/LICENSE")
        exclude("META-INF/LICENSE.txt")
        exclude("META-INF/NOTICE")
        exclude("META-INF/NOTICE.txt")
        exclude("META-INF/ASL2.0")
        exclude("META-INF/io.netty.versions.properties")
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    testOptions {
        animationsDisabled = true
        unitTests {
            isReturnDefaultValues = true
            isIncludeAndroidResources = true

            all {
                it.useJUnitPlatform()
            }
        }
    }
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("com.google.firebase:firebase-auth:23.0.0")
    implementation("com.google.firebase:firebase-database:21.0.0")
    implementation("androidx.test:core-ktx:1.6.1")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.6")
    implementation("androidx.navigation:navigation-fragment-ktx:2.6.0")
    implementation("androidx.navigation:navigation-ui-ktx:2.6.0")
    implementation("androidx.activity:activity:1.8.0")
    implementation("androidx.core:core-animation:1.0.0")
    implementation("androidx.test.ext:junit-ktx:1.2.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.mockito:mockito-core:5.14.2")
    testImplementation ("androidx.arch.core:core-testing:2.1.0")
    testImplementation("org.junit.jupiter:junit-jupiter-api:5.8.2")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:5.8.2")

//    androidTestImplementation("androidx.test.ext:junit:1.2.1")
//    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    implementation("io.github.cdimascio:dotenv-kotlin:6.5.0")
    implementation("com.amazonaws:aws-android-sdk-s3:2.79.0")
    implementation("com.github.bumptech.glide:glide:4.16.0")
    testImplementation("org.junit.jupiter:junit-jupiter-api:5.8.2")
    testImplementation("org.junit.jupiter:junit-jupiter-params:5.8.2")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")
    implementation("com.google.code.gson:gson:2.12.1")
    implementation("com.github.PhilJay:MPAndroidChart:v3.0.2")
    implementation ("com.google.android.material:material:1.9.0")
    implementation("androidx.camera:camera-core:1.4.1")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-video:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
    implementation("androidx.camera:camera-extensions:1.4.1")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("io.insert-koin:koin-core:3.5.0")
    implementation("io.insert-koin:koin-android:3.5.0")

    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.test.espresso:espresso-intents:3.6.1")
    androidTestImplementation("com.google.firebase:firebase-auth")
    androidTestImplementation("com.google.firebase:firebase-appcheck-debug:18.0.0")
    androidTestImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("io.insert-koin:koin-test:3.5.0")
}
