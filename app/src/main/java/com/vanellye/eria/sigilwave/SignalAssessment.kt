package com.vanellye.eria.sigilwave

import java.security.MessageDigest
import kotlin.math.*

enum class PlaybackProfile { PRESERVE, PEAK_NORMALIZE, SOFT_LIMIT, EDGE_FADE }
data class AudioAssessment(val sampleCount:Int,val peak:Double,val rms:Double,val dcOffset:Double,val clippedFraction:Double,val peakDbfs:Double,val rmsDbfs:Double,val playbackSuitabilityHeuristic:Double,val suggestedProfiles:List<PlaybackProfile>)
data class ProcessedPcm(val bytes:ByteArray,val profile:PlaybackProfile,val sourceSha256:String,val outputSha256:String,val parameters:Map<String,Double>)

object SignalAssessment {
 fun analyze(pcm:ByteArray,rate:Int,channels:Int):AudioAssessment {
  validate(pcm,rate,channels); val s=decode(pcm); var sum=0.0;var sq=0.0;var peak=0.0;var clip=0
  s.forEach { val x=it/32768.0;sum+=x;sq+=x*x;peak=max(peak,abs(x));if(abs(x)>=0.999)clip++ }
  val rms=sqrt(sq/s.size);val dc=sum/s.size;val fraction=clip.toDouble()/s.size
  val score=(1.0-0.65*min(1.0,fraction*12)-0.20*min(1.0,abs(dc)*4)).coerceIn(0.0,1.0)
  val hints=if(peak<0.02)listOf(PlaybackProfile.PRESERVE,PlaybackProfile.PEAK_NORMALIZE) else if(fraction>0)listOf(PlaybackProfile.PRESERVE,PlaybackProfile.SOFT_LIMIT) else listOf(PlaybackProfile.PRESERVE,PlaybackProfile.EDGE_FADE)
  return AudioAssessment(s.size,peak,rms,dc,fraction,db(peak),db(rms),score,hints)
 }
 fun process(pcm:ByteArray,rate:Int,channels:Int,profile:PlaybackProfile,targetPeak:Double=0.89,limiterCeiling:Double=0.90,fadeMs:Int=8):ProcessedPcm {
  validate(pcm,rate,channels);require(targetPeak in 0.01..0.99&&limiterCeiling in 0.01..0.99&&fadeMs in 0..5000)
  val src=decode(pcm);val out=src.copyOf();val params=linkedMapOf<String,Double>()
  when(profile){
   PlaybackProfile.PRESERVE->Unit
   PlaybackProfile.PEAK_NORMALIZE->{val p=src.maxOf{abs(it/32768.0)};val g=if(p==0.0)1.0 else min(16.0,targetPeak/p);for(i in out.indices)out[i]=(out[i]*g).toInt().coerceIn(-32768,32767);params["gain"]=g;params["targetPeak"]=targetPeak}
   PlaybackProfile.SOFT_LIMIT->{val ceiling=limiterCeiling*32767;for(i in out.indices){val x=out[i].toDouble();val y=if(abs(x)<=ceiling)x else sign(x)*(ceiling+(abs(x)-ceiling)*0.12).coerceAtMost(32767.0);out[i]=y.toInt().coerceIn(-32768,32767)};params["limiterCeiling"]=limiterCeiling}
   PlaybackProfile.EDGE_FADE->{val total=src.size/channels;val n=min(total,rate*fadeMs/1000);for(f in 0 until n){val g=(f+1).toDouble()/max(1,n);for(c in 0 until channels){val a=f*channels+c;val b=(total-1-f)*channels+c;out[a]=(out[a]*g).toInt();out[b]=(out[b]*g).toInt()}};params["fadeMs"]=fadeMs.toDouble()}
  }
  val bytes=encode(out);return ProcessedPcm(bytes,profile,hash(pcm),hash(bytes),params)
 }
 private fun validate(p:ByteArray,r:Int,c:Int){require(r in 8000..192000&&(c==1||c==2));require(p.isNotEmpty()&&p.size%(2*c)==0)}
 private fun decode(p:ByteArray)=IntArray(p.size/2){i->val n=(p[2*i].toInt() and 255) or ((p[2*i+1].toInt() and 255) shl 8);if(n>=32768)n-65536 else n}
 private fun encode(s:IntArray)=ByteArray(s.size*2).also{b->s.forEachIndexed{i,v->val x=v.coerceIn(-32768,32767);b[2*i]=x.toByte();b[2*i+1]=(x ushr 8).toByte()}}
 private fun db(v:Double)=if(v==0.0)Double.NEGATIVE_INFINITY else 20.0*ln(v)/ln(10.0)
 private fun hash(b:ByteArray)=MessageDigest.getInstance("SHA-256").digest(b).joinToString(""){"%02x".format(it)}
}
