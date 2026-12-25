import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.memoperso.app"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.hidefix24.jadis"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "0.4"
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    sourceSets["main"].jniLibs.srcDir("build/generated/blood")
}

val compileBlood by tasks.registering(Exec::class) {
    workingDir(rootProject.file("blood"))
    inputs.files(fileTree(workingDir) { include("package.blood", "src/**/*.blood") })
    val lib = layout.buildDirectory.file("generated/blood/arm64-v8a/libjadis.so").get().asFile
    outputs.file(lib)
    doFirst { lib.parentFile.mkdirs() }
    commandLine(System.getenv("BLOOD_BIN") ?: "blood", "build", "--emit", "cdylib", "--target", "android-arm64", "-o", lib)
}

tasks.named("preBuild") { dependsOn(compileBlood) }

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
