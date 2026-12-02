package com.cortinazone.app.domain.provider

import com.cortinazone.app.domain.model.*

/**
 * Contrat commun à Xtream, Stalker et M3U.
 * L'UI ne connaît que cette interface : changer de serveur ne change rien à l'écran.
 */
interface IptvProvider {
    val server: ServerProfile

    suspend fun authenticate(): Result<AccountInfo>
    suspend fun categories(type: ContentType): Result<List<Category>>
    suspend fun channels(categoryId: String? = null): Result<List<Channel>>
    suspend fun movies(categoryId: String? = null): Result<List<VodItem>>
    suspend fun series(categoryId: String? = null): Result<List<SeriesItem>>
    suspend fun episodes(seriesId: String): Result<List<Episode>>
    suspend fun epg(channelId: String): Result<List<EpgEntry>>

    /** Obtient l'URL finale (Stalker : create_link ; Xtream : construction ; M3U : directe). */
    suspend fun resolveStream(ref: PlayableRef): Result<StreamRequest>
}
