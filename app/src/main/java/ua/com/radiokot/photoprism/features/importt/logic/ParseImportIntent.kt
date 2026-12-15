package ua.com.radiokot.photoprism.features.importt.logic

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore.MediaColumns
import androidx.core.database.getLongOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import ua.com.radiokot.photoprism.extension.kLogger
import ua.com.radiokot.photoprism.features.importt.model.ImportableFile

class ParseImportIntent(
    private val contentResolver: ContentResolver,
) {
    private val log = kLogger("ParseImportIntent")

    suspend operator fun invoke(
        intent: Intent,
    ): List<ImportableFile> = withContext(Dispatchers.IO) {
        check(intent.action in setOf(Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE)) {
            "The intent has unsupported action ${intent.action}"
        }

        val uris = mutableSetOf<Uri>()
        intent.data?.also(uris::add)

        @Suppress("DEPRECATION")
        when (intent.action) {
            Intent.ACTION_SEND ->
                intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                    ?.also(uris::add)

            Intent.ACTION_SEND_MULTIPLE -> {
                val clipData = intent.clipData
                if (clipData != null) {
                    for (i in 0..<clipData.itemCount) {
                        uris.add(clipData.getItemAt(i).uri)
                    }
                } else {
                    intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                        ?.also(uris::addAll)
                }
            }
        }

        check(uris.isNotEmpty()) {
            "The intent has no URIs"
        }

        return@withContext uris.mapNotNull { uri ->
            val mimeType: String? = contentResolver.getType(uri)
            val reportedSize: Long?
            val displayName: String

            ensureActive()

            val queryCursor = contentResolver.query(
                uri,
                arrayOf(
                    MediaColumns.SIZE,
                    MediaColumns.DISPLAY_NAME,
                ),
                null,
                null,
                null,
            )

            if (queryCursor == null) {
                log.warn {
                    "invoke(): uri_query_failed:" +
                            "\nuri=$uri"
                }

                return@mapNotNull null
            }

            queryCursor.use { cursor ->
                if (!cursor.moveToNext()) {
                    log.warn {
                        "uri_query_is_empty:" +
                                "\nuri=$uri"
                    }

                    return@mapNotNull null
                }

                val sizeColumnIndex = cursor.getColumnIndex(MediaColumns.SIZE)
                reportedSize =
                    if (sizeColumnIndex != -1)
                        cursor.getLongOrNull(sizeColumnIndex)
                    else
                        null

                displayName =
                    cursor.getString(cursor.getColumnIndexOrThrow(MediaColumns.DISPLAY_NAME))
            }

            ImportableFile(
                contentUri = uri.toString(),
                mimeType = mimeType,
                reportedSize = reportedSize,
                displayName = displayName,
            )
        }
    }
}
