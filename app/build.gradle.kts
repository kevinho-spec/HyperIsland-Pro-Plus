import java.io.FileInputStream
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val keystoreProperties = Properties().apply {
    val propsFile = rootProject.file("keystore.properties")
    if (propsFile.isFile) {
        FileInputStream(propsFile).use { load(it) }
    }
}

fun signingProp(envName: String, propName: String): String? =
    System.getenv(envName)?.takeIf { it.isNotBlank() }
        ?: keystoreProperties.getProperty(propName)?.takeIf { it.isNotBlank() }

val releaseStoreFilePath = signingProp("HYPERISLAND_KEYSTORE_FILE", "storeFile")
val releaseStorePassword = signingProp("HYPERISLAND_KEYSTORE_PASSWORD", "storePassword")
val releaseKeyAlias = signingProp("HYPERISLAND_KEY_ALIAS", "keyAlias")
val releaseKeyPassword = signingProp("HYPERISLAND_KEY_PASSWORD", "keyPassword")
val hasReleaseSigning = !releaseStoreFilePath.isNullOrBlank() &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

android {
    namespace = "com.hyperisland.redminote13proplus"
    // Android 16 (API 36) · Xiaomi HyperOS 3 · Redmi Note 13 Pro+ 5G (zircon)
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hyperisland.redminote13proplus"
        // minSdk 34 (Android 14): el objetivo es HyperOS 3 / Android 16 y elimina ramas legacy
        // de compatibilidad que no se pueden probar. Cubre HyperOS 1/2/3.
        minSdk = 34
        targetSdk = 36
        // Cada build de CI sube el versionCode (GITHUB_RUN_NUMBER). Sin esto, dos builds distintos
        // comparten versionCode y Android no deja instalar el segundo como actualización.
        // Fallback local: 5 (último publicado con la numeración manual).
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 5
        versionName = "4.1.0-e1"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFilePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
                enableV1Signing = false
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            isMinifyEnabled = false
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

    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.savedstate)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)

    // Capturas de diseño en JVM (CI): Robolectric renderiza Compose sin emulador
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Roborazzi escribe los PNG en app/screenshots/ durante testDebugUnitTest (sin plugin de Gradle)
tasks.withType<Test>().configureEach {
    systemProperty("roborazzi.test.record", "true")
    systemProperty("robolectric.graphicsMode", "NATIVE")
    // Los jars android-all de Robolectric se bajan en tiempo de test: por el espejo, no por
    // repo.maven.apache.org (429 visto en CI).
    systemProperty(
        "robolectric.dependency.repo.url",
        "https://maven-central.storage-download.googleapis.com/maven2",
    )
}
