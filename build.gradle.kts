plugins {
    id("com.android.application") version "8.13.0"
    id("org.jetbrains.kotlin.android") version "2.2.20"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.20"
}

// Android hökman talap edýän iki XML faýly build wagtynda awtomatik döredilýär
val gen = layout.buildDirectory.dir("gen").get().asFile
File(gen, "res/xml").mkdirs()
File(gen, "res/xml/method.xml").writeText(
    """<input-method xmlns:android="http://schemas.android.com/apk/res/android" android:settingsActivity="com.partsez.keyboard.MainActivity"/>"""
)
File(gen, "AndroidManifest.xml").writeText(
    """<manifest xmlns:android="http://schemas.android.com/apk/res/android">
<application android:label="Partsez Keyboard" android:theme="@android:style/Theme.DeviceDefault.DayNight">
<activity android:name=".MainActivity" android:exported="true">
<intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter>
</activity>
<service android:name=".Keyboard" android:exported="true" android:permission="android.permission.BIND_INPUT_METHOD">
<intent-filter><action android:name="android.view.InputMethod"/></intent-filter>
<meta-data android:name="android.view.im" android:resource="@xml/method"/>
</service>
</application>
</manifest>"""
)

android {
    namespace = "com.partsez.keyboard"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.partsez.keyboard"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        ndk { abiFilters += "arm64-v8a" }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    sourceSets.getByName("main") {
        manifest.srcFile(File(gen, "AndroidManifest.xml"))
        res.srcDirs(File(gen, "res"))
        java.srcDir("src")
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.emoji2:emoji2-emojipicker:1.6.0")
}
