import com.codingfeline.buildkonfig.compiler.FieldSpec.Type.STRING
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.buildKonfig)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.koinCompiler)
}

kotlin {
    compilerOptions {
        // Room generates `actual object AppDatabaseConstructor` per target.
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    // ---------- Android ----------
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    // ---------- iOS ----------
    // No iosX64 (Intel simulator): Room 3 doesn't publish it and Kotlin 2.3 deprecates x64 Apple targets.
    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    // ---------- Desktop (JVM) ----------
    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    // ---------- Web (Kotlin/Wasm) ----------
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "composeApp"
        browser {
            commonWebpackConfig {
                outputFileName = "composeApp.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            // Compose Multiplatform
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.richEditor.compose)
            implementation(libs.compose.ui.tooling.preview)

            // Coroutines / Serialization
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)

            // Ktor (engine-agnostic; engines are wired per-platform below)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.ktor.client.logging)

            // Koin
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.koin.annotations)

            // Lifecycle / Navigation (JetBrains multiplatform artifacts)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.navigation.compose)
            implementation(libs.androidx.navigationevent.compose)

            // Room (local persistence, offline-first source of truth)
            implementation(libs.room.runtime)
            implementation(libs.room.paging)

            // Paging (lists loaded page by page from Room)
            implementation(libs.paging.common)
            implementation(libs.paging.compose)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
            implementation(libs.ktor.client.mock)
            implementation(libs.paging.testing)
        }

        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.sqlite.bundled)
        }

        // androidUnitTest runs on the JVM -> MockK is usable here (not in commonTest).
        getByName("androidUnitTest") {
            dependencies {
                implementation(libs.mockk)
                implementation(libs.kotlinx.coroutines.test)
            }
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqlite.bundled)
        }

        val desktopMain by getting
        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            // Provides Dispatchers.Main (Swing EDT) for viewModelScope on desktop.
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.sqlite.bundled)
        }

        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
            // Room on web: Web Worker driver persisting to OPFS. The worker script is a local npm package.
            implementation(libs.sqlite.web)
            implementation(libs.kotlinx.browser)
            // TODO: re-enable once composeApp/web-worker (worker.js + package.json) is added.
            // implementation(npm("sqlite-wasm-worker", layout.projectDirectory.dir("web-worker").asFile))
        }
    }
}

// ---------- Room ----------
room3 {
    // Exported schemas are committed and used for migration validation / auto-migrations.
    schemaDirectory(layout.projectDirectory.dir("schemas"))
}

// ---------- Compose resources ----------
compose.resources {
    // Generated accessor `com.pisa.app.resources.Res` instead of the default `pisa.composeapp.generated.resources`.
    packageOfResClass = "com.pisa.app.resources"
}

// ---------- Build-time configuration (BuildKonfig) ----------
// Lookup order per key: env var (api.baseUrl -> API_BASE_URL) > local.properties > gradle.properties.
// Flavor-specific keys (e.g. api.baseUrl.prod) win over the plain key when that flavor is selected
// via `-Pbuildkonfig.flavor=prod`. Never put real secrets here: values end up in the app binary.
val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}

fun configValue(key: String): String? =
    providers.environmentVariable(key.replace('.', '_').replace(Regex("([a-z])([A-Z])"), "$1_$2").uppercase()).orNull
        ?: localProperties.getProperty(key)
        ?: providers.gradleProperty(key).orNull

fun requireConfigValue(key: String): String =
    configValue(key) ?: error("Missing build config '$key'. Set it in gradle.properties, local.properties or as env var.")

buildkonfig {
    packageName = "com.pisa.app"

    defaultConfigs {
        buildConfigField(STRING, "API_BASE_URL", requireConfigValue("api.baseUrl"))
    }

    listOf("dev", "prod").forEach { flavor ->
        defaultConfigs(flavor) {
            buildConfigField(STRING, "API_BASE_URL", configValue("api.baseUrl.$flavor") ?: requireConfigValue("api.baseUrl"))
        }
    }
}

android {
    namespace = "com.pisa.app"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.pisa.app"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

compose.desktop {
    application {
        mainClass = "com.pisa.app.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "pisa"
            packageVersion = "1.0.0"
        }
    }
}

dependencies {
    // Room code generation, once per target.
    listOf("kspAndroid", "kspIosArm64", "kspIosSimulatorArm64", "kspDesktop", "kspWasmJs")
        .forEach { add(it, libs.room.compiler) }

    // Compose tooling (Preview/Inspector) is Android-only and debug-only.
    debugImplementation(libs.compose.ui.tooling)
}
