import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val versionPropsFile = rootProject.file("version.properties")
val versionProps = Properties().apply {
    if (versionPropsFile.exists()) {
        versionPropsFile.inputStream().use { load(it) }
    }
}
val vMajor = versionProps.getProperty("MAJOR", "0").toInt()
val vMinor = versionProps.getProperty("MINOR", "0").toInt()
val vPatch = versionProps.getProperty("PATCH", "1").toInt()
val vBuildCode = versionProps.getProperty("BUILD_CODE", "1").toInt()
val vName = "$vMajor.$vMinor.$vPatch"

android {
    namespace = "com.apex.launcher"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.apex.launcher"
        minSdk = 26
        targetSdk = 36
        versionCode = vBuildCode
        versionName = vName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

base {
    archivesName.set("apex_launcher_$vName")
}

tasks.register<Copy>("copyVersionedDebugApk") {
    group = "distribution"
    description = "Copies debug APK to releases/apex_launcher_$vName.apk"
    dependsOn("assembleDebug")
    val apkDir = layout.buildDirectory.dir("outputs/apk/debug")
    from(apkDir) {
        include("*.apk")
    }
    into(rootProject.layout.projectDirectory.dir("releases"))
    rename { "apex_launcher_$vName.apk" }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
