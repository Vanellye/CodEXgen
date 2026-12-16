package com.vanellye.eria.sigilwave

import com.vanellye.eria.contracts.WavAudioTransmissionEndpoint
import java.io.File

data class PlaybackCandidateArtifact(
    val profile:PlaybackProfile,
    val wavFile:File,
    val sourcePcmSha256:String,
    val processedPcmSha256:String,
    val parameters:Map<String,Double>,
    val sourceAssessment:AudioAssessment
)

/** Emits separately named WAV derivatives; never overwrites the source PCM or source WAV. */
object PlaybackCandidateGenerator {
    fun generate(
        pcm:ByteArray,
        sampleRateHz:Int,
        channels:Int,
        destinationDirectory:File,
        profiles:List<PlaybackProfile> = PlaybackProfile.values().toList()
    ):List<PlaybackCandidateArtifact> {
        require(destinationDirectory.exists()||destinationDirectory.mkdirs())
        require(profiles.distinct().size==profiles.size) { "Duplicate playback profiles" }
        val assessment=SignalAssessment.analyze(pcm,sampleRateHz,channels)
        return profiles.map { profile ->
            val processed=SignalAssessment.process(pcm,sampleRateHz,channels,profile)
            val wav=WavAudioTransmissionEndpoint.encodePcm16(processed.bytes,sampleRateHz,channels)
            val destination=File(destinationDirectory,profile.name.lowercase()+".wav")
            val temp=File.createTempFile(".candidate-",".part",destinationDirectory)
            val backup=if(destination.exists()) File.createTempFile(".candidate-backup-",".bak",destinationDirectory) else null
            try {
                temp.outputStream().use { it.write(wav); it.flush() }
                if(backup!=null) {
                    require(backup.delete())
                    require(destination.renameTo(backup)) { "Could not stage prior candidate" }
                }
                if(!temp.renameTo(destination)) {
                    if(backup!=null) backup.renameTo(destination)
                    error("Could not publish playback candidate")
                }
                backup?.delete()
            } finally {
                if(temp.exists()) temp.delete()
                if(backup?.exists()==true) backup.delete()
            }
            PlaybackCandidateArtifact(profile,destination,processed.sourceSha256,processed.outputSha256,processed.parameters,assessment)
        }
    }
}
