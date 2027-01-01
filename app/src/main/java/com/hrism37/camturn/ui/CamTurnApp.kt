@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.hrism37.camturn.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Display
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hrism37.camturn.R
import com.hrism37.camturn.photo.PhotoStore
import com.hrism37.camturn.photo.SavedPhoto
import com.hrism37.camturn.system.ShizukuStatus
import com.hrism37.camturn.system.SystemRotationViewModel
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CamTurnApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember { mutableStateOf(hasCameraPermission(context)) }
    var requested by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        requested = true
        hasPermission = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = hasCameraPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (hasPermission) {
        CameraScreen()
    } else {
        PermissionScreen(
            denied = requested,
            onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = { openAppSettings(context) },
        )
    }
}

@Composable
private fun PermissionScreen(
    denied: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_camera),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(44.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "需要相机权限",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (denied) {
                    "权限被拒绝。你可以再次授权，或到系统设置中为「旋镜」开启相机权限。照片只保存在本机。"
                } else {
                    "旋镜用相机显示实时画面，并把照片保存到系统相册。照片只保存在本机，应用不联网。"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onRequest,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(if (denied) "重新授权" else "授予相机权限")
            }
            if (denied) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("打开系统设置")
                }
            }
        }
    }
}

@Composable
private fun CameraScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val systemViewModel: SystemRotationViewModel = viewModel()

    var showSystemSheet by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var quarterTurns by rememberSaveable { mutableStateOf(0) }
    val offsetDegrees = (quarterTurns % 4) * 90
    val displayRotation = rememberDisplayRotation()
    val targetRotation = (displayRotation + quarterTurns) % 4

    var lensFacing by rememberSaveable { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    var restartKey by remember { mutableIntStateOf(0) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    var lastPhoto by remember { mutableStateOf<SavedPhoto?>(null) }
    var flashCounter by remember { mutableIntStateOf(0) }
    val flashAlpha = remember { Animatable(0f) }

    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    LaunchedEffect(flashCounter) {
        if (flashCounter > 0) {
            flashAlpha.snapTo(0.26f)
            flashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 200))
        }
    }

    val takePhoto: () -> Unit = {
        val capture = imageCapture
        if (capture != null && !isCapturing) {
            isCapturing = true
            flashCounter += 1
            val temp = File(context.cacheDir, "camturn_${System.currentTimeMillis()}.jpg")
            val options = ImageCapture.OutputFileOptions.Builder(temp).build()
            capture.takePicture(
                options,
                executor,
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching { PhotoStore.save(context, temp) }
                            }
                            isCapturing = false
                            val photo = result.getOrNull()
                            if (photo != null) {
                                lastPhoto = photo
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val action = snackbarHostState.showSnackbar(
                                    message = "已保存到相册",
                                    actionLabel = "查看",
                                    duration = SnackbarDuration.Short,
                                )
                                if (action == SnackbarResult.ActionPerformed) {
                                    if (!openPhoto(context, photo.uri)) {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar("没有可用的相册应用")
                                    }
                                }
                            } else {
                                val error = result.exceptionOrNull()
                                runCatching { temp.delete() }
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(
                                    "保存失败：${error?.message ?: "未知错误"}",
                                )
                            }
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        runCatching { temp.delete() }
                        scope.launch {
                            isCapturing = false
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                "拍照失败：${exception.message ?: "未知错误"}",
                            )
                        }
                    }
                },
            )
        }
    }

    val switchCamera: () -> Unit = {
        if (!isCapturing) {
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                CameraSelector.LENS_FACING_BACK
            } else {
                CameraSelector.LENS_FACING_FRONT
            }
            cameraError = null
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 88.dp),
            )
        },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            val expanded = maxWidth >= 840.dp

            if (expanded) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    PreviewPane(
                        lensFacing = lensFacing,
                        targetRotation = targetRotation,
                        restartKey = restartKey,
                        offsetDegrees = offsetDegrees,
                        cameraError = cameraError,
                        flashAlpha = flashAlpha.value,
                        onImageCaptureReady = { imageCapture = it },
                        onError = { cameraError = it },
                        onRetry = {
                            cameraError = null
                            restartKey += 1
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    ControlPanel(
                        expanded = true,
                        offsetDegrees = offsetDegrees,
                        quarterTurns = quarterTurns,
                        isCapturing = isCapturing,
                        lastPhoto = lastPhoto,
                        shizukuStatus = systemViewModel.status,
                        onRotate = {
                            if (!isCapturing) {
                                quarterTurns += 1
                            }
                        },
                        onReset = { quarterTurns = 0 },
                        onCapture = takePhoto,
                        onSwitchCamera = switchCamera,
                        onOpenLastPhoto = {
                            lastPhoto?.let { photo ->
                                if (!openPhoto(context, photo.uri)) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("没有可用的相册应用")
                                    }
                                }
                            }
                        },
                        onOpenSystemSheet = { showSystemSheet = true },
                        onHelp = { showHelp = true },
                        modifier = Modifier.width(360.dp).fillMaxHeight(),
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    AppHeader(
                        expanded = false,
                        onHelp = { showHelp = true },
                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                    )
                    PreviewPane(
                        lensFacing = lensFacing,
                        targetRotation = targetRotation,
                        restartKey = restartKey,
                        offsetDegrees = offsetDegrees,
                        cameraError = cameraError,
                        flashAlpha = flashAlpha.value,
                        onImageCaptureReady = { imageCapture = it },
                        onError = { cameraError = it },
                        onRetry = {
                            cameraError = null
                            restartKey += 1
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 4.dp, bottom = 8.dp),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        ControlPanel(
                            expanded = false,
                            offsetDegrees = offsetDegrees,
                            quarterTurns = quarterTurns,
                            isCapturing = isCapturing,
                            lastPhoto = lastPhoto,
                            shizukuStatus = systemViewModel.status,
                            onRotate = {
                                if (!isCapturing) {
                                    quarterTurns += 1
                                }
                            },
                            onReset = { quarterTurns = 0 },
                            onCapture = takePhoto,
                            onSwitchCamera = switchCamera,
                            onOpenLastPhoto = {
                                lastPhoto?.let { photo ->
                                    if (!openPhoto(context, photo.uri)) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("没有可用的相册应用")
                                        }
                                    }
                                }
                            },
                            onOpenSystemSheet = { showSystemSheet = true },
                            onHelp = { showHelp = true },
                            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                        )
                    }
                }
            }

            if (showSystemSheet) {
                SystemRotationSheet(
                    viewModel = systemViewModel,
                    onDismiss = { showSystemSheet = false },
                )
            }
            if (showHelp) {
                HelpDialog(onDismiss = { showHelp = false })
            }
        }
    }
}

