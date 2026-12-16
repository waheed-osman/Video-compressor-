package com.masar.organizer.core

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class VideoCompressionPreset(
    val targetHeight: Int,
    val videoBitrateBps: Int,
    val labelEn: String,
    val labelAr: String
) {
    BALANCED_720P(720, 1_800_000, "Balanced · 720p (1.8 Mbps)", "متوازن · 720p (1.8 ميجابت)"),
    COMPACT_480P(480, 850_000, "Compact · 480p (850 Kbps)", "مضغوط · 480p (850 كيلوبت)"),
    TINY_360P(360, 450_000, "Maximum Save · 360p (450 Kbps)", "أقصى توفير · 360p (450 كيلوبت)"),
    ORIGINAL_BITRATE(0, 1_400_000, "Same Resolution · Low Bitrate", "نفس الدقة · تقليل البت ريت")
}

data class VideoCompressionResult(
    val outputPath: String,
    val originalBytes: Long,
    val compressedBytes: Long,
    val savedPercent: Int,
    val durationMs: Long
)

object VideoCompressor {

    fun probeVideoSizeAndDuration(context: Context, uri: Uri): Pair<Long, Long> {
        var size = 0L
        if (uri.scheme == "file" && uri.path != null) {
            size = File(uri.path!!).length()
        } else {
            runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0) size = afd.length
                }
            }
        }
        var duration = 0L
        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        }
        runCatching { retriever.release() }
        return size to duration
    }

    fun resolveOutputFile(context: Context, inputName: String): File {
        val canWritePublic = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager())
        val baseMovies = if (canWritePublic) {
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "MasarCompressed")
        } else {
            File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "MasarCompressed")
        }
        baseMovies.mkdirs()
        val stem = inputName.substringBeforeLast('.').ifEmpty { "video" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(baseMovies, "${stem}_compressed_$stamp.mp4")
    }

    private fun registerInMediaStore(context: Context, file: File) {
        runCatching {
            MediaScannerConnection.scanFile(
                context,
                arrayOf(file.absolutePath),
                arrayOf("video/mp4"),
                null
            )
        }
    }

    @OptIn(UnstableApi::class)
    fun compress(
        context: Context,
        inputUri: Uri,
        inputName: String,
        preset: VideoCompressionPreset,
        removeAudio: Boolean,
        onProgress: (Int) -> Unit,
        onSuccess: (VideoCompressionResult) -> Unit,
        onError: (String) -> Unit
    ): () -> Unit {
        val mainHandler = Handler(Looper.getMainLooper())
        val outputFile = resolveOutputFile(context, inputName)
        val (origBytes, _) = probeVideoSizeAndDuration(context, inputUri)
        val startedAt = System.currentTimeMillis()
        var cancelled = false
        var activeTransformer: Transformer? = null

        mainHandler.post {
            if (cancelled) return@post

            val videoSettings = VideoEncoderSettings.Builder()
                .setBitrate(preset.videoBitrateBps)
                .build()

            val encoderFactory = DefaultEncoderFactory.Builder(context)
                .setRequestedVideoEncoderSettings(videoSettings)
                .setEnableFallback(true)
                .build()

            val transformer = Transformer.Builder(context)
                .setEncoderFactory(encoderFactory)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        if (cancelled) return
                        registerInMediaStore(context, outputFile)
                        val compressedBytes = outputFile.length()
                        val saved = if (origBytes > 0L) {
                            (((origBytes - compressedBytes).toDouble() / origBytes.toDouble()) * 100.0)
                                .toInt()
                                .coerceIn(0, 99)
                        } else 0
                        onProgress(100)
                        onSuccess(
                            VideoCompressionResult(
                                outputPath = outputFile.absolutePath,
                                originalBytes = origBytes,
                                compressedBytes = compressedBytes,
                                savedPercent = saved,
                                durationMs = System.currentTimeMillis() - startedAt
                            )
                        )
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        if (cancelled) return
                        outputFile.delete()
                        onError(exportException.localizedMessage ?: "Video compression failed")
                    }
                })
                .build()

            activeTransformer = transformer

            val videoEffects = if (preset.targetHeight > 0) {
                listOf(Presentation.createForHeight(preset.targetHeight))
            } else {
                emptyList()
            }

            val editedItemBuilder = EditedMediaItem.Builder(MediaItem.fromUri(inputUri))
                .setRemoveAudio(removeAudio)
                .setEffects(Effects(emptyList(), videoEffects))

            val composition = Composition.Builder(
                EditedMediaItemSequence(editedItemBuilder.build())
            ).build()

            transformer.start(composition, outputFile.absolutePath)

            val holder = ProgressHolder()
            val pollRunnable = object : Runnable {
                override fun run() {
                    if (cancelled) return
                    val state = transformer.getProgress(holder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress(holder.progress.coerceIn(0, 99))
                    }
                    if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                        mainHandler.postDelayed(this, 300)
                    }
                }
            }
            mainHandler.postDelayed(pollRunnable, 300)
        }

        return {
            cancelled = true
            mainHandler.post {
                runCatching { activeTransformer?.cancel() }
                outputFile.delete()
            }
        }
    }
}
