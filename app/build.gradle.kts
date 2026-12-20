import groovy.json.JsonSlurper
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.testing.Test

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val catalogDir = layout.buildDirectory.dir("generated/catalogAssets")
val fontResDir = layout.buildDirectory.dir("generated/fontRes")
fun jsonObject(path: String) = JsonSlurper().parse(rootProject.file(path)) as Map<*, *>
val graphPaths = (jsonObject("content/full_mission_index.json")["entries"] as List<*>)
    .mapNotNull { (it as Map<*, *>)["graph_path"] as? String }.distinct()
check(graphPaths.all { it.startsWith("content/") && rootProject.file(it).isFile }) { "Indexed scenario is missing" }
val characters = jsonObject("content/full_character_registry.json")["characters"] as Map<*, *>
val themes = jsonObject("content/ui/ui_theme_registry.json")
val bindings = jsonObject("content/social/11_ui_asset_bindings.json")["bindings"] as Map<*, *>
val visualPaths = buildSet<String> {
    for (actor in characters.values) {
        val record = actor as Map<*, *>
        for (key in listOf("exact_frames", "fallback")) {
            ((record[key] as? Map<*, *>)?.values.orEmpty()).forEach { frame ->
                add((frame as Map<*, *>)["path"] as String)
            }
        }
    }
    for (theme in (themes["themes"] as Map<*, *>).values) {
        val record = theme as Map<*, *>
        for (key in listOf("answer", "nav", "journal", "speech")) add("assets/${record[key]}.webp")
    }
    addAll((themes["terminal_ui_sprite_policy"] as Map<*, *>).values.filterIsInstance<String>())
    addAll(bindings.values.filterIsInstance<String>())
    // Original hardware home and menu controls, and the group-chat journal.
    addAll(listOf("06_hardware_display_transport/display_extra_wide", "02_plush_crystal/plush_home",
        "05_mechanical_keycap_variants/glossy_chart_red", "11_violet_cloud_emotions/dialogue",
        "09_frosted_neon_rgb/brain", "12_retro_lcd_yellow_orange/yellow_display",
        "06_hardware_display_transport/keypad_4", "08_charcoal_inset/settings", "08_charcoal_inset/lock").map { "assets/$it.webp" })
    addAll(rootProject.fileTree("assets/backgrounds") { include("*.png") }.files.map {
        it.relativeTo(rootProject.projectDir).invariantSeparatorsPath
    })
    addAll(rootProject.fileTree("licenses") { include("*.txt") }.files.map {
        it.relativeTo(rootProject.projectDir).invariantSeparatorsPath
    })
}
check(visualPaths.all { rootProject.file(it).isFile }) { "Referenced visual asset is missing" }
val syncFonts by tasks.registering(Sync::class) {
    from(rootProject.file("fonts")) { include("*.ttf"); rename { "ch_$it" } }
    into(fontResDir.map { it.dir("font") })
}
val syncCatalogs by tasks.registering(Sync::class) {
    from(rootProject.file("content")) {
        include("full_mission_index.json", "full_character_registry.json", "full_pack_summary.json",
            "dialogue_index.json", "modes/practice_cases.json", "modes/neuro_cases.json", "ui/ui_theme_registry.json",
            "social/03_locations.json", "social/11_ui_asset_bindings.json")
        include(graphPaths.map { it.removePrefix("content/") })
    }
    from(rootProject.projectDir) { include(visualPaths) }
    into(catalogDir)
}

android {
    namespace = "com.chutzpah.trainer"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.chutzpah.trainer"
        minSdk = 26
        targetSdk = 35
        versionCode = 11
        versionName = "0.5.6"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets.getByName("main").assets.srcDir(catalogDir)
    sourceSets.getByName("main").res.srcDir(fontResDir)
}
kotlin { jvmToolchain(17) }

tasks.named("preBuild") { dependsOn(syncCatalogs, syncFonts) }
tasks.withType<Test>().configureEach {
    testLogging { showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
    systemProperty("chutzpah.content", rootProject.file("content").absolutePath)
    systemProperty("chutzpah.assets", catalogDir.get().asFile.absolutePath)
    systemProperty("chutzpah.fonts", fontResDir.get().asFile.absolutePath)
}

dependencies {
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.19.0")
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
