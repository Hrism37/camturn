package com.hrism37.camturn

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Display
import rikka.shizuku.Shizuku
import java.io.IOException
import java.lang.reflect.InvocationTargetException
import java.util.concurrent.CopyOnWriteArraySet

enum class ShizukuStatus {
    NOT_INSTALLED,
    NOT_RUNNING,
    UNAUTHORIZED,
    UNSUPPORTED,
    AUTHORIZED,
}

/**
 * 所有 Shizuku 交互与系统显示方向的读写都在这里。
 *
 * 注意：这里修改的是系统显示方向（Settings.System.ACCELEROMETER_ROTATION / USER_ROTATION），
 * 而不是相机传感器方向。本应用不申请相机权限、不打开相机。
 */
object RotationController {
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val PERMISSION_REQUEST_CODE = 2001
    private const val SETUP_URL = "https://shizuku.rikka.app/guide/setup/"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArraySet<(ShizukuStatus) -> Unit>()

    @Volatile private var appContext: Context? = null
    @Volatile private var initialized = false

    private val permissionListener = object : Shizuku.OnRequestPermissionResultListener {
        override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
            dispatchStatus()
        }
    }

    private val binderReceivedListener = object : Shizuku.OnBinderReceivedListener {
        override fun onBinderReceived() {
            dispatchStatus()
        }
    }

    private val binderDeadListener = object : Shizuku.OnBinderDeadListener {
        override fun onBinderDead() {
            dispatchStatus()
        }
    }

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            appContext = context.applicationContext
            try {
                Shizuku.addRequestPermissionResultListener(permissionListener)
                Shizuku.addBinderReceivedListener(binderReceivedListener)
                Shizuku.addBinderDeadListener(binderDeadListener)
            } catch (_: Throwable) {
                // Shizuku 未安装/未运行时注册监听可能失败；后续状态查询仍然可用。
            }
            initialized = true
        }
    }

    fun addListener(listener: (ShizukuStatus) -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: (ShizukuStatus) -> Unit) {
        listeners.remove(listener)
    }

    fun refreshStatus() {
        dispatchStatus()
    }

    private fun dispatchStatus() {
        val ctx = appContext ?: return
        mainHandler.post {
            val status = status(ctx)
            listeners.forEach { it(status) }
        }
    }

    fun status(context: Context): ShizukuStatus {
        val ctx = context.applicationContext
        return try {
            when {
                !isInstalled(ctx) -> ShizukuStatus.NOT_INSTALLED
                !Shizuku.pingBinder() -> ShizukuStatus.NOT_RUNNING
                Shizuku.isPreV11() -> ShizukuStatus.UNSUPPORTED
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> ShizukuStatus.AUTHORIZED
                else -> ShizukuStatus.UNAUTHORIZED
            }
        } catch (_: Throwable) {
            ShizukuStatus.NOT_RUNNING
        }
    }

    @Suppress("DEPRECATION")
    private fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0) != null
    } catch (_: Throwable) {
        false
    }

    fun requestPermission() {
        try {
            Shizuku.requestPermission(PERMISSION_REQUEST_CODE)
        } catch (_: Throwable) {
            // 权限弹窗只应在 UNAUTHORIZED 状态下触发；失败时界面仍可通过「打开 Shizuku」引导。
        }
    }

    fun openShizuku(context: Context): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return try {
                context.startActivity(launch)
                true
            } catch (_: Throwable) {
                false
            }
        }
        return openUrl(context, "https://shizuku.rikka.app/")
    }

    fun openSetup(context: Context): Boolean = openUrl(context, SETUP_URL)

    fun openUrl(context: Context, url: String): Boolean = try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    } catch (_: Throwable) {
        false
    }

    /** 系统是否处于自动旋转。读取 Settings.System 不需要额外权限。 */
    fun isAutoRotate(context: Context): Boolean = try {
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.ACCELEROMETER_ROTATION,
            1,
        ) != 0
    } catch (_: Throwable) {
        true
    }

    /** 当前屏幕实际旋转（0..3，对应 0°/90°/180°/270°）。 */
    fun currentDisplayQuarter(context: Context): Int {
        return try {
            val dm = context.getSystemService(DisplayManager::class.java) ?: return 0
            val rotation = dm.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: 0
            rotation.coerceIn(0, 3)
        } catch (_: Throwable) {
            0
        }
    }

    /**
     * 锁定系统显示方向。quarter=0..3 对应 0°/90°/180°/270°。
     * onResult 在主线程回调；null 表示成功，否则是失败原因。
     */
    fun setRotation(context: Context, quarter: Int, onResult: (String?) -> Unit) {
        val ctx = context.applicationContext
        Thread {
            val error = runCatching {
                ensureAuthorized(ctx)
                val q = ((quarter % 4) + 4) % 4
                shell("settings put system accelerometer_rotation 0; settings put system user_rotation $q")
                val readQuarter = shell("settings get system user_rotation").trim().toIntOrNull()
                val readAuto = shell("settings get system accelerometer_rotation").trim().toIntOrNull()
                if (readQuarter != q || readAuto != 0) {
                    throw IOException("系统没有接受旋转设置")
                }
            }.exceptionOrNull()?.let { messageFor(it) }
            mainHandler.post { onResult(error) }
        }.start()
    }

    /** 恢复系统自动旋转。 */
    fun restoreAuto(context: Context, onResult: (String?) -> Unit) {
        val ctx = context.applicationContext
        Thread {
            val error = runCatching {
                ensureAuthorized(ctx)
                shell("settings put system accelerometer_rotation 1")
                val readAuto = shell("settings get system accelerometer_rotation").trim().toIntOrNull()
                if (readAuto != 1) {
                    throw IOException("系统没有接受自动旋转设置")
                }
            }.exceptionOrNull()?.let { messageFor(it) }
            mainHandler.post { onResult(error) }
        }.start()
    }

    private fun ensureAuthorized(context: Context) {
        when (status(context)) {
            ShizukuStatus.AUTHORIZED -> return
            ShizukuStatus.NOT_INSTALLED -> throw IOException("未安装 Shizuku")
            ShizukuStatus.NOT_RUNNING -> throw IOException("Shizuku 服务未运行")
            ShizukuStatus.UNAUTHORIZED -> throw IOException("尚未授权 Shizuku")
            ShizukuStatus.UNSUPPORTED -> throw IOException("Shizuku 版本过旧，请更新")
        }
    }

    private fun messageFor(throwable: Throwable): String {
        val actual = if (throwable is InvocationTargetException && throwable.targetException != null) {
            throwable.targetException
        } else {
            throwable
        }
        return actual.message?.takeIf { it.isNotBlank() } ?: actual.javaClass.simpleName
    }

    /**
     * Shizuku 13.1.5 把 newProcess 设成了 private；通过反射调用它执行 shell 命令。
     * ProGuard 规则里保留了 rikka.shizuku.**。
     */
    private fun shell(command: String): String {
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java,
        )
        method.isAccessible = true
        val process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
        val stdout = process.inputStream.bufferedReader().use { it.readText() }
        val stderr = process.errorStream.bufferedReader().use { it.readText() }
        val exitCode = process.waitFor()
        if (exitCode != 0) {
            throw IOException(stderr.trim().ifBlank { "Shell 执行失败（退出码 $exitCode）" })
        }
        return stdout
    }
}
