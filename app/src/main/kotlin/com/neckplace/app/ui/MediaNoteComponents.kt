package com.neckplace.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.neckplace.core.network.MediaNotePolicy
import com.neckplace.core.ui.components.NeckplaceMetalCard
import com.neckplace.core.ui.theme.NeckplaceColors
import com.neckplace.core.ui.theme.NeckplaceThemeTokens
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun WaveformAudioPlayerCard(
    audioUrl: String,
    seed: String,
    modifier: Modifier = Modifier,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    val safeUrl = remember(audioUrl) { MediaNotePolicy.sanitizeStrictHttpsUrl(audioUrl) }
    val bars = remember(seed) { MediaNotePolicy.generateDeterministicWaveform(seed) }

    if (safeUrl == null) {
        NeckplaceMetalCard(modifier = modifier.fillMaxWidth()) {
            Text(
                text = "Geçersiz sesli not bağlantısı. Yalnızca güvenli https:// adresleri oynatılabilir.",
                style = MaterialTheme.typography.bodySmall,
                color = NeckplaceColors.ErrorCrimson,
            )
        }
        return
    }

    val context = LocalContext.current
    val exoPlayer = remember(safeUrl) {
        ExoPlayer.Builder(context.applicationContext).build()
    }
    var isPlaying by remember(safeUrl) { mutableStateOf(false) }
    var isBuffering by remember(safeUrl) { mutableStateOf(false) }
    var positionMs by remember(safeUrl) { mutableLongStateOf(0L) }
    var durationMs by remember(safeUrl) { mutableLongStateOf(0L) }
    var playbackError by remember(safeUrl) { mutableStateOf<String?>(null) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                val total = exoPlayer.duration
                if (total > 0L) {
                    durationMs = total
                }
                if (playbackState == Player.STATE_ENDED) {
                    exoPlayer.seekTo(0L)
                    exoPlayer.playWhenReady = false
                    positionMs = 0L
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                isPlaying = false
                playbackError = "Ses dosyası yüklenemedi. Bağlantıyı veya internetini kontrol et."
            }
        }
        exoPlayer.addListener(listener)
        exoPlayer.setMediaItem(MediaItem.fromUri(safeUrl))
        exoPlayer.prepare()
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(isPlaying, exoPlayer) {
        while (isPlaying) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val total = exoPlayer.duration
            if (total > 0L) durationMs = total
            delay(100L)
        }
    }

    val progress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val activeBarColor = MaterialTheme.colorScheme.primary
    val inactiveBarColor = extended.hairline

    NeckplaceMetalCard(
        modifier = modifier.fillMaxWidth(),
        accentBorder = true,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "SESLİ NOT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${MediaNotePolicy.formatDurationMs(positionMs)} / ${MediaNotePolicy.formatDurationMs(durationMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .semantics {
                        contentDescription = if (isPlaying) "Sesli notu duraklat" else "Sesli notu oynat"
                    }
                    .clickable {
                        playbackError = null
                        if (exoPlayer.playbackState == Player.STATE_IDLE) {
                            exoPlayer.setMediaItem(MediaItem.fromUri(safeUrl))
                            exoPlayer.prepare()
                        }
                        if (exoPlayer.isPlaying) {
                            exoPlayer.pause()
                        } else {
                            exoPlayer.play()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = NeckplaceColors.ObsidianBackground,
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = NeckplaceColors.ObsidianBackground,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .pointerInput(durationMs, exoPlayer) {
                        detectTapGestures { offset ->
                            if (durationMs > 0L && size.width > 0) {
                                val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val targetMs = (fraction * durationMs).toLong()
                                exoPlayer.seekTo(targetMs)
                                positionMs = targetMs
                            }
                        }
                    },
            ) {
                val count = bars.size
                if (count == 0) return@Canvas
                val step = size.width / count.toFloat()
                val barWidth = (step * 0.56f).coerceAtLeast(2f)
                val centerY = size.height / 2f
                val maxBarHeight = size.height * 0.88f
                val activeCount = (progress * count).toInt()
                bars.forEachIndexed { index, amplitude ->
                    val barHeight = (maxBarHeight * amplitude).coerceAtLeast(6f)
                    val x = index * step + (step - barWidth) / 2f
                    val y = centerY - barHeight / 2f
                    drawRoundRect(
                        color = if (index < activeCount || (isPlaying && index == activeCount)) {
                            activeBarColor
                        } else {
                            inactiveBarColor
                        },
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                    )
                }
            }
        }

        playbackError?.let { err ->
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = NeckplaceColors.ErrorCrimson,
            )
        }
    }
}

