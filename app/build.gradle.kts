import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

// Reads keystore credentials from local.properties (gitignored).
// Required keys: keystore.file, keystore.password, keystore.alias, keystore.keyPassword
// See local.properties.example for the expected format.
val localProps = Properties().apply {
    rootProject
        .file("local.properties")
        .takeIf { it.exists() }
        ?.inputStream()
        ?.use(::load)
}
val keystoreFilePath = localProps.getProperty("keystore.file")
val keystoreFile = keystoreFilePath?.let { file(it) }
val hasKeystore = keystoreFile?.exists() == true

android {
    namespace = "com.dealhunter.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dealhunter.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 46
        versionName = "1.25.21"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Package dos atalhos estáticos (shortcuts.xml não aceita ${applicationId}); o debug sobrescreve.
        resValue("string", "shortcut_target_package", "com.dealhunter.app")
    }

    if (hasKeystore) {
        signingConfigs {
            create("app") {
                storeFile = keystoreFile
                storePassword = localProps.getProperty("keystore.password") ?: ""
                keyAlias = localProps.getProperty("keystore.alias") ?: ""
                keyPassword = localProps.getProperty("keystore.keyPassword") ?: ""
            }
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
            // O debug usa a chave debug padrão do Android de cada máquina e outro package
            // (com.dealhunter.app.debug): assim a chave de release nunca assina um APK
            // depurável e os dois builds convivem no mesmo aparelho, com dados separados.
            applicationIdSuffix = ".debug"
            resValue("string", "shortcut_target_package", "com.dealhunter.app.debug")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (hasKeystore) signingConfig = signingConfigs.getByName("app")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }

    kotlinOptions {
        jvmTarget = "11"
        freeCompilerArgs +=
            listOf(
                "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
                "-opt-in=androidx.compose.animation.ExperimentalAnimationApi",
                "-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi",
            )
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/NOTICE.md"
            excludes += "/META-INF/LICENSE.md"
        }
    }
}

dependencies {
    // Core desugaring (for java.time on API < 26)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.4")

    // Core AndroidX
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.bundles.compose.ui)
    implementation(libs.androidx.compose.material.icons.extended)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Permissions
    implementation(libs.accompanist.permissions)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.hilt.work)
    ksp(libs.hilt.work.compiler)

    // Core modules
    implementation(project(":core:ui"))
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":core:network"))
    implementation(project(":core:notifications"))

    // Feature modules
    implementation(project(":feature:home"))
    implementation(project(":feature:search"))
    implementation(project(":feature:deals"))
    implementation(project(":feature:game-detail"))
    implementation(project(":feature:stores"))
    implementation(project(":feature:wishlist"))
    implementation(project(":feature:collection"))
    implementation(project(":feature:my-list"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:free-games"))
    implementation(project(":feature:media-viewer"))
    implementation(project(":feature:events"))

    // Logging
    implementation(libs.timber)
    implementation(libs.okhttp)
    implementation(libs.coil.network.okhttp)

    // Process restart
    implementation(libs.process.phoenix)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
