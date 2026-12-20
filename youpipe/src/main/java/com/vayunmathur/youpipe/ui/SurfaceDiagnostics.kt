package com.vayunmathur.youpipe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import kotlinx.coroutines.delay

/**
 * What the session thinks it is doing with the picture, in one line, on the picture.
 *
 * A black screen with the sound going has three possible causes that look identical from the sofa:
 * the player has no video track selected, its video track is disabled (picture-in-picture, or the
 * task was removed while it played), or it has a track and never drew a frame. This prints which
 * one, and only exists in a `dev` build - [com.vayunmathur.youpipe.BuildConfig.DEV_BUILD] - because
 * a shipped APK should not carry the plumbing of its own diagnosis.
 *
 *   size  the video size the player reports, 0x0 when it has not been told one
 *   v     how many video track groups the media has
 *   sel   whether one of them is selected
 *   sup   whether the device can decode any of them
 *   dis   whether the video track type is switched off
 *   st    playback state: 1 IDLE, 2 BUFFERING, 3 READY, 4 ENDED
 *   err   the playback error code, only when there is one
 */
@Composable
internal fun SurfaceDiagnostics(player: Player, modifier: Modifier = Modifier, note: String = "") {
    var report by remember { mutableStateOf("…") }
    LaunchedEffect(player) {
        while (true) {
            val size = player.videoSize
            val video = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }
            val error = player.playerError?.errorCode ?: 0
            report = buildString {
                append("${size.width}x${size.height}")
                append(" v=${video.size}")
                append(" sel=${video.any { it.isSelected }}")
                append(" sup=${video.any { it.isSupported }}")
                append(" dis=${C.TRACK_TYPE_VIDEO in player.trackSelectionParameters.disabledTrackTypes}")
                append(" st=${player.playbackState}")
                if (error != 0) append(" err=$error")
                // The stream the page asked for, and the tail of the item's own uri: an item built
                // from an audio-only format is the one cause of a black picture that no amount of
                // surface handling can fix.
                if (note.isNotEmpty()) append(" | $note")
                val uri = player.currentMediaItem?.localConfiguration?.uri?.toString()?.takeLast(24)
                if (uri != null) append(" u=$uri")
            }
            delay(400)
        }
    }
    Text(
        text = report,
        color = Color.White,
        fontSize = 9.sp,
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(horizontal = 6.dp, vertical = 3.dp),
    )
}
