package com.studio.cadence.ui.focus

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.studio.cadence.data.local.entity.AmbientSoundscape
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline procedural ambient audio generator using Android AudioTrack.
 * Generates smooth real-time PCM streams for Brown/Pink/White Noise, Rain,
 * Ocean Waves, Forest Wind, Fireplace, and 60 BPM Metronome Tick.
 */
@Singleton
class AmbientSoundEngine @Inject constructor() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null
    private var activeSoundscape: AmbientSoundscape = AmbientSoundscape.NONE
    private var isPlayingInternal: Boolean = false

    fun syncPlayback(soundscape: AmbientSoundscape, shouldPlay: Boolean) {
        if (!shouldPlay || soundscape == AmbientSoundscape.NONE) {
            stop()
            return
        }
        if (isPlayingInternal && activeSoundscape == soundscape) return
        start(soundscape)
    }

    fun start(soundscape: AmbientSoundscape) {
        stop()
        if (soundscape == AmbientSoundscape.NONE) return
        activeSoundscape = soundscape
        isPlayingInternal = true

        playbackJob = scope.launch {
            val sampleRate = 22_050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(2048)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            val buffer = ShortArray(1024)
            var lastBrown = 0.0
            var b0 = 0.0
            var b1 = 0.0
            var b2 = 0.0
            var b3 = 0.0
            var b4 = 0.0
            var b5 = 0.0
            var b6 = 0.0
            var lpState = 0.0
            var sampleCounter = 0L
            val rng = Random(System.nanoTime())

            try {
                track.play()
                while (isActive) {
                    for (i in buffer.indices) {
                        val white = rng.nextDouble(-1.0, 1.0)
                        val t = sampleCounter.toDouble() / sampleRate.toDouble()

                        val sample: Double = when (soundscape) {
                            AmbientSoundscape.WHITE_NOISE -> white * 0.22

                            AmbientSoundscape.BROWN_NOISE -> {
                                lastBrown = (lastBrown + 0.025 * white) / 1.025
                                (lastBrown * 2.4).coerceIn(-0.85, 0.85)
                            }

                            AmbientSoundscape.PINK_NOISE -> {
                                b0 = 0.99886 * b0 + white * 0.0555179
                                b1 = 0.99332 * b1 + white * 0.0750759
                                b2 = 0.96900 * b2 + white * 0.1538520
                                b3 = 0.86650 * b3 + white * 0.3104856
                                b4 = 0.55000 * b4 + white * 0.5329522
                                b5 = -0.7616 * b5 - white * 0.0168980
                                val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.08
                                b6 = white * 0.115926
                                pink.coerceIn(-0.85, 0.85)
                            }

                            AmbientSoundscape.RAIN -> {
                                // Filtered noise + subtle random raindrop impulses
                                lpState += 0.22 * (white - lpState)
                                val drop = if (rng.nextDouble() < 0.0018) rng.nextDouble(-0.55, 0.55) else 0.0
                                ((lpState * 0.42) + drop).coerceIn(-0.85, 0.85)
                            }

                            AmbientSoundscape.OCEAN_WAVES -> {
                                // Slow 0.11 Hz ocean swell envelope over deep brown/pink bed
                                lastBrown = (lastBrown + 0.03 * white) / 1.03
                                val swell = 0.35 + 0.65 * (0.5 + 0.5 * sin(2.0 * PI * 0.11 * t))
                                (lastBrown * 2.5 * swell).coerceIn(-0.85, 0.85)
                            }

                            AmbientSoundscape.FOREST_WIND -> {
                                // Slowly sweeping low-pass breeze modulation
                                val cutoff = 0.04 + 0.08 * (0.5 + 0.5 * sin(2.0 * PI * 0.18 * t))
                                lpState += cutoff * (white - lpState)
                                (lpState * 1.4).coerceIn(-0.85, 0.85)
                            }

                            AmbientSoundscape.FIREPLACE -> {
                                // Warm low rumble + occasional sharp wood crackle pops
                                lastBrown = (lastBrown + 0.02 * white) / 1.02
                                val crackle = if (rng.nextDouble() < 0.0007) rng.nextDouble(-0.9, 0.9) else 0.0
                                ((lastBrown * 1.9) + crackle * 0.65).coerceIn(-0.9, 0.9)
                            }

                            AmbientSoundscape.METRONOME -> {
                                // Crisp 60 BPM click (18ms damped 1kHz sine pulse each second)
                                val posInSec = (sampleCounter % sampleRate).toInt()
                                val pulseLen = (sampleRate * 0.018).toInt()
                                if (posInSec < pulseLen) {
                                    val env = 1.0 - (posInSec.toDouble() / pulseLen.toDouble())
                                    val isAccent = ((sampleCounter / sampleRate) % 4L) == 0L
                                    val freq = if (isAccent) 1280.0 else 920.0
                                    sin(2.0 * PI * freq * posInSec / sampleRate) * env * 0.55
                                } else {
                                    0.0
                                }
                            }

                            AmbientSoundscape.NONE -> 0.0
                        }

                        buffer[i] = (sample * Short.MAX_VALUE * 0.65).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                        sampleCounter += 1L
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } catch (_: Throwable) {
                // Gracefully release on cancellation or audio focus loss
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.stop()
                    track.release()
                }
            }
        }
    }

    fun stop() {
        isPlayingInternal = false
        activeSoundscape = AmbientSoundscape.NONE
        playbackJob?.cancel()
        playbackJob = null
    }
}
