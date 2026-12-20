plugins {
    alias(libs.plugins.kotlin.jvm)
}

group = "io.github.khajavi.praytime"
version = "1.0.0"

dependencies {
    api(project(":core-astro"))
    api(project(":core-model"))
    implementation(libs.coroutines.core)

    testImplementation(kotlin("test"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.truth)
    testImplementation(libs.coroutines.test)
}

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(21)
}
