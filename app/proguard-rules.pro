# The engine is pure Kotlin with no reflection, so it shrinks and obfuscates freely.
# Room and Hilt ship their own consumer rules.

# Keep enum names: rule codes, heir types and settlement kinds are persisted to Room by name and
# read back with valueOf(). Obfuscating them would make every saved calculation unreadable after an
# update — a data-loss bug that only appears in release builds.
-keepclassmembers enum com.zhk.faraid.core.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepnames enum com.zhk.faraid.core.model.**

# Keep the exception name so crash reports identify an engine invariant failure precisely.
-keepnames class com.zhk.faraid.engine.EngineInvariantException
