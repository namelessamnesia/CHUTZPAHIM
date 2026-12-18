import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.testing.Test

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val catalogDir = layout.buildDirectory.dir("generated/catalogAssets")
val syncCatalogs by tasks.registering(Sync::class) {
    from(rootProject.file("content")) {
        include("full_mission_index.json", "full_character_registry.json", "full_pack_summary.json",
            "dialogues/M01.json", "social/04_dialogue_graphs.json")
    }
    into(catalogDir)
}

android {
    namespace = "com.chutzpah.trainer"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.chutzpah.trainer"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets.getByName("main").assets.srcDir(catalogDir)
}
kotlin { jvmToolchain(17) }

tasks.named("preBuild") { dependsOn(syncCatalogs) }
tasks.withType<Test>().configureEach {
    systemProperty("chutzpah.content", rootProject.file("content").absolutePath)
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
