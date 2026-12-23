plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.yochanan.pushup"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.yochanan.pushup"; minSdk = 26; targetSdk = 35
        versionCode = 5
        // ה־workflow מזריק versionName=0.4.<מספר הרצה> כדי שהשוואת העדכונים תעבוד
        versionName = (project.findProperty("versionName") as String?) ?: "0.4.0"
        // רק arm64-v8a (הטלפון Galaxy A36) — חותך את הספריות המקומיות
        // של ML Kit/CameraX לשאר הארכיטקטורות, שהן רוב ה־34MB
        ndk { abiFilters += "arm64-v8a" }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // חתום במפתח debug כדי שיהיה ניתן להתקנה ישירה מהטלפון
            // (אותה חתימה כמו גרסאות ה־debug הקודמות, אז זה מתקין כעדכון)
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { viewBinding = true }
}
dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    val camerax = "1.4.1"
    implementation("androidx.camera:camera-core:$camerax")
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")
    implementation("com.google.mlkit:pose-detection:18.0.0-beta5")
    implementation("com.google.zxing:core:3.5.3")
}
