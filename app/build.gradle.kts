import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun readConfig(key: String): String {
    val envVal = System.getenv(key)?.trim().orEmpty()
    if (envVal.isNotEmpty()) return envVal
    return localProps.getProperty(key, "").trim()
}

fun escapeBuildConfig(value: String): String =
    value.replace("\\", "\\\\").replace("\"", "\\\"")

val defaultSupabaseUrl = escapeBuildConfig(readConfig("SUPABASE_URL"))
val defaultSupabaseAnonKey = escapeBuildConfig(readConfig("SUPABASE_ANON_KEY"))
val defaultUpdateRepo = escapeBuildConfig(
    readConfig("UPDATE_GITHUB_REPO").ifBlank { readConfig("GITHUB_REPOSITORY") }
)
val defaultUpdateManifestUrl = escapeBuildConfig(readConfig("UPDATE_MANIFEST_URL"))

val appVersionCode = readConfig("APP_VERSION_CODE").toIntOrNull() ?: 1
val appVersionName = readConfig("APP_VERSION_NAME").ifBlank { "1.0.0" }
val releaseKeystoreFile = rootProject.file(
    readConfig("KEYSTORE_PATH").ifBlank { "contigo-release.jks" }
)

android {
    namespace = "com.contigo.pareja"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.contigo.pareja"
        minSdk = 24
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "DEFAULT_SUPABASE_URL", "\"$defaultSupabaseUrl\"")
        buildConfigField("String", "DEFAULT_SUPABASE_ANON_KEY", "\"$defaultSupabaseAnonKey\"")
        buildConfigField("String", "DEFAULT_UPDATE_REPO", "\"$defaultUpdateRepo\"")
        buildConfigField("String", "DEFAULT_UPDATE_MANIFEST_URL", "\"$defaultUpdateManifestUrl\"")
    }

    signingConfigs {
        create("release") {
            if (releaseKeystoreFile.exists()) {
                storeFile = releaseKeystoreFile
                storePassword = readConfig("KEYSTORE_PASSWORD").ifBlank { "contigo2026" }
                keyAlias = readConfig("KEY_ALIAS").ifBlank { "contigo" }
                keyPassword = readConfig("KEY_PASSWORD").ifBlank { "contigo2026" }
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (releaseKeystoreFile.exists()) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
