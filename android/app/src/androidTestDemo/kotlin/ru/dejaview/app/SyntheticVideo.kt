package ru.dejaview.app

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.SystemClock
import java.io.FileDescriptor

private const val FRAME_SIZE = 64
private const val FRAME_RATE = 6
private const val FRAME_COUNT = 3
private const val DEQUEUE_TIMEOUT_US = 10_000L

internal fun generateSyntheticVideo(destination: FileDescriptor) {
    val format =
        MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, FRAME_SIZE, FRAME_SIZE).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, 64_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, FRAME_RATE)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
    val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
    try {
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        encoder.start()
        val muxer = MediaMuxer(destination, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            encodeFrames(encoder, muxer)
        } finally {
            muxer.release()
        }
    } finally {
        encoder.release()
    }
}

private fun encodeFrames(
    encoder: MediaCodec,
    muxer: MediaMuxer,
) {
    var frame = 0
    var track = -1
    val info = MediaCodec.BufferInfo()
    val deadline = SystemClock.elapsedRealtime() + 10_000
    while (SystemClock.elapsedRealtime() < deadline) {
        if (frame <= FRAME_COUNT) {
            val input = encoder.dequeueInputBuffer(DEQUEUE_TIMEOUT_US)
            if (input >= 0) {
                queueBlackFrame(encoder, input, frame)
                frame++
            }
        }
        val output = encoder.dequeueOutputBuffer(info, DEQUEUE_TIMEOUT_US)
        when {
            output == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                track = muxer.addTrack(encoder.outputFormat)
                muxer.start()
            }
            output >= 0 -> {
                if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                    muxer.writeSampleData(track, checkNotNull(encoder.getOutputBuffer(output)), info)
                }
                encoder.releaseOutputBuffer(output, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                    muxer.stop()
                    return
                }
            }
        }
    }
    error("Encoder did not finish the synthetic video")
}

private fun queueBlackFrame(
    encoder: MediaCodec,
    input: Int,
    frame: Int,
) {
    val timestamp = frame * 1_000_000L / FRAME_RATE
    if (frame == FRAME_COUNT) {
        encoder.queueInputBuffer(input, 0, 0, timestamp, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
        return
    }
    checkNotNull(encoder.getInputImage(input)).planes.forEachIndexed { index, plane ->
        val sample: Byte = if (index == 0) 16 else 128.toByte()
        val buffer = plane.buffer
        while (buffer.hasRemaining()) buffer.put(sample)
    }
    encoder.queueInputBuffer(input, 0, FRAME_SIZE * FRAME_SIZE * 3 / 2, timestamp, 0)
}
