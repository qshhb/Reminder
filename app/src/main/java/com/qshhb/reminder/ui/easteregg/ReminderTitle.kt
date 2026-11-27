package com.qshhb.reminder.ui.easteregg

import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.qshhb.reminder.R

private const val REQUIRED_TAPS = 10
private const val MAX_TAP_INTERVAL_MS = 1_500L

/** 三个分类共用的标题；只在同一页面连续点击时累计，不持久化解锁状态。 */
@Composable
internal fun ReminderTitle(
    pageKey: Int,
    enabled: Boolean,
    onOpenMessage: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var tapCount by remember(pageKey, enabled) { mutableIntStateOf(0) }
    var lastTapTime by remember(pageKey, enabled) { mutableLongStateOf(0L) }

    // 导航转场期间主页可能仍在组合中，离开前台时也要清除未完成的点击。
    DisposableEffect(lifecycleOwner, pageKey, enabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                tapCount = 0
                lastTapTime = 0L
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = {
                    if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.RESUMED) {
                        val now = SystemClock.elapsedRealtime()
                        tapCount = if (tapCount > 0 && now - lastTapTime <= MAX_TAP_INTERVAL_MS) {
                            tapCount + 1
                        } else {
                            1
                        }
                        lastTapTime = now
                        if (tapCount >= REQUIRED_TAPS) {
                            tapCount = 0
                            lastTapTime = 0L
                            onOpenMessage()
                        }
                    }
                }
            )
    ) {
        Icon(
            painter = painterResource(id = R.drawable.reminder),
            contentDescription = "Reminder",
            modifier = Modifier.height(28.dp),
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}
