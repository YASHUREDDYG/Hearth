package app.hearth.server.binary

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NativeBinaryExtractor @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun extractBinaries(): List<File> {
        val extractedFiles = mutableListOf<File>()
        val binDir = File(context.filesDir, "bin")
        if (!binDir.exists()) {
            binDir.mkdirs()
        }

        try {
            val assetBinFiles = context.assets.list("bin") ?: emptyArray()
            for (fileName in assetBinFiles) {
                val outFile = File(binDir, fileName)
                context.assets.open("bin/$fileName").use { inputStream ->
                    FileOutputStream(outFile).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                outFile.setExecutable(true, false)
                extractedFiles.add(outFile)
            }
        } catch (e: Exception) {
            // Assets directory bin/ may not exist yet or be empty
        }

        return extractedFiles
    }

    fun getBinDirectory(): File {
        val binDir = File(context.filesDir, "bin")
        if (!binDir.exists()) {
            binDir.mkdirs()
        }
        return binDir
    }
}
