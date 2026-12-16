package com.vanellye.eria.sigilwave

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class SigilWaveTest {
 @Test fun corpusContainsAllSevenValidWaves(){
  val dir=createTempDir(prefix="sigilwave-")
  try{val result=WavCorpusGenerator.generate(dir,8000,500);assertEquals(7,result.size);result.forEach{val b=it.file.readBytes();assertEquals("RIFF",String(b.copyOfRange(0,4),Charsets.US_ASCII));assertEquals("WAVE",String(b.copyOfRange(8,12),Charsets.US_ASCII));assertEquals(44+8000,b.size)}}
  finally{dir.deleteRecursively()}
 }
 @Test fun corpusIsDeterministic(){
  val a=createTempDir();val b=createTempDir()
  try{assertEquals(WavCorpusGenerator.generate(a,8000,200).map{it.wavSha256},WavCorpusGenerator.generate(b,8000,200).map{it.wavSha256})}
  finally{a.deleteRecursively();b.deleteRecursively()}
 }
 @Test fun preserveIsExactAndSilenceStaysSilent(){
  val pcm=ByteArray(320);val r=SignalAssessment.process(pcm,8000,1,PlaybackProfile.PEAK_NORMALIZE);assertArrayEquals(pcm,r.bytes);assertEquals(0.0,SignalAssessment.analyze(pcm,8000,1).rms,0.0)
 }
 @Test fun clippingIsMeasured(){
  val pcm=ByteArray(200){if(it%2==0)0xff.toByte() else 0x7f};assertTrue(SignalAssessment.analyze(pcm,8000,1).clippedFraction>0)
 }
 @Test fun symbolsRoundTripExactly(){
  val text="AΩƔơ|α|² e\u0301 ⇄";val e=UniversalCodeEnvelope.fromText("test",text);assertEquals(text,e.sourceText);assertArrayEquals(text.toByteArray(Charsets.UTF_8),e.originalBytes())
 }
 @Test fun pathTraversalRejected(){
  try{SigilSafePath.normalize("../secret");fail("Expected rejection")}catch(_:IllegalArgumentException){}
  assertEquals("audio/fixture.wav",SigilSafePath.normalize("audio/fixture.wav"))
 }
}
