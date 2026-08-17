# Offline verification harness

**Delete this directory once `./gradlew test` runs green.**

It exists because the environment this project was assembled in had no access to Maven Central, so
the real JUnit artifacts were unavailable. `JUnitShim.kt` provides just enough of the JUnit 5 surface
for the **real, unmodified test sources** to compile, and `Runner.kt` executes them reflectively.

That is how the engine was verified before delivery:

```
44 passed, 0 failed
Property sweep: 19806 completed, 194 referred for review, 0 rejected as invalid.
School agreement: 3204 identical, 796 differing.
```

Nothing in `core/`, `engine/` or `testing-fixtures/` was changed to accommodate this harness. It is
not referenced by `settings.gradle.kts` and will never be part of a Gradle build.