@Composable
private fun AppHeader(
    expanded: Boolean,
    onHelp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (expanded) 0.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "旋镜",
                style = if (expanded) {
                    MaterialTheme.typography.headlineSmall
                } else {
                    MaterialTheme.typography.titleLarge
                },
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "相机方向校正",
                style = if (expanded) {
                    MaterialTheme.typography.bodyMedium
                } else {
                    MaterialTheme.typography.labelSmall
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onHelp, modifier = Modifier.size(48.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_info),
                contentDescription = "使用说明",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun PreviewPane(
    lensFacing: Int,
    targetRotation: Int,
    restartKey: Int,
    offsetDegrees: Int,
    cameraError: String?,
    flashAlpha: Float,
    onImageCaptureReady: (ImageCapture?) -> Unit,
    onError: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.Black)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    ) {
        CameraPreview(
            lensFacing = lensFacing,
            targetRotation = targetRotation,
            restartKey = restartKey,
            onImageCaptureReady = onImageCaptureReady,
            onError = onError,
            modifier = Modifier.fillMaxSize(),
        )

        if (cameraError != null) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 320.dp).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = cameraError,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        Text("重试")
                    }
                }
            }
        }

        if (offsetDegrees != 0 && cameraError == null) {
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.68f),
                contentColor = Color.White,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_rotate_90),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "校正 +$offsetDegrees°",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        if (flashAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = flashAlpha)),
            )
        }
    }
}

