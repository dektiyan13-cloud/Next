plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace="com.pijar.assistant"; compileSdk=35
    defaultConfig { applicationId="com.pijar.assistant"; minSdk=30; targetSdk=30; versionCode=2; versionName="1.1" }
    buildTypes { release { isMinifyEnabled=false } }
    compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget="17" }
}
dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("com.google.mlkit:text-recognition:16.0.1")

    testImplementation("junit:junit:4.13.2")
    // android.jar hanya berisi stub org.json ("not mocked"); unit test JVM butuh implementasi asli.
    testImplementation("org.json:json:20240303")
}
