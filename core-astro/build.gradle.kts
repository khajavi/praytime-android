plugins {
    alias(libs.plugins.kotlin.jvm)
}

group = "ir.intime.praytime"
version = "1.0.0"

dependencies {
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
