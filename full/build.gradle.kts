plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.hidefix24.full"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }
    defaultConfig {
        applicationId = "io.github.hidefix24.full"
        minSdk = 28
        targetSdk = 36
        versionCode = 5
        versionName = "0.5"
        ndk { abiFilters += "arm64-v8a" }
    }
    sourceSets["main"].apply {
        assets.srcDir("../app/src/main/assets")
        res.srcDir("../app/src/main/res")
        jniLibs.srcDir("build/generated/blood")
        jniLibs.srcDir("../app/build/generated/blood")
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

val compileBlood by tasks.registering(Exec::class) {
    workingDir(file("blood"))
    inputs.files(fileTree(workingDir) { include("package.blood", "src/**") })
    val lib = layout.buildDirectory.file("generated/blood/arm64-v8a/libfull.so").get().asFile
    outputs.file(lib)
    doFirst { lib.parentFile.mkdirs() }
    commandLine(System.getenv("BLOOD_BIN") ?: "blood", "build", "--emit", "cdylib", "--target", "android-arm64", "-o", lib)
}

tasks.named("preBuild") { dependsOn(compileBlood, ":app:compileBlood") }
