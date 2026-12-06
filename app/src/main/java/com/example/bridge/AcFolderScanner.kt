package com.example.bridge

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.example.data.model.LaunchProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class ScannedAcCar(
    val id: String,
    val name: String,
    val brand: String,
    val carClass: String
)

data class ScannedAcTrack(
    val id: String,
    val name: String,
    val country: String,
    val length: String
)

data class AcScannedLibrary(
    val treeUri: String,
    val folderName: String,
    val hasAcsExe: Boolean,
    val hasLauncherExe: Boolean,
    val hasContentDir: Boolean,
    val hasCfgDir: Boolean,
    val cars: List<ScannedAcCar>,
    val tracks: List<ScannedAcTrack>,
    val scanNote: String
) {
    val isValidAcRoot: Boolean
        get() = hasAcsExe || hasLauncherExe || (hasContentDir && (cars.isNotEmpty() || tracks.isNotEmpty()))
}

private data class DocEntry(
    val documentId: String,
    val name: String,
    val mimeType: String
) {
    val isDirectory: Boolean
        get() = mimeType == DocumentsContract.Document.MIME_TYPE_DIR
}

/**
 * Uses Android Storage Access Framework (DocumentsContract) to scan a user-selected
 * Assetto Corsa PC game folder on Android storage (zero broad storage permissions)
 * and write launch configs (race.ini, video.ini, launch_ac_android.bat) directly into it.
 */
object AcFolderScanner {

    suspend fun scanAcFolder(context: Context, treeUri: Uri): Result<AcScannedLibrary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
                val folderName = queryDisplayName(resolver, treeUri, rootDocId)
                    ?: treeUri.lastPathSegment?.substringAfterLast(':')
                    ?: "Folder Game AC"

                val rootEntries = listChildren(resolver, treeUri, rootDocId)
                val hasAcsExe = rootEntries.any { !it.isDirectory && it.name.equals("acs.exe", ignoreCase = true) }
                val hasLauncherExe = rootEntries.any { !it.isDirectory && it.name.equals("AssettoCorsa.exe", ignoreCase = true) }
                val contentDir = rootEntries.firstOrNull { it.isDirectory && it.name.equals("content", ignoreCase = true) }
                val cfgDir = rootEntries.firstOrNull { it.isDirectory && it.name.equals("cfg", ignoreCase = true) }

                val cars = mutableListOf<ScannedAcCar>()
                val tracks = mutableListOf<ScannedAcTrack>()

                if (contentDir != null) {
                    val contentChildren = listChildren(resolver, treeUri, contentDir.documentId)
                    val carsDir = contentChildren.firstOrNull { it.isDirectory && it.name.equals("cars", ignoreCase = true) }
                    val tracksDir = contentChildren.firstOrNull { it.isDirectory && it.name.equals("tracks", ignoreCase = true) }

                    if (carsDir != null) {
                        val carFolders = listChildren(resolver, treeUri, carsDir.documentId)
                            .filter { it.isDirectory && !it.name.startsWith(".") }
                            .sortedBy { it.name.lowercase() }
                            .take(120)

                        for (carFolder in carFolders) {
                            val parsed = parseCarUiJson(resolver, treeUri, carFolder.documentId, carFolder.name)
                            cars.add(parsed)
                        }
                    }

                    if (tracksDir != null) {
                        val trackFolders = listChildren(resolver, treeUri, tracksDir.documentId)
                            .filter { it.isDirectory && !it.name.startsWith(".") }
                            .sortedBy { it.name.lowercase() }
                            .take(120)

                        for (trackFolder in trackFolders) {
                            val parsed = parseTrackUiJson(resolver, treeUri, trackFolder.documentId, trackFolder.name)
                            tracks.add(parsed)
                        }
                    }
                }

                val note = when {
                    hasAcsExe && cars.isNotEmpty() ->
                        "Folder Assetto Corsa valid: acs.exe + ${cars.size} mobil & ${tracks.size} sirkuit terbaca."
                    contentDir != null ->
                        "Folder content ditemukan (${cars.size} mobil, ${tracks.size} sirkuit), tetapi acs.exe belum terlihat di root."
                    else ->
                        "Tidak menemukan acs.exe atau folder content/ di folder ini. Pilih folder instalasi utama Assetto Corsa."
                }

