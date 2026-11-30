import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(libs.junit)
}

tasks.withType<Test>().configureEach {
    // Tests read the bundled puzzles and word list straight from the app's assets.
    systemProperty("lexivandra.assets", rootProject.file("app/src/main/assets").absolutePath)
    testLogging {
        events("passed", "failed", "skipped")
        showStandardStreams = true
    }
}

/** ./gradlew :core:validatePuzzles runs only the bundled-puzzle validator. */
tasks.register<Test>("validatePuzzles") {
    description = "Validates every bundled crossword level."
    group = "verification"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    filter { includeTestsMatching("*BundledPuzzleTest*") }
}
