plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Firebase project file is supplied from the Firebase console; keep local builds usable before setup.
if (file("google-services.json").isFile) {
    apply(plugin = "com.google.gms.google-services")
}

abstract class VerifyReleaseSigningConfig : org.gradle.api.DefaultTask() {
    @get:org.gradle.api.tasks.Input
    abstract val signingReady: org.gradle.api.provider.Property<Boolean>

    @org.gradle.api.tasks.TaskAction
    fun verify() {
        if (!signingReady.get()) {
            throw GradleException(
                "Configure the NOTEBOOKIA_RELEASE_* signing properties and an existing upload keystore " +
                    "in ~/.gradle/gradle.properties before building bundleRelease.",
            )
        }
    }
}

val releaseStoreFile = providers.gradleProperty("NOTEBOOKIA_RELEASE_STORE_FILE").orNull
val releaseStorePassword = providers.gradleProperty("NOTEBOOKIA_RELEASE_STORE_PASSWORD").orNull
val releaseKeyAlias = providers.gradleProperty("NOTEBOOKIA_RELEASE_KEY_ALIAS").orNull
val releaseKeyPassword = providers.gradleProperty("NOTEBOOKIA_RELEASE_KEY_PASSWORD").orNull
val hasReleaseSigning = listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword)
    .all { !it.isNullOrBlank() } && releaseStoreFile?.let { file(it).isFile } == true

val verifyReleaseSigningConfig = tasks.register<VerifyReleaseSigningConfig>("verifyReleaseSigningConfig") {
    group = "verification"
    description = "Checks that a signed upload bundle can be created for Google Play."
    signingReady.set(hasReleaseSigning)
}

tasks.configureEach {
    if (name == "bundleRelease" || name == "packageReleaseBundle") {
        dependsOn(verifyReleaseSigningConfig)
    }
}

android {
    namespace = "com.example.notebookia"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.notebookai"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.androidx.ink.authoring)
    implementation(libs.androidx.ink.authoring.android)
    implementation(libs.androidx.ink.authoring.compose)
    implementation(libs.androidx.ink.brush)
    implementation(libs.androidx.ink.brush.compose)
    implementation(libs.androidx.ink.nativeloader)
    implementation(libs.androidx.ink.rendering)
    implementation(libs.androidx.ink.strokes)
    implementation(libs.androidx.ink.storage)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
