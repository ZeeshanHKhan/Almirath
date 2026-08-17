plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin { jvmToolchain(17) }

dependencies {
    api(project(":core"))

    testImplementation(project(":testing-fixtures"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    // The property sweep generates tens of thousands of cases; give it room and show its output.
    maxHeapSize = "2g"
    testLogging { showStandardStreams = true }
}
