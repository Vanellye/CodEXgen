package com.vanellye.eria.sigilwave

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID

data class FreedomTransferReport(val copiedFiles:Int,val copiedBytes:Long,val destination:String)

/** Explicit local document-tree bridge; no credentials, network, commit, push, or merge API. */
class SigilFreedomBridge(context:Context,private val maxFiles:Int=2000,private val maxBytes:Long=128L*1024*1024) {
    private val app=context.applicationContext
    private val root=File(app.filesDir,"sigilwave/workspaces")
    init { require(maxFiles in 1..20_000&&maxBytes in 1..2L*1024*1024*1024) }

    fun importWorkspaceTree(uri:Uri):FreedomTransferReport {
        val src=DocumentFile.fromTreeUri(app,uri)?:error("Cannot open selected folder")
        require(src.isDirectory); require(root.exists()||root.mkdirs())
        val staging=File(root,"import-"+UUID.randomUUID()).canonicalFile; require(staging.mkdirs())
        val count=Counter()
        try { copyTree(src,staging,"",count,0); return FreedomTransferReport(count.files,count.bytes,staging.absolutePath) }
        catch(e:Exception) { staging.deleteRecursively(); throw e }
    }

    fun exportArtifact(source:File,treeUri:Uri,displayName:String=source.name):FreedomTransferReport {
        require(source.isFile&&source.canRead())
        val canonical=source.canonicalFile; val allowed=File(app.filesDir,"sigilwave").canonicalPath
        require(canonical.path.startsWith(allowed+File.separator)) { "Only app-private SIGILWAVE artifacts may be exported" }
        val name=SigilSafePath.normalize(displayName).substringAfterLast('/')
        val tree=DocumentFile.fromTreeUri(app,treeUri)?:error("Cannot open selected destination")
        require(tree.isDirectory&&tree.findFile(name)==null) { "Destination exists or is not a folder" }
        val target=tree.createFile("application/octet-stream",name)?:error("Cannot create destination")
        try {
            FileInputStream(canonical).use { input ->
                val output=app.contentResolver.openOutputStream(target.uri,"w")?:error("Cannot open destination stream")
                output.use { out -> copyBounded(input,out,maxBytes) }
            }
            return FreedomTransferReport(1,canonical.length(),target.uri.toString())
        } catch(e:Exception) { target.delete(); throw e }
    }

    private fun copyTree(src:DocumentFile,dest:File,relative:String,c:Counter,depth:Int) {
        require(depth<=32)
        src.listFiles().forEach { child ->
            val name=child.name?:return@forEach
            if(excluded(name,child.isDirectory))return@forEach
            val rel=SigilSafePath.normalize(if(relative.isEmpty())name else "$relative/$name")
            val out=File(dest,rel).canonicalFile
            require(out.path.startsWith(dest.canonicalPath+File.separator))
            if(child.isDirectory) { require(out.exists()||out.mkdirs()); copyTree(child,dest,rel,c,depth+1) }
            else if(child.isFile) {
                require(++c.files<=maxFiles); require(!out.exists())
                require(out.parentFile?.exists()==true||out.parentFile?.mkdirs()==true)
                val input=app.contentResolver.openInputStream(child.uri)?:error("Cannot read "+rel)
                input.use { FileOutputStream(out).use { target -> c.bytes+=copyBounded(it,target,maxBytes-c.bytes) } }
            }
        }
    }
    private fun excluded(n:String,d:Boolean):Boolean {
        val s=n.lowercase()
        if(d&&s in setOf(".git",".gradle","build",".idea",".kotlin",".ssh"))return true
        if(s in setOf("local.properties",".env",".env.local","id_rsa","id_ed25519"))return true
        return listOf(".keystore",".jks",".pem",".p12",".pfx").any{s.endsWith(it)}
    }
    private fun copyBounded(input:java.io.InputStream,out:java.io.OutputStream,limit:Long):Long {
        require(limit>=0);val b=ByteArray(8192);var total=0L
        while(true){val n=input.read(b);if(n<0)break;total+=n;require(total<=limit){"Transfer limit exceeded"};out.write(b,0,n)}
        out.flush();return total
    }
    private class Counter(var files:Int=0,var bytes:Long=0)
}
