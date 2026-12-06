package com.example.hardware

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.StereoChannel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Pure 440 Hz stereo 16-bit PCM sine wave generator using native AudioTrack.
 * Safely isolates Left, Right, or Both stereo channels and releases resources cleanly on stop/dispose.
 */
class StereoAudioEngine(
    private val frequencyHz: Double = 440.0,
    private val sampleRateHz: Int = 44_100
) {
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var playbackJob: Job? = null

    @Volatile
    private var activeChannel: StereoChannel = StereoChannel.OFF

    fun play(channel: StereoChannel) {
        if (channel == StereoChannel.OFF) {
            stop()
            return
        }
        activeChannel = channel
        if (playbackJob?.isActive == true) {
            // Seamlessly switch stereo channel routing while streaming
            return
        }

        playbackJob = engineScope.launch {
            val minBufferBytes = AudioTrack.getMinBufferSize(
                sampleRateHz,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val audioTrack = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRateHz)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufferBytes * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            try {
                audioTrack.play()
                val framesPerChunk = 1024
                val buffer = ShortArray(framesPerChunk * 2)
                var phase = 0.0
                val phaseIncrement = 2.0 * PI * frequencyHz / sampleRateHz
                val maxAmplitude = 0.35 * Short.MAX_VALUE // Pleasant, distortion-free test level
                var leftGain = 0.0
                var rightGain = 0.0
                val gainSmoothing = 0.015

                while (isActive && activeChannel != StereoChannel.OFF) {
                    val targetLeft = if (activeChannel == StereoChannel.LEFT || activeChannel == StereoChannel.BOTH) 1.0 else 0.0
                    val targetRight = if (activeChannel == StereoChannel.RIGHT || activeChannel == StereoChannel.BOTH) 1.0 else 0.0

                    for (i in 0 until framesPerChunk) {
                        leftGain += (targetLeft - leftGain) * gainSmoothing
                        rightGain += (targetRight - rightGain) * gainSmoothing

                        val sampleValue = sin(phase) * maxAmplitude
                        phase += phaseIncrement
                        if (phase >= 2.0 * PI) phase -= 2.0 * PI

                        buffer[i * 2] = (sampleValue * leftGain).toInt().toShort()
                        buffer[i * 2 + 1] = (sampleValue * rightGain).toInt().toShort()
                    }

                    val written = audioTrack.write(buffer, 0, buffer.size, AudioTrack.WRITE_BLOCKING)
                    if (written < 0) break
                }
            } catch (_: Exception) {
                // Gracefully exit on audio focus/hardware interruption
            } finally {
                runCatching {
                    if (audioTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        audioTrack.pause()
                        audioTrack.flush()
                        audioTrack.stop()
                    }
                    audioTrack.release()
                }
            }
        }
    }

    fun stop() {
        activeChannel = StereoChannel.OFF
        playbackJob?.cancel()
        playbackJob = null
    }

    fun release() {
        stop()
        engineScope.cancel()
    }
}
