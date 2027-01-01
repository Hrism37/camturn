@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.hrism37.camturn.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hrism37.camturn.R
import com.hrism37.camturn.system.ShizukuStatus
import com.hrism37.camturn.system.SystemRotationViewModel
import kotlinx.coroutines.launch

private val SYSTEM_ANGLES = listOf(
    "0° 自然",
    "90° 顺时针",
    "180° 倒置",
    "270° 逆时针",
)

@Composable
fun SystemRotationSheet(
    viewModel: SystemRotationViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isWorking by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    val statusContainer = if (viewModel.status == ShizukuStatus.AUTHORIZED) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val statusContent = if (viewModel.status == ShizukuStatus.AUTHORIZED) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    LaunchedEffect(viewModel.status) {
        feedback = null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "系统方向",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "通过 Shizuku 锁定整个平板的显示方向",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusContainer,
                    contentColor = statusContent,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusContent),
                        )
                        Text(
                            text = viewModel.status.shortLabel(),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            Text(
                text = statusMessage(viewModel.status),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (viewModel.status == ShizukuStatus.AUTHORIZED) {
                Column(
                    modifier = Modifier.selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "选择显示方向",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    for (rowIndex in 0 until 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            for (columnIndex in 0 until 2) {
                                val index = rowIndex * 2 + columnIndex
                                val selected = viewModel.hasSaved && viewModel.lastAngleIndex == index
                                RotationOption(
                                    label = SYSTEM_ANGLES[index],
                                    selected = selected,
                                    enabled = !isWorking,
                                    onClick = {
                                        if (!isWorking) {
                                            scope.launch {
                                                isWorking = true
                                                val result = viewModel.lock(index)
                                                isWorking = false
                                                result.onSuccess {
                                                    feedback = "已锁定显示方向为 ${SYSTEM_ANGLES[index]}"
                                                    isError = false
                                                }.onFailure { error ->
                                                    feedback = "设置失败：${error.message ?: "未知错误"}"
                                                    isError = true
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                if (viewModel.hasSaved) {
                    Text(
                        text = "当前已锁定系统方向。退出旋镜后仍然生效，使用完请记得恢复。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilledTonalButton(
                        onClick = {
                            if (!isWorking) {
                                scope.launch {
                                    isWorking = true
                                    val result = viewModel.restore()
                                    isWorking = false
                                    result.onSuccess {
                                        feedback = "已恢复原方向设置"
                                        isError = false
                                    }.onFailure { error ->
                                        feedback = "恢复失败：${error.message ?: "未知错误"}"
                                        isError = true
                                    }
                                }
                            }
                        },
                        enabled = !isWorking,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        shape = RoundedCornerShape(20.dp),
                    ) {
                        if (isWorking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Text("恢复原方向设置")
                    }
                }
            } else {
                StatusActions(
                    status = viewModel.status,
                    onOpenShizuku = {
                        if (!viewModel.openShizuku()) {
                            feedback = "没有找到 Shizuku 应用"
                            isError = true
                        }
                    },
                    onRequestPermission = {
                        viewModel.requestPermission()
                        feedback = "已请求授权，请在 Shizuku 弹窗中允许"
                        isError = false
                    },
                    onLearnMore = {
                        if (!openUrl(context, "https://shizuku.rikka.app/")) {
                            feedback = "没有可用的浏览器"
                            isError = true
                        }
                    },
                )
            }

            if (isWorking) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "正在设置…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            feedback?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.tertiary
                    },
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_info),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "上面的旋转按钮只改变旋镜的预览和照片；这里的系统方向会改变整个平板的显示方向。相机校正本身不需要 Shizuku。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (viewModel.status != ShizukuStatus.AUTHORIZED) {
                TextButton(
                    onClick = {
                        viewModel.refresh()
                        feedback = null
                    },
                    enabled = !isWorking,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("刷新连接状态")
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("完成")
            }
        }
    }
}

@Composable
private fun StatusActions(
    status: ShizukuStatus,
    onOpenShizuku: () -> Unit,
    onRequestPermission: () -> Unit,
    onLearnMore: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (status) {
            ShizukuStatus.NOT_INSTALLED -> {
                Button(
                    onClick = onLearnMore,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text("了解 Shizuku")
                }
            }

            ShizukuStatus.NOT_RUNNING -> {
                Button(
                    onClick = onOpenShizuku,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text("打开 Shizuku")
                }
            }

            ShizukuStatus.UNAUTHORIZED -> {
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text("允许 Shizuku 权限")
                }
                FilledTonalButton(
                    onClick = onOpenShizuku,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text("打开 Shizuku")
                }
            }

            ShizukuStatus.UNSUPPORTED -> {
                Button(
                    onClick = onOpenShizuku,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Text("打开 Shizuku")
                }
            }

            ShizukuStatus.AUTHORIZED -> Unit
        }
    }
}

@Composable
private fun RotationOption(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .heightIn(min = 64.dp)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics {
                contentDescription = "锁定显示方向 $label"
                stateDescription = if (selected) "已选中" else "未选中"
            },
        shape = shape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun statusMessage(status: ShizukuStatus): String = when (status) {
    ShizukuStatus.NOT_INSTALLED ->
        "未检测到 Shizuku。安装 Shizuku 并启动服务后，才能锁定系统显示方向。"

    ShizukuStatus.NOT_RUNNING ->
        "Shizuku 服务当前未运行。请在 Shizuku 中启动服务，然后回来刷新。"

    ShizukuStatus.UNAUTHORIZED ->
        "Shizuku 已运行，但还没有授权给旋镜。点「允许 Shizuku 权限」并在弹窗中确认。"

    ShizukuStatus.UNSUPPORTED ->
        "当前 Shizuku 版本过旧，需要 v11 或更高版本。请在 Shizuku 中升级。"

    ShizukuStatus.AUTHORIZED ->
        "已通过 Shizuku 连接。选择要锁定的显示方向。"
}

private fun openUrl(context: Context, url: String): Boolean = try {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
    true
} catch (_: Throwable) {
    false
}
