package com.yuukifst.orpheus.data.network.deezer

import retrofit2.http.GET
import retrofit2.http.Query

interface DeezerApiService {
    @GET("search/artist")
    suspend fun searchArtist(
        @Query("q") query: String,
        @Query("limit") limit: Int = 1
    ): DeezerSearchResponse
}
