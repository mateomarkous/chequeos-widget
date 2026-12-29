plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val build = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "ar.mateo.chequeos"
    compileSdk = 36

    defaultConfig {
        applicationId = "ar.mateo.chequeos"
        minSdk = 29
        targetSdk = 34
        versionCode = build
        versionName = "1.$build"
    }

    signingConfigs {
        create("release") {
            storeFile = file("../release.jks")
            // La clave de firma solo sirve para que Android deje instalar las versiones nuevas encima. No protege datos.
            val pass = "chequeos-widget"
            storePassword = pass
            keyAlias = "chequeos"
            keyPassword = pass
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint { checkReleaseBuilds = false; abortOnError = false }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.browser:browser:1.8.0")
    implementation("com.google.androidbrowserhelper:androidbrowserhelper:2.5.0")
}
