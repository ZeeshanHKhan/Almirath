import java.io.File
import java.lang.reflect.InvocationTargetException

/**
 * LOCAL VERIFICATION ONLY. A minimal reflective test runner, used to execute the real test sources
 * without the JUnit platform. Gradle + junit-jupiter does this job in the delivered project.
 */
private const val BOLD = "[1m"
private const val GREEN = "[32m"
private const val RED = "[31m"
private const val RESET = "[0m"

fun main(args: Array<String>) {
    val root = File(args[0])
    val classNames = root.walkTopDown()
        .filter { it.extension == "class" && !it.name.contains('$') }
        .map { it.relativeTo(root).path.removeSuffix(".class").replace(File.separatorChar, '.') }
        .filter { it.endsWith("Test") }
        .sorted()
        .toList()

    var passed = 0
    var failed = 0
    val failures = mutableListOf<String>()
    val started = System.currentTimeMillis()

    for (name in classNames) {
        val clazz = Class.forName(name)
        val tests = clazz.declaredMethods
            .filter { m -> m.annotations.any { it.annotationClass.simpleName == "Test" } }
            .sortedBy { it.name }
        if (tests.isEmpty()) continue

        println("\n$BOLD$name$RESET")
        for (m in tests) {
            val label = m.annotations
                .firstOrNull { it.annotationClass.simpleName == "DisplayName" }
                ?.let { it.javaClass.getMethod("value").invoke(it) as String }
                ?: m.name
            val instance = clazz.getDeclaredConstructor().newInstance()
            m.isAccessible = true
            try {
                m.invoke(instance)
                passed++
                println("  $GREEN[PASS]$RESET $label")
            } catch (e: InvocationTargetException) {
                failed++
                val cause = e.cause ?: e
                failures += "$name.${m.name}: ${cause.message}"
                println("  $RED[FAIL]$RESET $label")
                println("      " + (cause.message?.lines()?.joinToString("\n      ") ?: cause.toString()))
            }
        }
    }

    val elapsed = System.currentTimeMillis() - started
    println("\n" + "=".repeat(76))
    println("$passed passed, $failed failed in ${elapsed}ms")
    println("=".repeat(76))
    if (failed > 0) kotlin.system.exitProcess(1)
}
