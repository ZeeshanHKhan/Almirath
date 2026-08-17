@file:Suppress("unused")

package org.junit.jupiter.api

// LOCAL VERIFICATION ONLY — not part of the shipped app.
//
// Maven Central is unreachable from the sandbox this project was assembled in, so this file provides
// just enough of the JUnit 5 surface for the real, unmodified test sources to compile and run there.
// In the delivered project this directory is excluded from the Gradle build and the genuine
// junit-jupiter artifacts are used instead. Its only purpose is to prove the shipped tests pass.

@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION)
annotation class Test

@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
annotation class DisplayName(val value: String)

object Assertions {
    @JvmStatic
    fun assertEquals(expected: Any?, actual: Any?) = assertEquals(expected, actual, null)

    @JvmStatic
    fun assertEquals(expected: Any?, actual: Any?, message: String?) {
        if (expected != actual) {
            throw AssertionError((message?.plus(" ==> ") ?: "") + "expected: <$expected> but was: <$actual>")
        }
    }

    @JvmStatic
    fun assertTrue(condition: Boolean) = assertTrue(condition, null)

    @JvmStatic
    fun assertTrue(condition: Boolean, message: String?) {
        if (!condition) throw AssertionError(message ?: "expected condition to be true")
    }

    @JvmStatic
    fun assertFalse(condition: Boolean) = assertFalse(condition, null)

    @JvmStatic
    fun assertFalse(condition: Boolean, message: String?) {
        if (condition) throw AssertionError(message ?: "expected condition to be false")
    }

    @JvmStatic
    fun assertNotEquals(unexpected: Any?, actual: Any?) {
        if (unexpected == actual) throw AssertionError("expected values to differ but both were <$actual>")
    }

    @JvmStatic
    fun assertNotNull(actual: Any?) {
        if (actual == null) throw AssertionError("expected a value but found null")
    }

    @JvmStatic
    fun <V> fail(message: String): V = throw AssertionError(message)
}

inline fun <reified T : Throwable> assertThrows(executable: () -> Unit): T {
    try {
        executable()
    } catch (t: Throwable) {
        if (t is T) return t
        throw AssertionError("Expected ${T::class.simpleName} but got ${t::class.simpleName}: ${t.message}")
    }
    throw AssertionError("Expected ${T::class.simpleName} but nothing was thrown")
}
