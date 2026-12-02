package com.vanellye.eria.research

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Append-only, SHA-256-framed file journal.
 *
 * Supply an app-private file path. Each accepted record is appended and FileChannel.force(true)
 * completes before APPENDED is returned. Recovery scans and verifies the complete journal;
 * a truncated or corrupt tail fails closed and is never silently discarded or overwritten.
 *
 * Use one logical journal path per acquisition stream. The in-process path lock and OS file
 * lock serialize writers. Keep source-side retry enabled until accept() returns a receipt.
 */
class FileTransientAppendOnlyJournal(file: File) : TransientAppendOnlyJournal {
    private val journalFile = file.canonicalFile
    private val lockKey = journalFile.path

    init {
        journalFile.parentFile?.let { parent ->
            if (!parent.exists() && !parent.mkdirs()) {
                throw IllegalStateException("Unable to create journal directory.")
            }
        }
        if (!journalFile.exists() && !journalFile.createNewFile()) {
            throw IllegalStateException("Unable to create journal file.")
        }
    }

    override fun lastDurableEventIndex(): Long? = withLockedFile { raf ->
        readRecords(raf).lastOrNull()?.eventIndex
    }

    override fun appendAndSync(point: TransientPoint): JournalAppendResult = withLockedFile { raf ->
        val records = readRecords(raf)
        val last = records.lastOrNull()
        if (last != null) {
            if (point.eventIndex < last.eventIndex) {
                throw StreamValidationException("Journal event index regression.")
            }
            if (point.eventIndex == last.eventIndex) {
                if (point == last) return@withLockedFile JournalAppendResult.ALREADY_PRESENT_IDENTICAL
                throw StreamValidationException("Conflicting duplicate event; existing record preserved.")
            }
            if (last.eventIndex == Long.MAX_VALUE || point.eventIndex != last.eventIndex + 1L) {
                throw StreamValidationException("Journal event gap; retry or backfill required.")
            }
        } else if (point.eventIndex < 0) {
            throw StreamValidationException("Journal event index must be non-negative.")
        }

        val payload = encode(point)
        val digest = MessageDigest.getInstance("SHA-256").digest(payload)
        val record = ByteBuffer.allocate(12 + payload.size + digest.size)
            .putInt(MAGIC)
            .putInt(VERSION)
            .putInt(payload.size)
            .put(payload)
            .put(digest)
        record.flip()

        raf.seek(raf.length())
        val channel = raf.channel
        while (record.hasRemaining()) channel.write(record)
        channel.force(true)
        JournalAppendResult.APPENDED
    }

    private fun <T> withLockedFile(block: (RandomAccessFile) -> T): T =
        synchronized(pathLocks.computeIfAbsent(lockKey) { Any() }) {
            RandomAccessFile(journalFile, "rw").use { raf ->
                raf.channel.lock().use { block(raf) }
            }
        }

    private fun readRecords(raf: RandomAccessFile): List<TransientPoint> {
        val result = mutableListOf<TransientPoint>()
        val fileLength = raf.length()
        raf.seek(0)
        while (raf.filePointer < fileLength) {
            if (fileLength - raf.filePointer < 12L) throw EOFException("Incomplete journal record header; recovery required.")
            val magic = raf.readInt()
            val version = raf.readInt()
            val payloadLength = raf.readInt()
            if (magic != MAGIC || version != VERSION || payloadLength !in 1..MAX_PAYLOAD_BYTES) {
                throw IllegalStateException("Invalid journal frame; refusing to skip or rewrite data.")
            }
            if (fileLength - raf.filePointer < payloadLength.toLong() + SHA256_BYTES) {
                throw EOFException("Incomplete journal record; recovery required.")
            }
            val payload = ByteArray(payloadLength)
            raf.readFully(payload)
            val storedDigest = ByteArray(SHA256_BYTES)
            raf.readFully(storedDigest)
            val actualDigest = MessageDigest.getInstance("SHA-256").digest(payload)
            if (!MessageDigest.isEqual(storedDigest, actualDigest)) {
                throw IllegalStateException("Journal checksum mismatch; refusing to skip or rewrite data.")
            }
            val point = decode(payload)
            val previous = result.lastOrNull()
            if (previous != null && (previous.eventIndex == Long.MAX_VALUE ||
                    point.eventIndex != previous.eventIndex + 1L)) {
                throw IllegalStateException("Journal sequence is not contiguous; recovery required.")
            }
            result += point
        }
        return result
    }

    private fun encode(point: TransientPoint): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeLong(point.eventIndex)
            out.writeLong(point.timestampNanos)
            out.writeDouble(point.value)
            out.writeUTF(point.unit)
            out.writeUTF(point.evidenceClass.name)
            out.writeUTF(point.sourceRef)
            out.writeUTF(point.sourceSha256)
        }
        val payload = bytes.toByteArray()
        if (payload.size > MAX_PAYLOAD_BYTES) throw IllegalArgumentException("Journal record exceeds size limit.")
        return payload
    }

    private fun decode(payload: ByteArray): TransientPoint {
        val input = DataInputStream(ByteArrayInputStream(payload))
        val point = TransientPoint(
            eventIndex = input.readLong(),
            timestampNanos = input.readLong(),
            value = input.readDouble(),
            unit = input.readUTF(),
            evidenceClass = EvidenceClass.valueOf(input.readUTF()),
            sourceRef = input.readUTF(),
            sourceSha256 = input.readUTF()
        )
        if (input.available() != 0) throw IllegalStateException("Unexpected trailing bytes in journal record.")
        if (point.eventIndex < 0 || !point.value.isFinite() || point.unit.isBlank() ||
            point.sourceRef.isBlank() || !Regex("^[a-fA-F0-9]{64}$").matches(point.sourceSha256)) {
            throw IllegalStateException("Invalid journal record fields; recovery required.")
        }
        return point
    }

    companion object {
        private const val MAGIC = 0x45524941
        private const val VERSION = 1
        private const val SHA256_BYTES = 32
        private const val MAX_PAYLOAD_BYTES = 1_048_576
        private val pathLocks = ConcurrentHashMap<String, Any>()
    }
}
