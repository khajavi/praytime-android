plugins {
    alias(libs.plugins.kotlin.jvm)
}

group = "io.github.khajavi.praytime"
version = "1.0.0"

dependencies {
    implementation("org.praytime:praytime:3.2.0")

    testImplementation(kotlin("test"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(21)
}
