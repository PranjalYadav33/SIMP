package com.maxrave.simpmusic.extension

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import com.maxrave.domain.data.model.ui.ScreenSizeInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.awt.Robot
import kotlin.math.roundToInt

@Composable
actual fun getScreenSizeInfo(): ScreenSizeInfo {
    val density = LocalDensity.current
    val window = LocalWindowInfo.current
    return ScreenSizeInfo(
        hDP = with(density) {
            window.containerSize.height.toDp().value.roundToInt()
        },
        wDP = with(density) {
            window.containerSize.width.toDp().value.roundToInt()
        },
        hPX = window.containerSize.height,
        wPX = window.containerSize.width
    )
}

@Composable
actual fun KeepScreenOn() {
    val robot = remember {
        try {
            Robot()
        } catch (e: Exception) {
            null
        }
    }

    if (robot != null) {
        LaunchedEffect(robot) {
            while (isActive) {
                delay(30000) // 30 seconds
                try {
                    val location = java.awt.MouseInfo.getPointerInfo()?.location
                    if (location != null) {
                        // Move the mouse 1 pixel right and back to reset idle timer
                        robot.mouseMove(location.x + 1, location.y)
                        robot.mouseMove(location.x, location.y)
                    } else {
                        // If mouse info isn't available, simulate a harmless key press (e.g., empty shift)
                        robot.keyPress(java.awt.event.KeyEvent.VK_SHIFT)
                        robot.keyRelease(java.awt.event.KeyEvent.VK_SHIFT)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}

@Composable
actual fun rememberIsInPipMode(): Boolean {
    return false
}