package com.circulo.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/** Novedad publicada por un usuario para que la lean sus contactos. */
@Serializable
data class FeedEvent(
    @Transient val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val kind: Kind = Kind.CHANGE,
    val text: String = "",
    val media: MediaItem? = null,
    val at: Long = 0,
    /** Categoría del dato que cambió; vacía si es algo básico. */
    val category: String = "",
    /** Quién puede leerlo, calculado con la privacidad del dueño. */
    val readers: List<String> = emptyList(),
) {
    @Serializable
    enum class Kind { CHANGE, MEDIA }
}

@Serializable
data class ContactRequest(
    @Transient val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val fromName: String = "",
    val createdAt: Long = 0,
)
