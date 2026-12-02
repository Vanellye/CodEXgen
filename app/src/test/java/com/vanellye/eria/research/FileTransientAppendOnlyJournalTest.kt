package com.vanellye.eria.research

import org.junit.Assert.*
import org.junit.Test
import java.io.RandomAccessFile
import java.nio.file.Files

class FileTransientAppendOnlyJournalTest {
    private val digest = "c".repeat(64)
    private fun point(index: Long, value: Double = index.toDouble()) =
        TransientPoint(index, index * 100, value, "nm", EvidenceClass.MEASURED, "file-fixture:" + index, digest)

    @Test fun persistsAndRestoresContiguousRecordsAcrossInstances() {
        val file = Files.createTempFile("eria-journal", ".bin").toFile()
        try {
            val first = FileTransientAppendOnlyJournal(file)
            assertEquals(JournalAppendResult.APPENDED, first.appendAndSync(point(20)))
            assertEquals(JournalAppendResult.APPENDED, first.appendAndSync(point(21)))
            val reopened = FileTransientAppendOnlyJournal(file)
            assertEquals(21L, reopened.lastDurableEventIndex())
            assertEquals(JournalAppendResult.ALREADY_PRESENT_IDENTICAL, reopened.appendAndSync(point(21)))
            assertEquals(JournalAppendResult.APPENDED, reopened.appendAndSync(point(22)))
        } finally {
            file.delete()
        }
    }

    @Test fun refusesGapsAndConflictingDuplicatesWithoutOverwriting() {
        val file = Files.createTempFile("eria-journal", ".bin").toFile()
        try {
            val journal = FileTransientAppendOnlyJournal(file)
            journal.appendAndSync(point(4))
            try {
                journal.appendAndSync(point(6))
                fail("Expected gap rejection")
            } catch (_: StreamValidationException) { }
            try {
                journal.appendAndSync(point(4, 99.0))
                fail("Expected duplicate conflict")
            } catch (_: StreamValidationException) { }
            assertEquals(4L, journal.lastDurableEventIndex())
        } finally {
            file.delete()
        }
    }

    @Test fun failsClosedOnTruncatedTailInsteadOfSilentlyDroppingIt() {
        val file = Files.createTempFile("eria-journal", ".bin").toFile()
        try {
            val journal = FileTransientAppendOnlyJournal(file)
            journal.appendAndSync(point(1))
            RandomAccessFile(file, "rw").use { raf -> raf.setLength(raf.length() - 3) }
            try {
                journal.lastDurableEventIndex()
                fail("Expected truncated-tail detection")
            } catch (_: java.io.EOFException) { }
        } finally {
            file.delete()
        }
    }
}
