package org.hushio.app.audio

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class RemoteCategory(
    val id: String,
    val name: String,
    val order: Int,
)

@Immutable
data class RemoteSound(
    val id: String,
    val name: String,
    val categoryId: String,
    val remoteUrl: String,
    val format: String,
    val order: Int,
) {
    val trackId: String get() = "remote_$id"
}

@Immutable
data class RemoteManifest(
    val version: String = "",
    val categories: List<RemoteCategory> = emptyList(),
    val sounds: List<RemoteSound> = emptyList(),
)

@Immutable
data class ImportedAudio(
    val id: String,
    val displayName: String,
    val fileName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val importedAt: Long,
    val originalName: String,
)

@Immutable
data class ExternalTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconKey: String,
    val uri: Uri,
    val defaultVolume: Float = 0.55f,
)
