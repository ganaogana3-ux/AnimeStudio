package com.animestudio.app

import android.content.ContentValues
import android.content.Context
import android.graphics.*
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

object VideoExporter {

    fun exportMp4(context: Context, frames: List<Bitmap>, fps: Int = 6): String? {
        if (frames.isEmpty()) return null
        val outW = 720
        val outH = 1280
        val tempFile = File(context.cacheDir, "animestudio_tmp.mp4")
        if (tempFile.exists()) tempFile.delete()

        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        var lastPts = -1L

        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outW, outH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, 2_500_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()
            val frameDurationUs = 1_000_000L / fps

            fun drain(endOfStream: Boolean) {
                val enc = encoder ?: return
                val mx = muxer ?: return
                if (endOfStream) enc.signalEndOfInputStream()
                while (true) {
                    val idx = enc.dequeueOutputBuffer(bufferInfo, 10_000)
                    if (idx == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (!endOfStream) break
                    } else if (idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        trackIndex = mx.addTrack(enc.outputFormat)
                        mx.start()
                        muxerStarted = true
                    } else if (idx >= 0) {
                        val data = enc.getOutputBuffer(idx)
                        if (data != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                            data.position(bufferInfo.offset)
                            data.limit(bufferInfo.offset + bufferInfo.size)
                            if (bufferInfo.presentationTimeUs <= lastPts) {
                                bufferInfo.presentationTimeUs = lastPts + frameDurationUs
                            }
                            lastPts = bufferInfo.presentationTimeUs
                            mx.writeSampleData(trackIndex, data, bufferInfo)
                        }
                        enc.releaseOutputBuffer(idx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }

            val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
            for (bmp in frames) {
                val c = surface.lockCanvas(null)
                c.drawColor(Color.WHITE)
                val s = minOf(outW.toFloat() / bmp.width, outH.toFloat() / bmp.height)
                val dw = bmp.width * s; val dh = bmp.height * s
                val left = (outW - dw) / 2f; val top = (outH - dh) / 2f
                c.drawBitmap(bmp, null, RectF(left, top, left + dw, top + dh), filterPaint)
                surface.unlockCanvasAndPost(c)
                drain(false)
                Thread.sleep(1000L / fps)
            }
            drain(true)
            surface.release()
        } catch (e: Exception) {
            return null
        } finally {
            try { encoder?.stop(); encoder?.release() } catch (_: Exception) {}
            try { if (muxerStarted) muxer?.stop(); muxer?.release() } catch (_: Exception) {}
        }

        return try {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, "AnimeStudio_${System.currentTimeMillis()}.mp4")
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/AnimeStudio")
                }
            }
            val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    tempFile.inputStream().use { inp -> inp.copyTo(out) }
                }
                tempFile.delete()
                "Movies/AnimeStudio"
            } else null
        } catch (e: Exception) {
            null
        }
    }
}