@Composable
fun PhotoNotePreviewCard(
    imageUrl: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val extended = NeckplaceThemeTokens.extendedColors
    val safeUrl = remember(imageUrl) { MediaNotePolicy.sanitizeStrictHttpsUrl(imageUrl) }

    var bitmap by remember(safeUrl) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(safeUrl) { mutableStateOf(safeUrl != null) }
    var errorMessage by remember(safeUrl) {
        mutableStateOf(
            if (safeUrl == null) "Geçersiz fotoğraf bağlantısı. Yalnızca güvenli https:// adresleri desteklenir." else null,
        )
    }

    LaunchedEffect(safeUrl) {
        val target = safeUrl ?: return@LaunchedEffect
        isLoading = true
        errorMessage = null
        bitmap = null
        val loaded = try {
            downloadDownsampledBitmap(target)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
        if (loaded != null) {
            bitmap = loaded
        } else {
            errorMessage = "Fotoğraf yüklenemedi. HTTPS bağlantısını veya internetini kontrol et."
        }
        isLoading = false
    }

    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clip(shape)
            .background(NeckplaceColors.ObsidianSurfaceElevated)
            .border(1.dp, extended.hairline, shape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            bitmap != null -> {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = contentDescription ?: "Fotoğraf notu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BrokenImage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage ?: "Fotoğraf görüntülenemedi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private suspend fun downloadDownsampledBitmap(initialUrl: String): Bitmap? =
    withContext(Dispatchers.IO) {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects <= MediaNotePolicy.MAX_REDIRECT_HOPS) {
            val safeCurrent = MediaNotePolicy.sanitizeStrictHttpsUrl(currentUrl) ?: return@withContext null
            val connection = (URL(safeCurrent).openConnection() as? HttpURLConnection)
                ?: return@withContext null
            try {
                connection.connectTimeout = MediaNotePolicy.NETWORK_TIMEOUT_MS
                connection.readTimeout = MediaNotePolicy.NETWORK_TIMEOUT_MS
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("Accept", "image/*")

                val code = connection.responseCode
                if (code in 301..308 && code != 304 && code != 305) {
                    val location = connection.getHeaderField("Location") ?: return@withContext null
                    currentUrl = URL(URL(safeCurrent), location).toString()
                    redirects++
                    continue
                }
                if (code !in 200..299) return@withContext null

                val contentType = connection.contentType?.lowercase()
                if (contentType != null && !contentType.startsWith("image/") && !contentType.startsWith("application/octet-stream")) {
                    return@withContext null
                }

                val declaredLength = connection.contentLengthLong
                if (declaredLength > MediaNotePolicy.MAX_IMAGE_BYTES) return@withContext null

                val bytes = connection.inputStream.use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > MediaNotePolicy.MAX_IMAGE_BYTES) return@withContext null
                        output.write(buffer, 0, read)
                    }
                    output.toByteArray()
                }
                if (bytes.isEmpty()) return@withContext null

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = MediaNotePolicy.calculateDownsampleSize(
                        width = bounds.outWidth,
                        height = bounds.outHeight,
                        maxDimPx = MediaNotePolicy.MAX_IMAGE_DIMENSION_PX,
                    )
                }
                return@withContext BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
            } finally {
                connection.disconnect()
            }
        }
        null
    }
