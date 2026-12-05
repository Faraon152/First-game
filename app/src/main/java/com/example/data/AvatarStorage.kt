package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

enum class AvatarPreset(
    val id: String,
    val titleRu: String,
    val subtitleRu: String
) {
    CREST("crest", "Герб Врат", "Цитадель Пепла"),
    REAPER_MASK("reaper", "Лик Жнеца", "Алый клинок"),
    CHRONO_EYE("chrono", "Око Хроноса", "Поток времени"),
    ASH_PHOENIX("phoenix", "Феникс Пепла", "Вечный огонь"),
    VOID_CROWN("void", "Корона Бездны", "Астральный монолит"),
    GATE_TITAN("titan", "Щит Оплота", "Несокрушимый страж");

    companion object {
        fun fromId(raw: String?): AvatarPreset =
            entries.firstOrNull { it.id == raw } ?: CREST
    }
}

data class WardenAvatarState(
    val preset: AvatarPreset = AvatarPreset.CREST,
    val customPhotoPath: String? = null
)

object AvatarStorage {
    private const val PREF_PREFIX_PRESET = "avatar_preset_"
    private const val PREF_PREFIX_PHOTO = "avatar_photo_"

    private fun safeKey(sessionKey: String): String =
        sessionKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }

    fun loadAvatar(prefs: SharedPreferences, sessionKey: String): WardenAvatarState {
        val k = safeKey(sessionKey)
        val preset = AvatarPreset.fromId(prefs.getString("$PREF_PREFIX_PRESET$k", null))
        val path = prefs.getString("$PREF_PREFIX_PHOTO$k", null)
        val validPath = path?.takeIf { File(it).exists() }
        return WardenAvatarState(preset = preset, customPhotoPath = validPath)
    }

    fun selectPreset(prefs: SharedPreferences, sessionKey: String, preset: AvatarPreset): WardenAvatarState {
        val k = safeKey(sessionKey)
        prefs.edit()
            .putString("$PREF_PREFIX_PRESET$k", preset.id)
            .remove("$PREF_PREFIX_PHOTO$k")
            .apply()
        return WardenAvatarState(preset = preset, customPhotoPath = null)
    }

    fun saveGalleryPhoto(
        context: Context,
        prefs: SharedPreferences,
        sessionKey: String,
        sourceUri: Uri
    ): WardenAvatarState? {
        val k = safeKey(sessionKey)
        return try {
            val resolver = context.contentResolver
            val decoded = resolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input)
            } ?: return null

            val maxDim = 512
            val w = decoded.width.coerceAtLeast(1)
            val h = decoded.height.coerceAtLeast(1)
            val scale = minOf(1f, maxDim.toFloat() / maxOf(w, h).toFloat())
            val finalBitmap = if (scale < 0.99f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (w * scale).toInt().coerceAtLeast(1),
                    (h * scale).toInt().coerceAtLeast(1),
                    true
                ).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            dir.listFiles { file -> file.name.startsWith("av_${k}_") }?.forEach { it.delete() }

            val outFile = File(dir, "av_${k}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            finalBitmap.recycle()

            prefs.edit()
                .putString("$PREF_PREFIX_PHOTO$k", outFile.absolutePath)
                .apply()

            WardenAvatarState(
                preset = AvatarPreset.fromId(prefs.getString("$PREF_PREFIX_PRESET$k", null)),
                customPhotoPath = outFile.absolutePath
            )
        } catch (_: Exception) {
            null
        }
    }
}
