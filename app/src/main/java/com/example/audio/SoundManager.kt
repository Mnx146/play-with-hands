package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

object SoundManager {
    private val coroutineScope = CoroutineScope(Dispatchers.Default)

    fun playTone(frequencies: List<Float>, durationMs: Long, waveType: WaveType = WaveType.SINE) {
        coroutineScope.launch {
            try {
                val sampleRate = 44100
                val totalSamples = (sampleRate * (durationMs / 1000.0)).toInt()
                if (totalSamples <= 0) return@launch
                val buffer = FloatArray(totalSamples)
                
                val numTones = frequencies.size
                val samplesPerTone = totalSamples / numTones
                
                for (i in 0 until totalSamples) {
                    val toneIndex = (i / samplesPerTone).coerceAtMost(numTones - 1)
                    val freq = frequencies[toneIndex]
                    
                    if (freq <= 0f) {
                        buffer[i] = 0f
                        continue
                    }
                    
                    val t = i.toDouble() / sampleRate
                    
                    val value = when (waveType) {
                        WaveType.SINE -> sin(2.0 * Math.PI * freq * t)
                        WaveType.SQUARE -> if (sin(2.0 * Math.PI * freq * t) >= 0) 0.15 else -0.15
                        WaveType.TRIANGLE -> {
                            val angle = 2.0 * Math.PI * freq * t
                            val norm = (angle % (2.0 * Math.PI)) / (2.0 * Math.PI)
                            (if (norm < 0.5) (norm * 4.0 - 1.0) else (3.0 - norm * 4.0)) * 0.25
                        }
                    }
                    
                    // Smooth transitions at the start and end of each tone to prevent audio pops
                    val sampleInTone = i % samplesPerTone
                    val fadeOutSamples = (samplesPerTone * 0.15).toInt().coerceAtLeast(1)
                    val fadeInSamples = (samplesPerTone * 0.05).toInt().coerceAtLeast(1)
                    
                    var envelope = 1.0
                    if (sampleInTone < fadeInSamples) {
                        envelope = sampleInTone.toDouble() / fadeInSamples
                    } else if (sampleInTone > samplesPerTone - fadeOutSamples) {
                        val remaining = samplesPerTone - sampleInTone
                        envelope = remaining.toDouble() / fadeOutSamples
                    }
                    
                    buffer[i] = (value * envelope).toFloat()
                }

                val audioTrack = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(buffer.size * 4)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                } else {
                    @Suppress("DEPRECATION")
                    AudioTrack(
                        AudioManager.STREAM_MUSIC,
                        sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_FLOAT,
                        buffer.size * 4,
                        AudioTrack.MODE_STATIC
                    )
                }

                audioTrack.write(buffer, 0, buffer.size, AudioTrack.WRITE_BLOCKING)
                audioTrack.play()
                delay(durationMs + 50)
                audioTrack.stop()
                audioTrack.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun playWin() {
        // Energetic retro major chord arpeggio (C5 -> E5 -> G5 -> C6)
        playTone(listOf(523.25f, 659.25f, 783.99f, 1046.50f), 450, WaveType.TRIANGLE)
    }

    fun playLose() {
        // Dramatic sad descending buzz
        playTone(listOf(392.00f, 311.13f, 261.63f, 196.00f), 550, WaveType.SQUARE)
    }

    fun playDraw() {
        // Soft double-pulse neutral tone
        playTone(listOf(440.00f, 0f, 440.00f), 300, WaveType.SINE)
    }

    fun playClick() {
        // Snappy selection tick
        playTone(listOf(880.00f), 50, WaveType.SINE)
    }

    fun playTick() {
        // Quick subtle countdown tone
        playTone(listOf(660.00f), 60, WaveType.TRIANGLE)
    }
}

enum class WaveType {
    SINE, SQUARE, TRIANGLE
}
