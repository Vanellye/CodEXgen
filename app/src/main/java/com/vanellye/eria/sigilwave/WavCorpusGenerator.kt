package com.vanellye.eria.sigilwave

import com.vanellye.eria.contracts.WavAudioTransmissionEndpoint
import java.io.File
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class StreamFixtureClass { QUIET, PRE_QUIET, POST_QUIET, LOUD, CONTINUOUS, INTERMITTENT, UNKNOWN }
data class WavArtifact(val file:File,val streamClass:StreamFixtureClass,val sampleRateHz:Int,val channels:Int,val durationMs:Int,val pcmSha256:String,val wavSha256:String,val synthetic:Boolean=true)

object WavCorpusGenerator {
 fun generate(dir:File,rate:Int=16000,durationMs:Int=1000,channels:Int=1):List<WavArtifact>{
  require(rate in 8000..192000&&durationMs in 100..30000&&(channels==1||channels==2));require(dir.exists()||dir.mkdirs());val frames=rate*durationMs/1000
  return StreamFixtureClass.values().map{k->
   val pcm=makePcm(k,rate,frames,channels);val wav=WavAudioTransmissionEndpoint.encodePcm16(pcm,rate,channels);val file=File(dir,k.name.lowercase()+".wav");val tmp=File.createTempFile(".sigilwave-",".part",dir)
   try{tmp.outputStream().use{it.write(wav)};if(file.exists())require(file.delete());require(tmp.renameTo(file))}finally{if(tmp.exists())tmp.delete()}
   WavArtifact(file,k,rate,channels,durationMs,hash(pcm),hash(wav))
  }
 }
 private fun makePcm(k:StreamFixtureClass,r:Int,n:Int,c:Int):ByteArray{
  val b=ByteArray(n*c*2);val rng=Random(0x51611+k.ordinal)
  for(i in 0 until n){val p=2*PI*440*i/r;val x=when(k){
   StreamFixtureClass.QUIET->0.0
   StreamFixtureClass.PRE_QUIET->if(i<n/4)0.025*sin(p)else 0.0
   StreamFixtureClass.POST_QUIET->if(i>=n*3/4)0.025*sin(p)else 0.0
   StreamFixtureClass.LOUD->0.86*sin(p)
   StreamFixtureClass.CONTINUOUS->0.22*sin(p)
   StreamFixtureClass.INTERMITTENT->if((i/maxOf(1,r/5))%2==0)0.30*sin(p)else 0.0
   StreamFixtureClass.UNKNOWN->(rng.nextDouble()*2-1)*0.008
  };val s=(x*32767).toInt().coerceIn(-32768,32767);for(ch in 0 until c){val o=(i*c+ch)*2;b[o]=s.toByte();b[o+1]=(s ushr 8).toByte()}}
  return b
 }
 private fun hash(b:ByteArray)=java.security.MessageDigest.getInstance("SHA-256").digest(b).joinToString(""){"%02x".format(it)}
}
