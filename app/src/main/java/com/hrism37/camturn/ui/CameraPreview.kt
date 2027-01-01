package com.hrism37.camturn.ui

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

@Composable
internal fun CameraPreview(
    lensFacing: Int,
    targetRotation: Int,
    restartKey: Int,
    onImageCaptureReady: (ImageCapture?) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var preview by remember { mutableStateOf<Preview?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val currentOnImageCaptureReady by rememberUpdatedState(onImageCaptureReady)
    val currentOnError by rememberUpdatedState(onError)
    val currentTargetRotation by rememberUpdatedState(targetRotation)

    AndroidView(
        modifier = modifier,
        factory = { viewContext ->
            PreviewView(viewContext).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
                setBackgroundColor(AndroidColor.BLACK)
                contentDescription = "相机预览"
            }.also { previewView = it }
        },
        update = {},
    )

    LaunchedEffect(lensFacing, restartKey, previewView) {
        val view = previewView ?: return@LaunchedEffect
        preview = null
        imageCapture = null
        currentOnImageCaptureReady(null)

        try {
            val cameraProvider = context.awaitCameraProvider()
            provider = cameraProvider
            val selector = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }

            if (!cameraProvider.hasCamera(selector)) {
                currentOnError(
                    if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                        "没有可用的前置摄像头"
                    } else {
                        "没有可用的后置摄像头"
                    },
                )
                return@LaunchedEffect
            }

            val newPreview = Preview.Builder()
                .setTargetRotation(currentTargetRotation)
                .build()
            val newCapture = ImageCapture.Builder()
                .setTargetRotation(currentTargetRotation)
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setJpegQuality(95)
                .build()

            newPreview.setSurfaceProvider(view.surfaceProvider)
            runCatching { cameraProvider.unbindAll() }
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                selector,
                newPreview,
                newCapture,
            )
            preview = newPreview
            imageCapture = newCapture
            currentOnImageCaptureReady(newCapture)
        } catch (error: Throwable) {
            currentOnError("相机启动失败：${error.localizedMessage ?: "未知错误"}")
        }
    }

    LaunchedEffect(targetRotation, preview, imageCapture) {
        preview?.setTargetRotation(targetRotation)
        imageCapture?.setTargetRotation(targetRotation)
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { provider?.unbindAll() }
        }
    }
}

private suspend fun Context.awaitCameraProvider(): ProcessCameraProvider =
    suspendCancellableCoroutine { continuation ->
        val appContext = this
        val future = ProcessCameraProvider.getInstance(appContext)
        future.addListener(
            {
                try {
                    val provider = future.get()
                    if (continuation.isActive) continuation.resume(provider)
                } catch (error: Throwable) {
                    if (continuation.isActive) continuation.resumeWithException(error)
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }
