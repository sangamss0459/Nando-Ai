package com.example.nando.voiceengine

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread
import kotlin.math.sqrt

private const val TAG = "WavRecorder"

data class RecordedAudioResult(
    val wavBytes: ByteArray,
    val durationMs: Long,
    val peakRms: Float
)

class WavRecorder {
    private val sampleRate = 16000
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT

    @Volatile
    private var isRecording = false

    private var audioRecord: AudioRecord? = null
    private var recordThread: Thread? = null
    private val pcmStream = ByteArrayOutputStream()
    private var startTimeMs: Long = 0L
    private var peakRms: Float = 0f

    @SuppressLint("MissingPermission")
    fun start(
        onRmsLevel: (Float) -> Unit,
        onAutoSilenceStop: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (isRecording) return

        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        if (minBuf <= 0) {
            onError("AudioRecord is not supported on this device.")
            return
        }

        val bufferSize = maxOf(minBuf * 2, sampleRate) // >= 0.5s buffer
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize
            )
        } catch (e: Exception) {
            Log.e(TAG, "AudioRecord init failed", e)
            onError(e.localizedMessage ?: "Failed to initialize microphone.")
            return
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            // Retry with DEFAULT mic source for emulators that reject VOICE_RECOGNITION
            val fallbackRecorder = try {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    channelConfig,
                    audioFormat,
                    bufferSize
                )
            } catch (e: Exception) {
                onError("Microphone hardware unavailable.")
                return
            }
            if (fallbackRecorder.state != AudioRecord.STATE_INITIALIZED) {
                fallbackRecorder.release()
                onError("Microphone hardware unavailable.")
                return
            }
            audioRecord = fallbackRecorder
        } else {
            audioRecord = recorder
        }

        synchronized(pcmStream) {
            pcmStream.reset()
        }
        peakRms = 0f
        startTimeMs = System.currentTimeMillis()
        isRecording = true

        try {
            audioRecord?.startRecording()
        } catch (e: Exception) {
            isRecording = false
            audioRecord?.release()
            audioRecord = null
            onError(e.localizedMessage ?: "Could not start recording.")
            return
        }

        recordThread = thread(start = true, name = "nando-wav-recorder") {
            val shortBuf = ShortArray(1024)
            var heardSpeech = false
            var silenceStartMs = 0L
            val speechThreshold = 0.014f
            val maxRecordMs = 12_000L
            val silenceTimeoutMs = 750L

            while (isRecording) {
                val rec = audioRecord ?: break
                val readCount = rec.read(shortBuf, 0, shortBuf.size)
                if (readCount > 0) {
                    var sumSq = 0.0
                    val byteBuf = ByteBuffer.allocate(readCount * 2).order(ByteOrder.LITTLE_ENDIAN)
                    for (i in 0 until readCount) {
                        val s = shortBuf[i]
                        byteBuf.putShort(s)
                        val norm = s / 32768.0
                        sumSq += norm * norm
                    }
                    synchronized(pcmStream) {
                        pcmStream.write(byteBuf.array())
                    }

                    val rms = sqrt(sumSq / readCount).toFloat()
                    val displayRms = (rms * 5.5f).coerceIn(0f, 1f)
                    if (rms > peakRms) peakRms = rms
                    onRmsLevel(displayRms)

                    val now = System.currentTimeMillis()
                    if (rms >= speechThreshold) {
                        heardSpeech = true
                        silenceStartMs = 0L
                    } else if (heardSpeech) {
                        if (silenceStartMs == 0L) {
                            silenceStartMs = now
                        } else if (now - silenceStartMs >= silenceTimeoutMs) {
                            isRecording = false
                            onAutoSilenceStop()
                            break
                        }
                    }

                    if (now - startTimeMs >= maxRecordMs) {
                        isRecording = false
                        onAutoSilenceStop()
                        break
                    }
                } else if (readCount < 0) {
                    Log.e(TAG, "AudioRecord.read error: $readCount")
                    break
                }
            }
        }
    }

    fun stopAndBuildWav(): RecordedAudioResult? {
        isRecording = false
        try {
            recordThread?.join(400)
        } catch (_: Exception) {
        }
        recordThread = null

        try {
            audioRecord?.stop()
        } catch (_: Exception) {
        }
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null

        val pcmBytes = synchronized(pcmStream) {
            pcmStream.toByteArray()
        }
        val durationMs = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
        if (pcmBytes.isEmpty()) return null

        val wavBytes = encodeWav(pcmBytes, sampleRate, 1, 16)
        return RecordedAudioResult(
            wavBytes = wavBytes,
            durationMs = durationMs,
            peakRms = peakRms
        )
    }

    fun cancel() {
        isRecording = false
        try {
            recordThread?.join(300)
        } catch (_: Exception) {
        }
        recordThread = null
        try {
            audioRecord?.stop()
        } catch (_: Exception) {
        }
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null
        synchronized(pcmStream) {
            pcmStream.reset()
        }
    }

    private fun encodeWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val totalDataLen = pcmData.size + 36
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8

        val out = ByteBuffer.allocate(44 + pcmData.size).order(ByteOrder.LITTLE_ENDIAN)
        out.put("RIFF".toByteArray(Charsets.US_ASCII))
        out.putInt(totalDataLen)
        out.put("WAVE".toByteArray(Charsets.US_ASCII))
        out.put("fmt ".toByteArray(Charsets.US_ASCII))
        out.putInt(16) // PCM chunk size
        out.putShort(1) // PCM format
        out.putShort(channels.toShort())
        out.putInt(sampleRate)
        out.putInt(byteRate)
        out.putShort(blockAlign.toShort())
        out.putShort(bitsPerSample.toShort())
        out.put("data".toByteArray(Charsets.US_ASCII))
        out.putInt(pcmData.size)
        out.put(pcmData)
        return out.array()
    }
}
