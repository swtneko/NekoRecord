package tcuongdz.neko.record.power

import rikka.shizuku.ShizukuRemoteProcess
import java.lang.reflect.Method

/**
 * Runs one shell command with Shizuku's permission.
 *
 * The Shizuku API artifact keeps [rikka.shizuku.Shizuku.newProcess] private, so
 * a direct call does not compile. Reflection reaches the same method without a
 * copy of the Shizuku source.
 */
object ShizukuShell {

    private val newProcess: Method? = runCatching {
        Class.forName("rikka.shizuku.Shizuku")
            .getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            .apply { isAccessible = true }
    }.getOrNull()

    /** True when the Shizuku library still has the private shell method. */
    fun isSupported(): Boolean = newProcess != null

    /** Starts the command, or returns null when Shizuku cannot start it. */
    fun start(command: Array<String>): ShizukuRemoteProcess? {
        val method = newProcess ?: return null
        return runCatching {
            method.invoke(null, command, null, null) as? ShizukuRemoteProcess
        }.getOrNull()
    }
}
