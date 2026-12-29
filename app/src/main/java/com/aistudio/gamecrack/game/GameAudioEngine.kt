package com.aistudio.gamecrack.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Mesin audio prosedural ringan berbasis PCM 16-bit tanpa file MP3/WAV eksternal:
 * - Aliran sungai (dinamis sesuai jarak ke sungai)
 * - Kicau burung (dinamis di desa/luar ruangan)
 * - Deru mesin mobil & knalpot motor (pitch berubah sesuai kecepatan)
 * - Suara rintik hujan
 * - Efek SFX: lompat, klakson mobil/motor, pasang objek, koin, portal
 */
class GameAudioEngine(
    private val setup: CityFictorSetup
) {
    private val sampleRate = 22_050
    private val chunkFrames = 1_024
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var loopJob: Job? = null
    private var audioTrack: AudioTrack? = null

    @Volatile
    var isEnabled: Boolean = true

    @Volatile
    var isAppResumed: Boolean = true

    private sealed class SfxEvent {
        data object Jump : SfxEvent()
        data class Horn(val isBike: Boolean) : SfxEvent()
        data object Build : SfxEvent()
        data object Coin : SfxEvent()
        data object Portal : SfxEvent()
    }

    private val sfxQueue = ConcurrentLinkedQueue<SfxEvent>()

    fun start() {
        if (loopJob?.isActive == true) return
        loopJob = scope.launch {
            val minBuf = runCatching {
                AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
            }.getOrDefault(chunkFrames * 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(maxOf(minBuf, chunkFrames * 4))
                    .build()
            }.getOrNull() ?: return@launch

            audioTrack = track
            runCatching { track.play() }

            val pcm = ShortArray(chunkFrames)
            var enginePhase = 0.0
            var riverLp = 0.0
            var rainLp = 0.0
            var chirpSamplesLeft = 0
            var chirpFreqStart = 2100.0
            var chirpFreqEnd = 3100.0
            var chirpProgress = 0
            var chirpTotal = 1
            var chirpCooldown = sampleRate * 2

            // Active one-shot SFX envelope state
            var activeSfx: SfxEvent? = null
            var sfxSamplesLeft = 0
            var sfxTotal = 1
            var sfxPhase = 0.0

            val twoPi = 2.0 * PI

            while (isActive) {
                if (!isEnabled || !isAppResumed) {
                    delay(120L)
                    continue
                }

                val isExterior = setup.sceneMode == SceneMode.EXTERIOR
                val distRiver = abs(setup.playerX)
                val riverVol = if (isExterior) {
                    (1f - (distRiver / 15f)).coerceIn(0.06f, 0.42f)
                } else 0.02f

                val rainVol = if (isExterior && setup.weather == WeatherPreset.RAIN) 0.24f else 0f
                val mode = setup.activeVehicleMode
                val speedAbs = abs(setup.activeVehicleSpeed())
                val isGreenOrVillage = setup.playerX < -1.5f || setup.worldConfig.mergeMode == MapMergeMode.GREEN_VILLAGE

                for (i in 0 until chunkFrames) {
                    // Pull next SFX if idle
                    if (sfxSamplesLeft <= 0) {
                        val next = sfxQueue.poll()
                        if (next != null) {
                            activeSfx = next
                            sfxTotal = when (next) {
                                is SfxEvent.Jump -> (sampleRate * 0.16).toInt()
                                is SfxEvent.Horn -> (sampleRate * 0.28).toInt()
                                is SfxEvent.Build -> (sampleRate * 0.11).toInt()
                                is SfxEvent.Coin -> (sampleRate * 0.24).toInt()
                                is SfxEvent.Portal -> (sampleRate * 0.34).toInt()
                            }
                            sfxSamplesLeft = sfxTotal
                            sfxPhase = 0.0
                        }
                    }

                    var mix = 0.0

                    // 1. River gentle filtered flowing noise
                    val rawNoise = Random.nextDouble() * 2.0 - 1.0
                    riverLp += 0.065 * (rawNoise - riverLp)
                    mix += riverLp * riverVol * 0.55

                    // 2. Rain soft ambience
                    if (rainVol > 0f) {
                        rainLp += 0.28 * (rawNoise - rainLp)
                        mix += (rawNoise - rainLp * 0.5) * rainVol * 0.25
                    }

                    // 3. Birds chirping outdoors (more frequent in Village / Green mode)
                    if (isExterior) {
                        if (chirpSamplesLeft <= 0) {
                            chirpCooldown--
                            if (chirpCooldown <= 0) {
                                chirpTotal = (sampleRate * Random.nextDouble(0.08, 0.14)).toInt()
                                chirpSamplesLeft = chirpTotal
                                chirpProgress = 0
                                chirpFreqStart = Random.nextDouble(1850.0, 2600.0)
                                chirpFreqEnd = chirpFreqStart + Random.nextDouble(450.0, 1100.0)
                                val baseGap = if (isGreenOrVillage) 2.2 else 4.2
                                chirpCooldown = (sampleRate * Random.nextDouble(baseGap, baseGap + 3.0)).toInt()
                            }
                        } else {
                            val p = chirpProgress.toDouble() / chirpTotal.toDouble()
                            val freq = chirpFreqStart + (chirpFreqEnd - chirpFreqStart) * sin(p * PI)
                            val env = sin(p * PI)
                            mix += sin(chirpProgress * twoPi * freq / sampleRate) * env * 0.095
                            chirpProgress++
                            chirpSamplesLeft--
                        }
                    }

                    // 4. Car / Motorbike engine sound
                    if (mode == VehicleMode.CAR) {
                        val freq = 48.0 + speedAbs * 7.2
                        enginePhase = (enginePhase + twoPi * freq / sampleRate) % twoPi
                        val hum = sin(enginePhase) * 0.7 + sin(enginePhase * 2.0) * 0.3
                        val vol = 0.09 + (speedAbs / 15.0).coerceIn(0.0, 1.0) * 0.14
                        mix += hum * vol
                    } else if (mode == VehicleMode.MOTORBIKE) {
                        val freq = 86.0 + speedAbs * 11.5
                        enginePhase = (enginePhase + twoPi * freq / sampleRate) % twoPi
                        val buzz = ((enginePhase / PI) - 1.0) * 0.55 + sin(enginePhase * 2.0) * 0.45
                        val vol = 0.08 + (speedAbs / 18.0).coerceIn(0.0, 1.0) * 0.13
                        mix += buzz * vol
                    }

                    // 5. One-shot SFX synthesis
                    if (sfxSamplesLeft > 0) {
                        val p = 1.0 - (sfxSamplesLeft.toDouble() / sfxTotal.toDouble())
                        val env = (1.0 - p).coerceIn(0.0, 1.0)
                        val sample = when (val ev = activeSfx) {
                            is SfxEvent.Jump -> {
                                val f = 240.0 + p * 380.0
                                sfxPhase += twoPi * f / sampleRate
                                sin(sfxPhase) * env * 0.28
                            }
                            is SfxEvent.Horn -> {
                                val f1 = if (ev.isBike) 580.0 else 415.0
                                val f2 = if (ev.isBike) 730.0 else 523.0
                                sfxPhase += twoPi * f1 / sampleRate
                                val s1 = sin(sfxPhase)
                                val s2 = sin(sfxPhase * (f2 / f1))
                                (s1 + s2) * 0.5 * (if (p > 0.85) (1.0 - p) / 0.15 else 1.0) * 0.24
                            }
                            is SfxEvent.Build -> {
                                val f = 190.0 + (1.0 - p) * 140.0
                                sfxPhase += twoPi * f / sampleRate
                                sin(sfxPhase) * env * 0.30
                            }
                            is SfxEvent.Coin -> {
                                val f = if (p < 0.45) 880.0 else 1320.0
                                sfxPhase += twoPi * f / sampleRate
                                sin(sfxPhase) * env * 0.24
                            }
                            is SfxEvent.Portal -> {
                                val f = 320.0 + sin(p * PI) * 520.0
                                sfxPhase += twoPi * f / sampleRate
                                sin(sfxPhase) * sin(p * PI) * 0.22
                            }
                            null -> 0.0
                        }
                        mix += sample
                        sfxSamplesLeft--
                    }

                    val clamped = (mix * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    pcm[i] = clamped.toShort()
                }

                val wrote = runCatching { track.write(pcm, 0, pcm.size) }.getOrDefault(-1)
                if (wrote < 0) delay(80L)
            }
        }
    }

    fun playJump() { if (isEnabled) sfxQueue.offer(SfxEvent.Jump) }
    fun playHorn(isBike: Boolean) { if (isEnabled) sfxQueue.offer(SfxEvent.Horn(isBike)) }
    fun playBuild() { if (isEnabled) sfxQueue.offer(SfxEvent.Build) }
    fun playCoin() { if (isEnabled) sfxQueue.offer(SfxEvent.Coin) }
    fun playPortal() { if (isEnabled) sfxQueue.offer(SfxEvent.Portal) }

    fun release() {
        loopJob?.cancel()
        loopJob = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
    }
}