                AcScannedLibrary(
                    treeUri = treeUri.toString(),
                    folderName = folderName,
                    hasAcsExe = hasAcsExe,
                    hasLauncherExe = hasLauncherExe,
                    hasContentDir = contentDir != null,
                    hasCfgDir = cfgDir != null,
                    cars = cars,
                    tracks = tracks,
                    scanNote = note
                )
            }
        }

    suspend fun applyProfileToAcFolder(
        context: Context,
        treeUri: Uri,
        profile: LaunchProfileEntity
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val rootEntries = listChildren(resolver, treeUri, rootDocId)
            val artifacts = AndroidBridgeLauncher.buildLaunchArtifacts(profile)

            // 1. Write launch_ac_android.bat at AC root
            writeOrReplaceTextFile(
                resolver = resolver,
                treeUri = treeUri,
                parentDocId = rootDocId,
                existingEntries = rootEntries,
                fileName = "launch_ac_android.bat",
                mimeType = "text/plain",
                content = artifacts.launchScriptBat
            )

            // 2. Ensure cfg/ folder exists, then write race.ini & video.ini
            val cfgDocId = ensureSubDirectory(resolver, treeUri, rootDocId, rootEntries, "cfg")
            val cfgEntries = listChildren(resolver, treeUri, cfgDocId)

            writeOrReplaceTextFile(
                resolver = resolver,
                treeUri = treeUri,
                parentDocId = cfgDocId,
                existingEntries = cfgEntries,
                fileName = "race.ini",
                mimeType = "text/plain",
                content = artifacts.raceIni
            )
            writeOrReplaceTextFile(
                resolver = resolver,
                treeUri = treeUri,
                parentDocId = cfgDocId,
                existingEntries = cfgEntries,
                fileName = "video.ini",
                mimeType = "text/plain",
                content = artifacts.videoIni
            )
            writeOrReplaceTextFile(
                resolver = resolver,
                treeUri = treeUri,
                parentDocId = cfgDocId,
                existingEntries = cfgEntries,
                fileName = "controls.ini",
                mimeType = "text/plain",
                content = artifacts.controlsIni
            )

            "Konfigurasi race.ini, video.ini, controls.ini & launch_ac_android.bat ditulis ke folder AC"
        }
    }

    private fun parseCarUiJson(
        resolver: ContentResolver,
        treeUri: Uri,
        carDocId: String,
        folderName: String
    ): ScannedAcCar {
        val fallbackName = prettifyFolderId(folderName)
        return runCatching {
            val children = listChildren(resolver, treeUri, carDocId)
            val uiDir = children.firstOrNull { it.isDirectory && it.name.equals("ui", ignoreCase = true) }
                ?: return@runCatching ScannedAcCar(folderName, fallbackName, "Mod / Kunos", "-")
            val uiFiles = listChildren(resolver, treeUri, uiDir.documentId)
            val jsonEntry = uiFiles.firstOrNull { !it.isDirectory && it.name.equals("ui_car.json", ignoreCase = true) }
                ?: return@runCatching ScannedAcCar(folderName, fallbackName, "Mod / Kunos", "-")
            val raw = readTextFile(resolver, treeUri, jsonEntry.documentId)
                ?: return@runCatching ScannedAcCar(folderName, fallbackName, "Mod / Kunos", "-")
            val json = JSONObject(raw)
            ScannedAcCar(
                id = folderName,
                name = json.optString("name", fallbackName).ifBlank { fallbackName },
                brand = json.optString("brand", "Assetto Corsa").ifBlank { "Assetto Corsa" },
                carClass = json.optString("class", "street").ifBlank { "street" }
            )
        }.getOrElse {
            ScannedAcCar(folderName, fallbackName, "Assetto Corsa", "-")
        }
    }

    private fun parseTrackUiJson(
        resolver: ContentResolver,
        treeUri: Uri,
        trackDocId: String,
        folderName: String
    ): ScannedAcTrack {
        val fallbackName = prettifyFolderId(folderName)
        return runCatching {
            val children = listChildren(resolver, treeUri, trackDocId)
            val uiDir = children.firstOrNull { it.isDirectory && it.name.equals("ui", ignoreCase = true) }
                ?: return@runCatching ScannedAcTrack(folderName, fallbackName, "-", "-")
            val uiFiles = listChildren(resolver, treeUri, uiDir.documentId)
            val directJson = uiFiles.firstOrNull { !it.isDirectory && it.name.equals("ui_track.json", ignoreCase = true) }
            val jsonDocId = if (directJson != null) {
                directJson.documentId
            } else {
                // Multi-layout tracks put ui_track.json inside ui/<layout>/ui_track.json
                val firstLayout = uiFiles.firstOrNull { it.isDirectory }
                    ?: return@runCatching ScannedAcTrack(folderName, fallbackName, "-", "-")
                listChildren(resolver, treeUri, firstLayout.documentId)
                    .firstOrNull { !it.isDirectory && it.name.equals("ui_track.json", ignoreCase = true) }
                    ?.documentId
                    ?: return@runCatching ScannedAcTrack(folderName, fallbackName, "-", "-")
            }
            val raw = readTextFile(resolver, treeUri, jsonDocId)
                ?: return@runCatching ScannedAcTrack(folderName, fallbackName, "-", "-")
            val json = JSONObject(raw)
            ScannedAcTrack(
                id = folderName,
                name = json.optString("name", fallbackName).ifBlank { fallbackName },
                country = json.optString("country", "-").ifBlank { "-" },
                length = json.optString("length", "-").ifBlank { "-" }
            )
        }.getOrElse {
            ScannedAcTrack(folderName, fallbackName, "-", "-")
        }
    }

    private fun listChildren(
        resolver: ContentResolver,
        treeUri: Uri,
        parentDocId: String
    ): List<DocEntry> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        val result = mutableListOf<DocEntry>()
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                val docId = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                if (docId.isNotEmpty() && name.isNotEmpty()) {
                    result.add(DocEntry(docId, name, mime))
                }
            }
        }
        return result
    }

    private fun queryDisplayName(resolver: ContentResolver, treeUri: Uri, docId: String): String? {
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        return resolver.query(docUri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    private fun readTextFile(resolver: ContentResolver, treeUri: Uri, docId: String): String? {
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        return resolver.openInputStream(docUri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        }
    }

    private fun ensureSubDirectory(
        resolver: ContentResolver,
        treeUri: Uri,
        parentDocId: String,
        existingEntries: List<DocEntry>,
        dirName: String
    ): String {
        val existing = existingEntries.firstOrNull { it.isDirectory && it.name.equals(dirName, ignoreCase = true) }
        if (existing != null) return existing.documentId
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        val createdUri = DocumentsContract.createDocument(
            resolver,
            parentUri,
            DocumentsContract.Document.MIME_TYPE_DIR,
            dirName
        ) ?: error("Gagal membuat folder $dirName")
        return DocumentsContract.getDocumentId(createdUri)
    }

    private fun writeOrReplaceTextFile(
        resolver: ContentResolver,
        treeUri: Uri,
        parentDocId: String,
        existingEntries: List<DocEntry>,
        fileName: String,
        mimeType: String,
        content: String
    ) {
        val existing = existingEntries.firstOrNull { !it.isDirectory && it.name.equals(fileName, ignoreCase = true) }
        val targetUri = if (existing != null) {
            DocumentsContract.buildDocumentUriUsingTree(treeUri, existing.documentId)
        } else {
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            DocumentsContract.createDocument(resolver, parentUri, mimeType, fileName)
                ?: error("Gagal membuat file $fileName")
        }
        resolver.openOutputStream(targetUri, "wt")?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        } ?: error("Tidak dapat menulis ke $fileName")
    }

    fun prettifyFolderId(id: String): String =
        id.removePrefix("ks_")
            .split("_")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
}
