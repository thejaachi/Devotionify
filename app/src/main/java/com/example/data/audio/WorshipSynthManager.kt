package com.example.data.audio

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.sin

class WorshipSynthManager {
    private val TAG = "WorshipSynthManager"
    private val SAMPLE_RATE = 22050
    private val BUFFER_SIZE = AudioTrack.getMinBufferSize(
        SAMPLE_RATE,
        AudioFormat.CHANNEL_OUT_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    ) * 2

    private var audioTrack: AudioTrack? = null
    private var synthJob: Job? = null
    private val synthScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _currentTheme = MutableStateFlow("Peace")
    val currentTheme: StateFlow<String> = _currentTheme

    // Safe multi-thread access volume state (0.0f to 1.0f)
    @Volatile
    private var masterVolume = 0.5f

    // Standard major scale chord steps representing slow ambient worship
    private val chordsMap = mapOf(
        "Peace" to doubleArrayOf(130.81, 196.00, 329.63, 493.88),       // C Maj 9 notes (C3, G3, E4, B4)
        "Gratitude" to doubleArrayOf(98.00, 146.83, 246.94, 369.99),     // G Maj 9 notes (G2, D3, B3, F#4)
        "Strength" to doubleArrayOf(110.00, 164.81, 261.63, 392.00),    // A Min 9 notes (A2, E3, C4, G4)
        "Wisdom" to doubleArrayOf(87.31, 130.81, 220.00, 329.63)         // F Maj 9 notes (F2, C3, A3, E4)
    )

    // Smooth gliding frequencies
    private var currentFreqs = doubleArrayOf(130.81, 196.00, 329.63, 493.88)
    private var targetFreqs = doubleArrayOf(130.81, 196.00, 329.63, 493.88)

    fun setVolume(volume: Float) {
        masterVolume = volume.coerceIn(0.0f, 1.0f)
        try {
            audioTrack?.setVolume(masterVolume)
        } catch (e: Exception) {
            Log.e(TAG, "Failed setVolume: ${e.message}")
        }
    }

    fun getVolume(): Float = masterVolume

    fun changeTheme(themeName: String) {
        _currentTheme.value = themeName
        chordsMap[themeName]?.let { target ->
            targetFreqs = target
        }
    }

    fun start() {
        if (_isPlaying.value) return
        _isPlaying.value = true

        try {
            audioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                BUFFER_SIZE,
                AudioTrack.MODE_STREAM
            )
            audioTrack?.setVolume(masterVolume)
            audioTrack?.play()
        } catch (e: Exception) {
            Log.e(TAG, "AudioTrack init failed: ${e.message}")
            _isPlaying.value = false
            return
        }

        synthJob = synthScope.launch {
            audioLoop()
        }
    }

    fun stop() {
        if (!_isPlaying.value) return
        _isPlaying.value = false
        synthJob?.cancel()
        synthJob = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            Log.e(TAG, "AudioTrack release clean error: ${e.message}")
        } finally {
            audioTrack = null
        }
    }

    private suspend fun audioLoop() {
        try {
            val buffer = ShortArray(1024)
            var phase = DoubleArray(4) { 0.0 }
            var envelopePhase = 0.0
            val glideFactor = 0.001 // Very slow note glide speed for lush transitions

            val sampleDurationMs = (1024.0 / SAMPLE_RATE * 1000.0).toLong() // Approx 46ms
            var lastWriteTime = System.currentTimeMillis()

            while (kotlin.coroutines.coroutineContext[Job]?.isActive == true && _isPlaying.value) {
                for (i in buffer.indices) {
                    // Glow glide notes towards target chords
                    for (f in 0..3) {
                        currentFreqs[f] += (targetFreqs[f] - currentFreqs[f]) * glideFactor
                    }

                    // Meditative slow LFO volume breathing sweep (oscillates volume envelope slowly)
                    envelopePhase += 2.0 * Math.PI / (SAMPLE_RATE * 8.0) // 8 second cycle
                    if (envelopePhase > 2.0 * Math.PI) envelopePhase -= 2.0 * Math.PI
                    val lfoEnvelope = 0.6 + 0.4 * sin(envelopePhase) // alternate volume gently between 20% and 100%

                    var mixedSample = 0.0

                    // Generate rich additive wave chords (combined Sine waves + subtle, warmer Triangle wave layers)
                    for (wave in 0..3) {
                        val freq = currentFreqs[wave]

                        // Increment sample phase
                        phase[wave] += 2.0 * Math.PI * freq / SAMPLE_RATE
                        if (phase[wave] > 2.0 * Math.PI) phase[wave] -= 2.0 * Math.PI

                        // Sine contribution
                        val sineVal = sin(phase[wave])
                        
                        // Triangle wave contribution for rich, acoustic instrument warmth
                        val normalizedPhase = phase[wave] / (2.0 * Math.PI)
                        val triVal = if (normalizedPhase < 0.5) {
                            4.0 * normalizedPhase - 1.0
                        } else {
                            3.0 - 4.0 * normalizedPhase
                        }

                        // Blending sine and triangle waves
                        mixedSample += (sineVal * 0.7 + triVal * 0.3) * 0.25
                    }

                    // Apply LFO volume sweep
                    mixedSample *= lfoEnvelope

                    // Scale to 16-bit PCM integer range
                    val finalSample = (mixedSample * 32767.0).toInt().coerceIn(-32768, 32767)
                    buffer[i] = finalSample.toShort()
                }

                // Write buffers to active track with extra state protection checks
                val track = audioTrack
                if (track != null) {
                    try {
                        if (track.state == AudioTrack.STATE_INITIALIZED && track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            track.write(buffer, 0, buffer.size)

                            // Real-time pacing check for headless environments where AudioTrack is non-blocking
                            val elapsed = System.currentTimeMillis() - lastWriteTime
                            val sleepTime = sampleDurationMs - elapsed
                            if (sleepTime > 0) {
                                delay(sleepTime)
                            }
                            lastWriteTime = System.currentTimeMillis()
                        } else {
                            delay(100) // Don't tight-spin if track is initialized but not playing yet
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "AudioTrack interaction exception: ${e.message}")
                        break
                    }
                } else {
                    delay(100) // Don't spin-wait if track is null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Uncaught synth audio loop error: ${e.message}")
        }
    }

    fun release() {
        stop()
        synthScope.cancel()
    }
}
