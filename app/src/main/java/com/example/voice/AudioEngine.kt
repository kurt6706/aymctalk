package com.example.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.*
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Process
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.log10
import kotlin.math.sqrt

class AudioEngine(private val context: Context) {
    private val TAG = "AudioEngine"

    val bluetoothManager = BluetoothIntercomManager(context)

    // Audio parameters: 16kHz, mono, 16-bit PCM (Standard low-power clear voice config)
    private val sampleRate = 16000
    private val channelConfigIn = AudioFormat.CHANNEL_IN_MONO
    private val channelConfigOut = AudioFormat.CHANNEL_OUT_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT

    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null

    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var gainControl: AutomaticGainControl? = null

    private var isRecording = false
    private var isPlaying = false

    private var recordThread: Thread? = null
    private var playThread: Thread? = null

    // Audio control states
    var micGain: Float = 1.0f
    var speakerVolume: Float = 1.0f
    var isMuted: Boolean = false
    var isPttPressed: Boolean = false
    var useVad: Boolean = false
    var vadThresholdDb: Float = -45f // Decibels (high sensitivity default)

    // Reactive levels
    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking

    private val _currentDb = MutableStateFlow(-100f)
    val currentDb: StateFlow<Float> = _currentDb

    // A queue for loopback and remote audio mixing
    private val audioQueue = java.util.concurrent.LinkedBlockingQueue<ByteArray>()

    @SuppressLint("MissingPermission")
    fun startEngine() {
        if (isRecording) return
        isRecording = true
        isPlaying = true

        val minBufferSizeIn = AudioRecord.getMinBufferSize(sampleRate, channelConfigIn, audioFormat)
        val minBufferSizeOut = AudioTrack.getMinBufferSize(sampleRate, channelConfigOut, audioFormat)

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfigIn,
                audioFormat,
                minBufferSizeIn * 2
            )

            // Setup System Audio Effects for professional clarity
            val audioSessionId = audioRecord?.audioSessionId ?: 0
            if (audioSessionId != 0) {
                if (AcousticEchoCanceler.isAvailable()) {
                    try {
                        echoCanceler = AcousticEchoCanceler.create(audioSessionId)?.apply { enabled = true }
                    } catch (e: Exception) { Log.e(TAG, "AEC Init failed", e) }
                }
                if (NoiseSuppressor.isAvailable()) {
                    try {
                        noiseSuppressor = NoiseSuppressor.create(audioSessionId)?.apply { enabled = true }
                    } catch (e: Exception) { Log.e(TAG, "NS Init failed", e) }
                }
                if (AutomaticGainControl.isAvailable()) {
                    try {
                        gainControl = AutomaticGainControl.create(audioSessionId)?.apply { enabled = true }
                    } catch (e: Exception) { Log.e(TAG, "AGC Init failed", e) }
                }
            }

            audioTrack = AudioTrack(
                AudioManager.STREAM_VOICE_CALL,
                sampleRate,
                channelConfigOut,
                audioFormat,
                minBufferSizeOut * 2,
                AudioTrack.MODE_STREAM
            )

            audioRecord?.startRecording()
            audioTrack?.play()

            startRecordThread()
            startPlayThread()

            bluetoothManager.startBluetoothRouting()

            Log.i(TAG, "AudioEngine started.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start AudioEngine", e)
            stopEngine()
        }
    }

    private fun startRecordThread() {
        recordThread = Thread {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            val buffer = ShortArray(640) // 40ms frame size at 16kHz
            while (isRecording) {
                val readShorts = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                if (readShorts > 0) {
                    processCapturedAudio(buffer, readShorts)
                }
            }
        }.apply { start() }
    }

    private fun startPlayThread() {
        playThread = Thread {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            while (isPlaying) {
                try {
                    val data = audioQueue.poll(100, java.util.concurrent.TimeUnit.MILLISECONDS)
                    if (data != null && !isMuted) {
                        // Apply volume level amplification/attenuation
                        val shorts = ShortArray(data.size / 2)
                        java.nio.ByteBuffer.wrap(data)
                            .order(java.nio.ByteOrder.LITTLE_ENDIAN)
                            .asShortBuffer()
                            .get(shorts)

                        for (i in shorts.indices) {
                            val scaled = (shorts[i] * speakerVolume).toInt()
                            shorts[i] = scaled.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        }

                        val processedData = ByteArray(data.size)
                        java.nio.ByteBuffer.wrap(processedData)
                            .order(java.nio.ByteOrder.LITTLE_ENDIAN)
                            .asShortBuffer()
                            .put(shorts)

                        audioTrack?.write(processedData, 0, processedData.size)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error in playback thread", e)
                }
            }
        }.apply { start() }
    }

    private fun processCapturedAudio(buffer: ShortArray, size: Int) {
        if (isMuted) {
            _isSpeaking.value = false
            _currentDb.value = -100f
            return
        }

        // Compute Root-Mean-Square (RMS)
        var sum = 0.0
        for (i in 0 until size) {
            val sample = buffer[i] * micGain
            sum += sample * sample
        }
        val rms = sqrt(sum / size)
        val db = if (rms > 0) 20 * log10(rms / 32768.0) else -100.0
        _currentDb.value = db.toFloat()

        val hasSpeech = db > vadThresholdDb
        val shouldTransmit = if (useVad) {
            hasSpeech
        } else {
            isPttPressed
        }

        _isSpeaking.value = shouldTransmit

        if (shouldTransmit) {
            val byteBuffer = java.nio.ByteBuffer.allocate(size * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until size) {
                val sample = (buffer[i] * micGain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                byteBuffer.putShort(sample)
            }
            val audioBytes = byteBuffer.array()

            // In local/demo or network modes, route real PCM directly back to speaker queue
            if (audioQueue.size < 12) {
                audioQueue.offer(audioBytes)
            }
        }
    }

    fun submitIncomingAudio(data: ByteArray) {
        if (audioQueue.size < 20) {
            audioQueue.offer(data)
        }
    }

    fun stopEngine() {
        isRecording = false
        isPlaying = false

        bluetoothManager.stopBluetoothRouting()

        recordThread?.interrupt()
        playThread?.interrupt()
        recordThread = null
        playThread = null

        audioRecord?.apply {
            try {
                stop()
                release()
            } catch (e: Exception) { Log.e(TAG, "Record release failed", e) }
        }
        audioRecord = null

        audioTrack?.apply {
            try {
                stop()
                release()
            } catch (e: Exception) { Log.e(TAG, "Track release failed", e) }
        }
        audioTrack = null

        echoCanceler?.release()
        noiseSuppressor?.release()
        gainControl?.release()

        echoCanceler = null
        noiseSuppressor = null
        gainControl = null

        audioQueue.clear()
        _isSpeaking.value = false
        _currentDb.value = -100f
    }
}
