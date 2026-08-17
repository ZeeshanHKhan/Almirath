plugins {
    alias(libs.plugins.kotlin.jvm)
}

// Pure Kotlin/JVM on purpose. If someone ever adds an Android dependency here, the module stops
// compiling — which is exactly the guard rail we want around the arithmetic.
kotlin { jvmToolchain(17) }

dependencies {
    // Coroutines is the only dependency :core carries, and only for the Flow type used by the
    // repository interfaces. No Android, no Compose, no Room.
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach { useJUnitPlatform() }
