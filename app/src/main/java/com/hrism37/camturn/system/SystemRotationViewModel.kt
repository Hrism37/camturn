package com.hrism37.camturn.system

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.IOException

enum class ShizukuStatus {
    NOT_INSTALLED,
    NOT_RUNNING,
    UNAUTHORIZED,
    UNSUPPORTED,
    AUTHORIZED,
}

/**
 * Optional system-wide display rotation through Shizuku.
 *
 * Shizuku is only used to lock the display rotation for the whole tablet. The camera's own
 * manual rotation is handled by CameraX in the UI and does not require Shizuku.
 */
class SystemRotationViewModel(application: Application) : AndroidViewModel(application) {
    var status by mutableStateOf(ShizukuStatus.NOT_INSTALLED)
        private set

    var hasSaved by mutableStateOf(false)
        private set

    var lastAngleIndex by mutableIntStateOf(1)
        private set

    private val mainHandler = Handler(Looper.getMainLooper())
    private val prefs = application.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val requestPermissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
            if (requestCode == REQUEST_CODE) {
                mainHandler.post { refresh() }
            }
        }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        mainHandler.post { refresh() }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        mainHandler.post { refresh() }
    }

    init {
        hasSaved = prefs.getBoolean(KEY_SAVED, false)
        lastAngleIndex = prefs.getInt(KEY_LAST_ANGLE, 1).coerceIn(0, 3)
        registerListeners()
        refresh()
    }

    fun refresh() {
        status = detectStatus()
    }

    fun requestPermission() {
        if (status == ShizukuStatus.AUTHORIZED) return
        try {
            if (!ping() || Shizuku.isPreV11()) {
                refresh()
                return
            }
            Shizuku.requestPermission(REQUEST_CODE)
        } catch (_: Throwable) {
            refresh()
        }
    }

    fun openShizuku(): Boolean {
        val context = getApplication<Application>()
        val intent = context.packageManager
            .getLaunchIntentForPackage(SHIZUKU_PACKAGE)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun lock(angleIndex: Int): Result<Unit> {
        val index = angleIndex.coerceIn(0, 3)
        val result = withContext(Dispatchers.IO) {
            runCatching {
                ensureAuthorized()

                if (!prefs.getBoolean(KEY_SAVED, false)) {
                    val before = shell(
                        "settings get system accelerometer_rotation; " +
                            "settings get system user_rotation",
                    ).trim().lines()
                    val accelerometer = before.getOrNull(0)?.trim()?.toIntOrNull() ?: 1
                    val userRotation = before.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
                    prefs.edit()
                        .putBoolean(KEY_SAVED, true)
                        .putInt(KEY_ACCEL, accelerometer)
                        .putInt(KEY_USER_ROTATION, userRotation)
                        .apply()
                }

                val after = shell(
                    "settings put system accelerometer_rotation 0; " +
                        "settings put system user_rotation $index; " +
                        "settings get system accelerometer_rotation; " +
                        "settings get system user_rotation",
                ).trim().lines()
                val accelerometerNow = after.getOrNull(0)?.trim()?.toIntOrNull()
                val userRotationNow = after.getOrNull(1)?.trim()?.toIntOrNull()

                if (accelerometerNow != 0 || userRotationNow != index) {
                    throw IOException(
                        "系统拒绝了方向设置（accel=$accelerometerNow, rotation=$userRotationNow）",
                    )
                }
            }
        }

        hasSaved = prefs.getBoolean(KEY_SAVED, false)
        if (result.isSuccess) {
            lastAngleIndex = index
            prefs.edit().putInt(KEY_LAST_ANGLE, index).apply()
        }
        return result
    }

    suspend fun restore(): Result<Unit> {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                ensureAuthorized()
                if (!prefs.getBoolean(KEY_SAVED, false)) {
                    throw IllegalStateException("没有保存过原设置")
                }

                val accelerometer = prefs.getInt(KEY_ACCEL, 1)
                val userRotation = prefs.getInt(KEY_USER_ROTATION, 0)
                val after = shell(
                    "settings put system accelerometer_rotation $accelerometer; " +
                        "settings put system user_rotation $userRotation; " +
                        "settings get system accelerometer_rotation; " +
                        "settings get system user_rotation",
                ).trim().lines()
                val accelerometerNow = after.getOrNull(0)?.trim()?.toIntOrNull()
                val userRotationNow = after.getOrNull(1)?.trim()?.toIntOrNull()

                if (accelerometerNow != accelerometer || userRotationNow != userRotation) {
                    throw IOException(
                        "系统未恢复原设置（accel=$accelerometerNow, rotation=$userRotationNow）",
                    )
                }

                prefs.edit().remove(KEY_SAVED).apply()
            }
        }

        hasSaved = prefs.getBoolean(KEY_SAVED, false)
        return result
    }

    private fun ensureAuthorized() {
        val context = getApplication<Application>()
        if (!isInstalled(context)) throw IllegalStateException("未检测到 Shizuku")
        if (!ping()) throw IllegalStateException("Shizuku 服务未运行")
        if (Shizuku.isPreV11()) throw IllegalStateException("Shizuku 版本过旧")
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            throw SecurityException("尚未授权 Shizuku")
        }
    }

    private fun shell(command: String): String {
        // Shizuku 13.1.5 将 newProcess 设为 private；这里通过反射调用它，
        // 用于执行 settings 命令。API 14 计划移除该方法，因此依赖版本已固定。
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java,
        ).apply { isAccessible = true }
        val process = method.invoke(
            null,
            arrayOf("sh", "-c", command),
            null,
            null,
        ) as Process
        val stdout = process.inputStream.bufferedReader().use { it.readText() }
        val stderr = process.errorStream.bufferedReader().use { it.readText() }
        val exitCode = process.waitFor()
        if (exitCode != 0) {
            throw IOException(stderr.ifBlank { "shell 退出码 $exitCode" })
        }
        return stdout
    }

    private fun detectStatus(): ShizukuStatus {
        val context = getApplication<Application>()
        if (!isInstalled(context)) return ShizukuStatus.NOT_INSTALLED
        if (!ping()) return ShizukuStatus.NOT_RUNNING

        val preV11 = try {
            Shizuku.isPreV11()
        } catch (_: Throwable) {
            true
        }
        if (preV11) return ShizukuStatus.UNSUPPORTED

        val granted = try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: Throwable) {
            false
        }
        return if (granted) ShizukuStatus.AUTHORIZED else ShizukuStatus.UNAUTHORIZED
    }

    private fun ping(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Throwable) {
        false
    }

    private fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        true
    } catch (_: Throwable) {
        false
    }

    private fun registerListeners() {
        try {
            Shizuku.addRequestPermissionResultListener(requestPermissionListener, mainHandler)
        } catch (_: Throwable) {
        }
        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        } catch (_: Throwable) {
        }
        try {
            Shizuku.addBinderDeadListener(binderDeadListener, mainHandler)
        } catch (_: Throwable) {
        }
    }

    override fun onCleared() {
        try {
            Shizuku.removeRequestPermissionResultListener(requestPermissionListener)
        } catch (_: Throwable) {
        }
        try {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
        } catch (_: Throwable) {
        }
        try {
            Shizuku.removeBinderDeadListener(binderDeadListener)
        } catch (_: Throwable) {
        }
        super.onCleared()
    }

    companion object {
        private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val REQUEST_CODE = 4212
        private const val PREFS = "system_rotation"
        private const val KEY_SAVED = "saved"
        private const val KEY_ACCEL = "accelerometer_rotation"
        private const val KEY_USER_ROTATION = "user_rotation"
        private const val KEY_LAST_ANGLE = "last_angle_index"
    }
}
