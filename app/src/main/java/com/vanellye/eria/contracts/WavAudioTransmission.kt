package com.vanellye.eria.contracts

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Integrity-checked PCM16 to RIFF/WAVE. File creation is explicit and atomic. */
class WavAudioTransmissionEndpoint(
    private val sampleRateHz: Int = 44_100,
    private val channels: Int = 1
) : InternalTransmissionEndpoint {
    init { validateFormat(sampleRateHz, channels) }

    override fun receive(frame: TransmissionFrame): ByteArray {
        require(frame.hasValidIntegrity()) { "Audio transmission integrity check failed" }
        return encodePcm16(frame.payload(), sampleRateHz, channels)
    }

    fun writeWavFile(frame: TransmissionFrame, destination: File): File {
        val bytes = receive(frame)
        val parent = destination.absoluteFile.parentFile ?: error("Destination needs a parent")
        require(parent.exists() || parent.mkdirs())
        val temp = File.createTempFile(".sigilwave-", ".part", parent)
        try {
            FileOutputStream(temp).use { it.write(bytes); it.flush(); it.fd.sync() }
            if (destination.exists()) require(destination.delete())
            require(temp.renameTo(destination)) { "Could not publish complete WAV" }
        } finally { if (temp.exists()) temp.delete() }
        return destination
    }

    companion object {
        fun encodePcm16(pcm: ByteArray, sampleRateHz: Int, channels: Int): ByteArray {
            validateFormat(sampleRateHz, channels)
            require(pcm.size % (2 * channels) == 0) { "Incomplete PCM sample frame" }
            require(pcm.size <= Int.MAX_VALUE - 44) { "PCM payload too large" }
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray(Charsets.US_ASCII)); header.putInt(36 + pcm.size)
            header.put("WAVE".toByteArray(Charsets.US_ASCII)); header.put("fmt ".toByteArray(Charsets.US_ASCII))
            header.putInt(16); header.putShort(1); header.putShort(channels.toShort())
            header.putInt(sampleRateHz); header.putInt(sampleRateHz * channels * 2)
            header.putShort((channels * 2).toShort()); header.putShort(16)
            header.put("data".toByteArray(Charsets.US_ASCII)); header.putInt(pcm.size)
            return ByteArrayOutputStream(44 + pcm.size).apply { write(header.array()); write(pcm) }.toByteArray()
        }
        private fun validateFormat(rate: Int, channels: Int) {
            require(rate in 8_000..192_000) { "Unsupported sample rate" }
            require(channels == 1 || channels == 2) { "Only mono or stereo is supported" }
        }
    }
}
