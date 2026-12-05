package com.wordtap.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/** Icon images for ICON steps, one PNG per step id in app-private storage. */
class IconStore(context: Context) {
    private val dir = File(context.filesDir, "icons")

    fun save(stepId: String, bitmap: Bitmap) {
        val file = fileFor(stepId) ?: return
        dir.mkdirs()
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    fun saveBytes(stepId: String, bytes: ByteArray) {
        val file = fileFor(stepId) ?: return
        dir.mkdirs()
        file.writeBytes(bytes)
    }

    fun load(stepId: String): Bitmap? {
        val file = fileFor(stepId)?.takeIf { it.exists() } ?: return null
        return BitmapFactory.decodeFile(file.path)
    }

    fun loadBytes(stepId: String): ByteArray? = fileFor(stepId)?.takeIf { it.exists() }?.readBytes()

    fun copy(fromId: String, toId: String) {
        val from = fileFor(fromId)?.takeIf { it.exists() } ?: return
        val to = fileFor(toId) ?: return
        from.copyTo(to, overwrite = true)
    }

    fun delete(stepId: String) {
        fileFor(stepId)?.delete()
    }

    /** Removes every icon whose step id is not in [keep]. */
    fun prune(keep: Set<String>) {
        dir.listFiles()?.filter { it.nameWithoutExtension !in keep }?.forEach { it.delete() }
    }

    /** Ids come from files people can import, so anything that could escape the folder is refused. */
    private fun fileFor(stepId: String): File? = if (SAFE_ID.matches(stepId)) File(dir, "$stepId.png") else null

    private companion object {
        val SAFE_ID = Regex("[A-Za-z0-9_-]{1,100}")
    }
}