@Composable
private fun ControlPanel(
    expanded: Boolean,
    offsetDegrees: Int,
    quarterTurns: Int,
    isCapturing: Boolean,
    lastPhoto: SavedPhoto?,
    shizukuStatus: ShizukuStatus,
    onRotate: () -> Unit,
    onReset: () -> Unit,
    onCapture: () -> Unit,
    onSwitchCamera: () -> Unit,
    onOpenLastPhoto: () -> Unit,
    onOpenSystemSheet: () -> Unit,
    onHelp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(28.dp)
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .then(if (expanded) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(
                    horizontal = if (expanded) 24.dp else 16.dp,
                    vertical = if (expanded) 24.dp else 16.dp,
                ),
        ) {
            if (expanded) {
                AppHeader(expanded = true, onHelp = onHelp)
                Spacer(Modifier.height(24.dp))
                AngleBlock(
                    offsetDegrees = offsetDegrees,
                    quarterTurns = quarterTurns,
                    dialSize = 128.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                RotateButton(
                    enabled = !isCapturing,
                    onClick = onRotate,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    onClick = onReset,
                    enabled = offsetDegrees != 0 && !isCapturing,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("复位 0°")
                }
                Spacer(Modifier.weight(1f))
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AngleBlock(
                        offsetDegrees = offsetDegrees,
                        quarterTurns = quarterTurns,
                        dialSize = 68.dp,
                        modifier = Modifier.width(112.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        RotateButton(
                            enabled = !isCapturing,
                            onClick = onRotate,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextButton(
                            onClick = onReset,
                            enabled = offsetDegrees != 0 && !isCapturing,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text("复位 0°")
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            CaptureRow(
                lastPhoto = lastPhoto,
                isCapturing = isCapturing,
                onCapture = onCapture,
                onSwitchCamera = onSwitchCamera,
                onOpenLastPhoto = onOpenLastPhoto,
            )
            Spacer(Modifier.height(8.dp))
            SystemDirectionRow(
                status = shizukuStatus,
                onClick = onOpenSystemSheet,
            )
        }
    }
}

@Composable
private fun AngleBlock(
    offsetDegrees: Int,
    quarterTurns: Int,
    dialSize: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = "校正角度 $offsetDegrees 度"
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AngleDial(quarterTurns = quarterTurns, dialSize = dialSize)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "$offsetDegrees°",
            style = MaterialTheme.typography.titleLarge.copy(
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = "校正角度",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AngleDial(
    quarterTurns: Int,
    dialSize: Dp,
    modifier: Modifier = Modifier,
) {
    val animatedTurns by animateFloatAsState(
        targetValue = quarterTurns.toFloat(),
        animationSpec = tween(
            durationMillis = 260,
            easing = FastOutSlowInEasing,
        ),
        label = "angleDial",
    )
    val active = quarterTurns % 4 != 0
    val ringColor = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val tickColor = MaterialTheme.colorScheme.outline
    val dotColor = if (active) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Canvas(modifier = modifier.size(dialSize)) {
        val stroke = 2.dp.toPx()
        val radius = size.minDimension / 2f - stroke * 2f
        val center = this.center

        drawCircle(
            color = ringColor,
            radius = radius,
            center = center,
            style = Stroke(width = stroke),
        )

        for (index in 0 until 4) {
            rotate(degrees = index * 90f, pivot = center) {
                drawLine(
                    color = tickColor,
                    start = Offset(center.x, center.y - radius + 7.dp.toPx()),
                    end = Offset(center.x, center.y - radius + 2.dp.toPx()),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }

        rotate(degrees = animatedTurns * 90f, pivot = center) {
            drawCircle(
                color = dotColor,
                radius = 3.5.dp.toPx(),
                center = Offset(center.x, center.y - radius),
            )
        }
    }
}

@Composable
private fun RotateButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 56.dp),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_rotate_90),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "旋转 90°",
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun CaptureRow(
    lastPhoto: SavedPhoto?,
    isCapturing: Boolean,
    onCapture: () -> Unit,
    onSwitchCamera: () -> Unit,
    onOpenLastPhoto: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        PhotoThumbnail(photo = lastPhoto, onClick = onOpenLastPhoto)
        ShutterButton(isCapturing = isCapturing, onClick = onCapture)
        IconButton(
            onClick = onSwitchCamera,
            enabled = !isCapturing,
            modifier = Modifier.size(56.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_switch_camera),
                contentDescription = "切换前后摄像头",
                modifier = Modifier.size(26.dp),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun PhotoThumbnail(
    photo: SavedPhoto?,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier.size(56.dp),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(14.dp)
        val base = Modifier
            .size(48.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        val thumbnail = photo?.thumbnail

        if (thumbnail != null) {
            Image(
                bitmap = thumbnail.asImageBitmap(),
                contentDescription = "查看最近拍摄的照片",
                modifier = base
                    .clickable(role = Role.Button, onClick = onClick)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier = base.then(
                    if (photo != null) {
                        Modifier.clickable(role = Role.Button, onClick = onClick)
                    } else {
                        Modifier
                    },
                ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_photo_library),
                    contentDescription = if (photo == null) {
                        "还没有照片"
                    } else {
                        "查看最近拍摄的照片"
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun ShutterButton(
    isCapturing: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "shutterScale",
    )

    Box(
        modifier = Modifier
            .size(80.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = !isCapturing,
                role = Role.Button,
                onClickLabel = "拍照",
                onClick = onClick,
            )
            .semantics {
                contentDescription = if (isCapturing) "正在保存照片" else "拍照"
                stateDescription = if (isCapturing) "正在保存" else "就绪"
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            if (isCapturing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                )
            }
        }
    }
}

@Composable
private fun SystemDirectionRow(
    status: ShizukuStatus,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val authorized = status == ShizukuStatus.AUTHORIZED
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(
                role = Role.Button,
                onClickLabel = "打开系统方向设置",
                onClick = onClick,
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        if (authorized) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                    ),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "系统方向",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = status.shortLabel(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal fun ShizukuStatus.shortLabel(): String = when (this) {
    ShizukuStatus.NOT_INSTALLED -> "未安装"
    ShizukuStatus.NOT_RUNNING -> "未连接"
    ShizukuStatus.UNAUTHORIZED -> "未授权"
    ShizukuStatus.UNSUPPORTED -> "版本旧"
    ShizukuStatus.AUTHORIZED -> "已连接"
}

@Composable
private fun HelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("使用说明") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "预览方向不对时，点「旋转 90°」。每点一次，画面顺时针转 90°，拍下的照片也会按校正后的方向保存。",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "照片保存在系统相册的 Pictures/CamTurn 文件夹。",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "底部「系统方向」可用 Shizuku 锁定整个平板的显示方向。不授权也能使用相机校正。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("知道了")
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    )
}

@Composable
private fun rememberDisplayRotation(): Int {
    val context = LocalContext.current
    var rotation by remember { mutableIntStateOf(Surface.ROTATION_0) }

    DisposableEffect(context) {
        val displayManager = context.getSystemService(DisplayManager::class.java)
        fun readRotation(): Int =
            displayManager.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0

        rotation = readRotation()
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                if (displayId == Display.DEFAULT_DISPLAY) {
                    rotation = readRotation()
                }
            }
        }
        displayManager.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
        onDispose { displayManager.unregisterDisplayListener(listener) }
    }
    return rotation
}

private fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA,
    ) == PackageManager.PERMISSION_GRANTED

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        android.net.Uri.fromParts("package", context.packageName, null),
    )
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun openPhoto(context: Context, uri: android.net.Uri): Boolean = try {
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "image/jpeg")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(intent)
    true
} catch (_: Throwable) {
    false
}
