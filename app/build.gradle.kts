import java.io.ByteArrayOutputStream
import javax.inject.Inject
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.subtracker"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.subtracker"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material3.windowsizeclass)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.mlkit.entity.extraction)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.glance.appwidget)
    androidTestImplementation(libs.androidx.work.testing)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

// AGP's own `connectedDebugAndroidTest` always does a fresh install at the start of its
// own task execution, which starts with POST_NOTIFICATIONS ungranted on API 33+ - any
// `pm grant` run beforehand gets wiped out by that reinstall, so notification-asserting
// tests (RenewalCheckWorkerTest, RenewalCheckerCycleAwareTest) fail every time even though
// the app logic is correct (see docs/DECISIONS.md). This task installs with `-g` (grants
// every manifest-declared runtime permission at install time) and belt-and-braces greps
// an explicit grant too, then runs the full suite directly via `am instrument`.
// A real Task subclass (not an ad-hoc doLast block) because Gradle 9's configuration
// cache forbids using `project`/`exec` at execution time - ExecOperations must be
// constructor/property-injected instead.
abstract class RunInstrumentedTestsGranted : DefaultTask() {
    @get:Inject
    abstract val execOps: ExecOperations

    @get:Input
    abstract val adbPath: Property<String>

    @get:Input
    @get:Optional
    abstract val serial: Property<String>

    @get:InputFile
    abstract val apk: RegularFileProperty

    @get:InputFile
    abstract val testApk: RegularFileProperty

    @TaskAction
    fun run() {
        val serialArgs = serial.orNull?.let { listOf("-s", it) } ?: emptyList()
        val adbCmd = adbPath.get()
        fun adb(vararg args: String) = execOps.exec { commandLine(listOf(adbCmd) + serialArgs + args.toList()) }

        adb("install", "-r", "-g", apk.get().asFile.path)
        adb("install", "-r", "-g", testApk.get().asFile.path)
        adb("shell", "pm", "grant", "com.example.subtracker", "android.permission.POST_NOTIFICATIONS")

        val output = ByteArrayOutputStream()
        execOps.exec {
            commandLine(
                listOf(adbCmd) + serialArgs + listOf(
                    "shell", "am", "instrument", "-w", "-r",
                    "com.example.subtracker.test/androidx.test.runner.AndroidJUnitRunner"
                )
            )
            standardOutput = output
        }
        val resultText = output.toString()
        println(resultText)
        check("FAILURES!!!" !in resultText) { "Instrumented tests failed - see output above." }
    }
}

tasks.register<RunInstrumentedTestsGranted>("connectedDebugAndroidTestGranted") {
    group = "verification"
    description = "Like connectedDebugAndroidTest, but grants POST_NOTIFICATIONS before running."
    dependsOn("assembleDebug", "assembleDebugAndroidTest")
    adbPath.set(
        System.getenv("ANDROID_HOME")?.let { "$it/platform-tools/adb" }
            ?: System.getenv("ANDROID_SDK_ROOT")?.let { "$it/platform-tools/adb" }
            ?: listOf(
                "/opt/homebrew/bin/adb",
                "${System.getProperty("user.home")}/Library/Android/sdk/platform-tools/adb"
            ).firstOrNull { File(it).exists() }
            ?: "adb"
    )
    serial.set(providers.environmentVariable("ANDROID_SERIAL"))
    apk.set(layout.buildDirectory.file("outputs/apk/debug/app-debug.apk"))
    testApk.set(layout.buildDirectory.file("outputs/apk/androidTest/debug/app-debug-androidTest.apk"))
}