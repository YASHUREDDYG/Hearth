package app.hearth.server.db

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import java.security.KeyStore
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HearthDatabaseManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val revision = AtomicLong(0)
    private val changes = ArrayDeque<JSONObject>()
    private var changesLoaded = false
    private val dbDir: File
        get() = File(context.filesDir, "hearth_db").apply {
            if (!exists() && !mkdirs()) throw IllegalStateException("Could not create database directory")
        }

    @Synchronized
    fun insertDocument(collection: String, documentJson: String): String {
        val colDir = collectionDirectory(collection).apply {
            if (!exists() && !mkdirs()) throw IllegalStateException("Could not create collection")
        }
        val document = JSONObject(documentJson)
        val requestedId = document.optString("id").ifBlank { document.optString("_id") }
        val id = requestedId.takeIf(::isSafeSegment)
            ?: UUID.randomUUID().toString().replace("-", "").take(16)
        require(!File(colDir, "$id.json").exists()) { "Document id already exists" }
        document.remove("_id")
        document.put("id", id)
        stamp(document)
        writeAtomically(File(colDir, "$id.json"), document.toString())
        recordChange(collection, document)
        return id
    }

    @Synchronized
    fun getCollection(collection: String): List<JSONObject> {
        val colDir = collectionDirectory(collection)
        if (!colDir.exists() || !colDir.isDirectory) return emptyList()
        return (colDir.listFiles { file -> file.isFile && file.extension == "json" } ?: return emptyList())
            .sortedByDescending(File::lastModified)
            .mapNotNull { file -> runCatching { JSONObject(readSecure(file)) }.getOrNull() }
    }

    @Synchronized
    fun getDocument(collection: String, id: String): JSONObject? {
        val file = documentFile(collection, id)
        if (!file.exists() || !file.isFile) return null
        return runCatching { JSONObject(readSecure(file)) }.getOrNull()
    }

    @Synchronized
    fun updateDocument(collection: String, id: String, documentJson: String): Boolean {
        val file = documentFile(collection, id)
        if (!file.exists() || !file.isFile) return false
        val document = JSONObject(documentJson)
        document.remove("_id")
        document.put("id", id)
        stamp(document)
        writeAtomically(file, document.toString())
        recordChange(collection, document)
        return true
    }

    @Synchronized
    fun deleteDocument(collection: String, id: String): Boolean {
        val file = documentFile(collection, id)
        if (!file.exists() || !file.isFile) return false
        val tombstone = JSONObject().put("id", id).put("_deleted", true)
        stamp(tombstone)
        val deleted = file.delete()
        if (deleted) recordChange(collection, tombstone)
        return deleted
    }

    @Synchronized
    fun changesSince(since: Long): List<JSONObject> {
        loadChanges()
        return changes.filter { it.optLong("_rev", 0) > since }.map { JSONObject(it.toString()) }
    }

    @Synchronized
    fun applyReplicatedChanges(events: JSONArray): Int {
        var applied = 0
        for (index in 0 until events.length()) {
            val event = events.optJSONObject(index) ?: continue
            val collection = event.optString("collection")
            val document = event.optJSONObject("document") ?: continue
            val id = document.optString("id")
            if (!collection.matches(Regex("[A-Za-z0-9_-]{1,64}")) || !id.matches(Regex("[A-Za-z0-9_-]{1,64}"))) continue
            val incomingRev = document.optLong("_rev", 0)
            val current = getDocument(collection, id)
            if (current != null && current.optLong("_rev", 0) >= incomingRev) continue
            if (document.optBoolean("_deleted", false)) {
                documentFile(collection, id).delete()
            } else {
                ensureCollection(collection)
                writeAtomically(documentFile(collection, id), document.toString())
            }
            revision.set(maxOf(revision.get(), incomingRev)); changes.addLast(JSONObject(event.toString())); applied++
        }
        while (changes.size > 2000) changes.removeFirst()
        persistChanges()
        return applied
    }

    private fun stamp(document: JSONObject) {
        document.put("_rev", revision.incrementAndGet()).put("_updatedAt", System.currentTimeMillis())
    }

    private fun recordChange(collection: String, document: JSONObject) {
        loadChanges()
        changes.addLast(JSONObject().put("collection", collection).put("document", JSONObject(document.toString())).put("_rev", document.optLong("_rev")))
        while (changes.size > 2000) changes.removeFirst()
        persistChanges()
    }

    private fun loadChanges() {
        if (changesLoaded) return
        changesLoaded = true
        val file = File(dbDir, "_changes.json")
        runCatching {
            val array = JSONArray(readSecure(file))
            for (index in 0 until array.length()) array.optJSONObject(index)?.let { changes.addLast(it); revision.set(maxOf(revision.get(), it.optLong("_rev", 0))) }
        }
    }

    private fun persistChanges() {
        val file = File(dbDir, "_changes.json")
        val array = JSONArray(); changes.forEach { array.put(it) }
        writeAtomically(file, array.toString())
    }

    @Synchronized
    fun getCollections(): List<String> {
        val root = dbDir
        return (root.listFiles { file -> file.isDirectory } ?: return emptyList())
            .map { it.name }
            .sorted()
    }

    @Synchronized
    fun ensureCollection(collection: String) {
        val directory = collectionDirectory(collection)
        if (!directory.exists() && !directory.mkdirs()) {
            throw IllegalStateException("Could not create collection")
        }
    }

    @Synchronized
    fun getTotalDocumentCount(): Int = documentCounts().values.sum()

    @Synchronized
    fun documentCounts(): Map<String, Int> = getCollections().associateWith { collection ->
        val dir = collectionDirectory(collection)
        dir.listFiles { file -> file.isFile && file.extension == "json" }?.size ?: 0
    }

    private fun collectionDirectory(collection: String): File {
        require(isSafeSegment(collection)) { "Invalid collection name" }
        return File(dbDir, collection)
    }

    private fun documentFile(collection: String, id: String): File {
        require(isSafeSegment(id)) { "Invalid document id" }
        return File(collectionDirectory(collection), "$id.json")
    }

    private fun isSafeSegment(value: String): Boolean = value.matches(Regex("[A-Za-z0-9_-]{1,64}"))

    private fun writeAtomically(destination: File, content: String) {
        val temporary = File(destination.parentFile, ".${destination.name}.${UUID.randomUUID()}.tmp")
        try {
            temporary.writeText(encrypt(content))
            if (!temporary.renameTo(destination)) {
                destination.writeText(content)
                if (!temporary.delete()) temporary.deleteOnExit()
            }
        } catch (error: Throwable) {
            temporary.delete()
            throw error
        }
    }

    private fun readSecure(file: File): String {
        val raw = file.readText()
        if (!raw.startsWith(ENCRYPTED_PREFIX)) {
            // One-time migration for documents written by older Hearth versions.
            runCatching { JSONObject(raw); writeAtomically(file, raw) }
            return raw
        }
        return decrypt(raw.removePrefix(ENCRYPTED_PREFIX))
    }

    private fun secretKey(): SecretKey? = runCatching {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = store.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) existing else KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setUserAuthenticationRequired(false).build())
        }.generateKey()
    }.getOrNull()

    private fun encrypt(plain: String): String {
        val key = secretKey() ?: return plain
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
            val ciphertext = cipher.doFinal(plain.toByteArray())
            val payload = ByteArray(cipher.iv.size + ciphertext.size)
            cipher.iv.copyInto(payload, 0)
            ciphertext.copyInto(payload, cipher.iv.size)
            ENCRYPTED_PREFIX + Base64.encodeToString(payload, Base64.NO_WRAP)
        }.getOrDefault(plain)
    }

    private fun decrypt(encoded: String): String {
        val key = secretKey() ?: return encoded
        return runCatching {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            val iv = payload.copyOfRange(0, 12)
            val ciphertext = payload.copyOfRange(12, payload.size)
            Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv)) }
                .doFinal(ciphertext).toString(Charsets.UTF_8)
        }.getOrElse { throw IllegalStateException("Encrypted Hearth database cannot be opened", it) }
    }

    private companion object {
        const val KEY_ALIAS = "hearth_database_key_v1"
        const val ENCRYPTED_PREFIX = "HEARTH1:"
    }
}
