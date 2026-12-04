package app.hearth.server.manager

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import dagger.hilt.android.qualifiers.ApplicationContext
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.flow.MutableStateFlow
import java.net.URLConnection
import javax.inject.Inject
import javax.inject.Singleton

/** A separate web origin for the folder explicitly shared by the owner. */
@Singleton
class FolderSite @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val prefs = context.getSharedPreferences("folder-site", Context.MODE_PRIVATE)
    private var listener: NanoHTTPD? = null
    val status = MutableStateFlow("Stopped")
    val configured = MutableStateFlow(prefs.contains("tree"))

    private val webRoot get() = java.io.File(context.filesDir, "website")
    val running get() = status.value == "Serving on port 8088"

    @Synchronized
    fun publish(html: String) {
        require(html.isNotBlank() && html.toByteArray().size <= 131072) { "Enter up to 128 KiB of HTML" }
        require(webRoot.isDirectory || webRoot.mkdirs())
        val tmp = java.io.File(webRoot, ".home.tmp")
        tmp.writeText(html)
        check(tmp.renameTo(java.io.File(webRoot, "index.html"))) { "Could not save page" }
        pause()
        prefs.edit().putString("tree", "internal").apply()
        configured.value = true
        resume()
        check(running) { status.value }
    }

    @Synchronized
    fun share(uri: Uri) {
        val root = DocumentFile.fromTreeUri(context, uri)
        require(root?.isDirectory == true && root.canRead()) { "Folder is unreadable" }
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        pause()
        prefs.edit().putString("tree", uri.toString()).apply()
        configured.value = true
        resume()
    }

    @Synchronized
    fun unshare() {
        pause()
        prefs.edit().remove("tree").apply()
        configured.value = false
    }

    @Synchronized
    fun resume() {
        if (listener != null) return
        val uri = prefs.getString("tree", null) ?: return
        try {
            val root = if (uri == "internal") DocumentFile.fromFile(webRoot) else requireNotNull(DocumentFile.fromTreeUri(context, Uri.parse(uri)))
            require(root.canRead()) { "Choose the site folder again" }
            val http = object : NanoHTTPD(8088) {
                override fun serve(session: IHTTPSession): Response {
                    if (session.method != Method.GET && session.method != Method.HEAD)
                        return newFixedLengthResponse(Response.Status.METHOD_NOT_ALLOWED, MIME_PLAINTEXT, "Read only")
                    val segments = session.uri.trim('/').split('/').filter { it.isNotEmpty() }
                    if (segments.size > 32 || segments.any { it.startsWith(".") || it.contains('\\') || it.contains('\u0000') })
                        return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
                    return try {
                        var file: DocumentFile? = root
                        for (name in segments) file = file?.findFile(name)
                        if (file?.isDirectory == true) {
                            val directory = file
                            file = directory.findFile("index.html")
                            if (file == null) {
                                val base = segments.joinToString("/") { Uri.encode(it) }
                                val entries = directory.listFiles().sortedBy { it.name }.mapNotNull { child ->
                                    val name = child.name ?: return@mapNotNull null
                                    if (name.startsWith(".")) return@mapNotNull null
                                    val href = "/" + listOf(base, Uri.encode(name)).filter { it.isNotEmpty() }.joinToString("/")
                                    val label = android.text.TextUtils.htmlEncode(name)
                                    "<li><a href=\"$href\">$label</a></li>"
                                }
                                val listing = "<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width, initial-scale=1'><title>Shared files</title><h1>Shared files</h1><ul>" + entries.joinToString("") + "</ul>"
                                return newFixedLengthResponse(Response.Status.OK, "text/html; charset=utf-8", listing)
                            }
                        }
                        val input = file?.takeIf { it.isFile }?.let { context.contentResolver.openInputStream(it.uri) }
                        if (input == null) newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "File not found")
                        else newChunkedResponse(Response.Status.OK, URLConnection.guessContentTypeFromName(file?.name) ?: "application/octet-stream", input).apply {
                            addHeader("X-Content-Type-Options", "nosniff")
                        }
                    } catch (_: Exception) {
                        newFixedLengthResponse(Response.Status.FORBIDDEN, MIME_PLAINTEXT, "Folder is inaccessible")
                    }
                }
            }
            http.start(5000, true)
            listener = http
            status.value = "Serving on port 8088"
        } catch (error: Exception) { status.value = error.message ?: "Site could not start" }
    }

    @Synchronized
    fun pause() {
        listener?.stop()
        listener = null
        status.value = "Stopped"
    }
}
