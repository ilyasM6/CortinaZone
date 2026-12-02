package com.cortinazone.app.domain.provider

import com.cortinazone.app.domain.model.M3uServer
import com.cortinazone.app.domain.model.ServerProfile
import com.cortinazone.app.domain.model.StalkerServer
import com.cortinazone.app.domain.model.XtreamServer
import okhttp3.OkHttpClient

class ProviderFactory(private val http: OkHttpClient) {
    // Clé = le profil lui-même (data class) : une modification du serveur crée un nouveau fournisseur.
    private val cache = HashMap<ServerProfile, IptvProvider>()

    @Synchronized
    fun create(server: ServerProfile): IptvProvider = cache.getOrPut(server) {
        when (server) {
            is XtreamServer -> XtreamProvider(server, http)
            is StalkerServer -> StalkerProvider(server, http)
            is M3uServer -> M3uProvider(server, http)
        }
    }
}
