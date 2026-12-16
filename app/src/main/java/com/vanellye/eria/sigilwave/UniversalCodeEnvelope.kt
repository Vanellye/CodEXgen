package com.vanellye.eria.sigilwave

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

data class SymbolToken(val tokenId:String,val ordinal:Int,val surface:String,val script:String="UNKNOWN",
    val languageTag:String?=null,val semanticRole:String?=null,val grammarVersion:String?=null) {
    init { require(tokenId.isNotBlank()&&ordinal>=0&&surface.isNotEmpty()) }
    fun codePoints():List<Int> = surface.codePoints().toArray().toList()
}
class UniversalCodeEnvelope private constructor(val schemaVersion:String,val sourceId:String,
    val languageTag:String?,val grammarId:String?,val sourceText:String,private val utf8:ByteArray,
    val sha256:String,val tokens:List<SymbolToken>) {
    fun originalBytes()=utf8.copyOf()
    companion object {
        fun fromText(sourceId:String,sourceText:String,languageTag:String?=null,grammarId:String?=null,
            tokens:List<SymbolToken> = emptyList()):UniversalCodeEnvelope {
            require(sourceId.isNotBlank())
            require(tokens.map{it.ordinal}.distinct().size==tokens.size)
            val bytes=sourceText.toByteArray(StandardCharsets.UTF_8)
            val digest=MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(""){"%02x".format(it)}
            return UniversalCodeEnvelope("sigilwave-code/0.1",sourceId,languageTag,grammarId,sourceText,bytes,digest,tokens.sortedBy{it.ordinal})
        }
    }
}
object SigilSafePath {
    fun normalize(path:String):String {
        require(path.isNotBlank()&&!path.startsWith("/")&&!path.startsWith("\\")&&!path.contains('\\'))
        val parts=path.split('/')
        require(parts.none{it.isBlank()||it=="."||it==".."||it.contains(':')||it.any{ch->ch.code<32}})
        return parts.joinToString("/")
    }
}
