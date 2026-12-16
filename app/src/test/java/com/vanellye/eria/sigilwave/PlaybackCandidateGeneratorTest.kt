package com.vanellye.eria.sigilwave

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class PlaybackCandidateGeneratorTest {
    @Test fun emitsDistinctWavCandidatesAndPreservesOriginalPcm() {
        val source=ByteArray(320) { index -> if(index%2==0) 0x20 else 0x01 }
        val dir=createTempDir(prefix="sigilwave-candidates-")
        try {
            val before=source.copyOf()
            val artifacts=PlaybackCandidateGenerator.generate(source,8000,1,dir)
            assertEquals(PlaybackProfile.values().size,artifacts.size)
            assertArrayEquals(before,source)
            artifacts.forEach { artifact ->
                val wav=artifact.wavFile.readBytes()
                assertEquals("RIFF",String(wav.copyOfRange(0,4),Charsets.US_ASCII))
                assertEquals("WAVE",String(wav.copyOfRange(8,12),Charsets.US_ASCII))
                assertEquals(artifact.sourcePcmSha256.isNotBlank(),true)
                assertEquals(artifact.processedPcmSha256.isNotBlank(),true)
            }
            val preserved=artifacts.first { it.profile==PlaybackProfile.PRESERVE }.wavFile.readBytes()
            assertArrayEquals(source,preserved.copyOfRange(44,preserved.size))
        } finally { dir.deleteRecursively() }
    }
}
