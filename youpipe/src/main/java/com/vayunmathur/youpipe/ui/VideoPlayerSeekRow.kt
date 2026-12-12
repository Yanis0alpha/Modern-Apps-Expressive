package com.vayunmathur.youpipe.ui

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.vayunmathur.library.ui.IconButton
import com.vayunmathur.library.ui.IconFullscreen
import com.vayunmathur.library.ui.IconFullscreenExit
import com.vayunmathur.library.ui.IconLock
import com.vayunmathur.youpipe.network.SponsorSegment

/**
 * The seek row pinned to the bottom of the controls overlay: the progress bar in its frame, the
 * two clocks beside it, and the lock/fullscreen buttons.
 *
 * When [useNotificationStyle] is set (Settings > Player), the bar is swapped for
 * [VideoPlayerNotificationProgressBar]: a slim notification-style two-state bar with tap-to-seek.
 */
@Composable
internal fun VideoPlayerSeekRow(
    currentPosition: Long,
    bufferedPosition: Long,
    duration: Long,
    isPlaying: Boolean,
    useNotificationStyle: Boolean,
    sponsorSegments: List<SponsorSegment>,
    onSeekChange: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    onSeekTo: (Long) -> Unit,
    isFullscreen: Boolean,
    onLock: () -> Unit,
    onFullscreenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (useNotificationStyle) {
            Box(Modifier.weight(1f)) {
                VideoPlayerNotificationProgressBar(
                    currentPosition = currentPosition,
                    bufferedPosition = bufferedPosition,
                    duration = duration,
                    isPlaying = isPlaying,
                    sponsorSegments = sponsorSegments,
                    onSeekTo = onSeekTo,
                )
            }
        } else {
            VideoProgressBar(
                currentPosition = currentPosition,
                bufferedPosition = bufferedPosition,
                duration = duration,
                isPlaying = isPlaying,
                sponsorSegments = sponsorSegments,
                onSeekChange = onSeekChange,
                onSeekFinished = onSeekFinished,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.width(6.dp))
        PlaybackClock(
            elapsed = DateUtils.formatElapsedTime(currentPosition / 1000),
            total = DateUtils.formatElapsedTime(duration / 1000),
        )
        Spacer(Modifier.padding(2.dp))
        if (isFullscreen) {
            IconButton(onClick = onLock) {
                IconLock(tint = Color.White)
            }
        }
        IconButton({ onFullscreenChange(!isFullscreen) }) {
            if (isFullscreen) IconFullscreenExit() else IconFullscreen()
        }
    }
}
