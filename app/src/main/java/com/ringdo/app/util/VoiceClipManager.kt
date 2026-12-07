package com.ringdo.app.util

import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream

/**
 * Manages local pre-recorded or imported voice clips stored in app-private storage
 * so call playback works offline and across reboots without external storage permissions.
 */
object VoiceClipManager {

    private const val DIR_NAME = "voice_clips"

    fun getClipsDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun newRecordingFile(context: Context): File =
        File(getClipsDir(context), "voice_${System.currentTimeMillis()}.m4a")

    fun createMediaRecorder(context: Context, outputFile: File): MediaRecorder {
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        return recorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44100)
            setAudioEncodingBitRate(128000)
            setOutputFile(outputFile.absolutePath)
        }
    }

    /**
     * Copies a user-picked audio document into app-private storage and returns its `file://` URI string.
     */
    fun importAudioUri(context: Context, sourceUri: Uri): String? {
        return try {
            val ext = resolveExtension(context, sourceUri)
            val destFile = File(getClipsDir(context), "audio_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            if (destFile.length() <= 0L) {
                destFile.delete()
                return null
            }
            Uri.fromFile(destFile).toString()
        } catch (_: Exception) {
            null
        }
    }

    fun deleteClipIfOwned(context: Context, uriString: String?) {
        if (uriString.isNullOrBlank()) return
        try {
            val uri = Uri.parse(uriString)
            if (uri.scheme != "file") return
            val path = uri.path ?: return
            val target = File(path).canonicalFile
            val clipsRoot = getClipsDir(context).canonicalFile
            if (target.parentFile == clipsRoot && target.exists()) {
                target.delete()
            }
        } catch (_: Exception) {
            // Best-effort cleanup
        }
    }

    private fun resolveExtension(context: Context, uri: Uri): String {
        val displayName = context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
        val fromName = displayName?.substringAfterLast('.', "")?.lowercase()
        if (!fromName.isNullOrBlank() && fromName.length <= 5 && fromName.all { it.isLetterOrDigit() }) {
            return fromName
        }
        val mime = context.contentResolver.getType(uri).orEmpty()
        return when {
            mime.contains("mpeg") || mime.contains("mp3") -> "mp3"
            mime.contains("ogg") -> "ogg"
            mime.contains("wav") -> "wav"
            else -> "m4a"
        }
    }
}
